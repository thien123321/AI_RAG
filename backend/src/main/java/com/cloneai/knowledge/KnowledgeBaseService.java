package com.cloneai.knowledge;

import com.cloneai.bot.BotService;
import com.cloneai.common.domain.*;
import com.cloneai.common.exception.ApiException;
import com.cloneai.common.util.EntityFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
@Transactional
public class KnowledgeBaseService {

    private static final long MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final BotService botService;
    private final FileStorageService fileStorageService;
    private final DocumentTextExtractor documentTextExtractor;
    private final TextChunker textChunker;
    private final QdrantService qdrantService;
    private final Clock clock;
    private final Executor ingestionExecutor;

    public KnowledgeBaseService(
            KnowledgeBaseRepository knowledgeBaseRepository,
            BotService botService,
            FileStorageService fileStorageService,
            DocumentTextExtractor documentTextExtractor,
            TextChunker textChunker,
            QdrantService qdrantService,
            Clock clock,
            @Qualifier("ingestionExecutor") Executor ingestionExecutor
    ) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.botService = botService;
        this.fileStorageService = fileStorageService;
        this.documentTextExtractor = documentTextExtractor;
        this.textChunker = textChunker;
        this.qdrantService = qdrantService;
        this.clock = clock;
        this.ingestionExecutor = ingestionExecutor;
    }

    public List<KnowledgeBaseDtos.FileResponse> list(UUID userId, UUID botId) {
        botService.requireOwnedBot(userId, botId);
        return knowledgeBaseRepository.findAllByBotIdAndUserIdOrderByCreatedAtDesc(botId, userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public KnowledgeBaseDtos.FileResponse upload(UUID userId, UUID botId, MultipartFile multipartFile) throws IOException {
        validateFile(multipartFile);
        Bot bot = botService.requireOwnedBot(userId, botId);

        KnowledgeBase knowledgeBase = EntityFactory.init(new KnowledgeBase(), clock);
        knowledgeBase.setBot(bot);
        knowledgeBase.setUser(bot.getUser());
        knowledgeBase.setOriginalFilename(multipartFile.getOriginalFilename());
        knowledgeBase.setStoredFilename("pending");
        knowledgeBase.setContentType(multipartFile.getContentType() == null ? "application/octet-stream" : multipartFile.getContentType());
        knowledgeBase.setFileSize(multipartFile.getSize());
        knowledgeBase.setChecksum("pending");
        knowledgeBase.setProcessingStatus(ProcessingStatus.PENDING);
        knowledgeBaseRepository.save(knowledgeBase);

        FileStorageService.StoredFile stored = fileStorageService.save(userId, botId, knowledgeBase.getId(), multipartFile);
        knowledgeBase.setStoredFilename(stored.storedFilename());
        knowledgeBase.setChecksum(stored.checksum());
        EntityFactory.touch(knowledgeBase, clock);
        knowledgeBaseRepository.save(knowledgeBase);

        scheduleIngestion(knowledgeBase.getId(), stored.path());
        return toResponse(knowledgeBase);
    }

    public void delete(UUID userId, UUID botId, UUID fileId) {
        KnowledgeBase knowledgeBase = requireOwned(userId, botId, fileId);
        qdrantService.deleteByKnowledgeBaseId(knowledgeBase.getId());
        try {
            fileStorageService.delete(userId, botId, knowledgeBase.getId(), knowledgeBase.getStoredFilename());
        } catch (IOException ignored) {
        }
        knowledgeBaseRepository.delete(knowledgeBase);
    }

    public KnowledgeBaseDtos.FileResponse retry(UUID userId, UUID botId, UUID fileId) {
        KnowledgeBase knowledgeBase = requireOwned(userId, botId, fileId);
        Path path = fileStorageService.resolve(userId, botId, knowledgeBase.getId(), knowledgeBase.getStoredFilename());
        if (!Files.exists(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Stored file not found");
        }
        knowledgeBase.setProcessingStatus(ProcessingStatus.PENDING);
        knowledgeBase.setErrorMessage(null);
        knowledgeBase.setChunkCount(null);
        EntityFactory.touch(knowledgeBase, clock);
        knowledgeBaseRepository.save(knowledgeBase);
        scheduleIngestion(knowledgeBase.getId(), path);
        return toResponse(knowledgeBase);
    }

    public CompletableFuture<Void> ingestAsync(UUID knowledgeBaseId, Path path) {
        return CompletableFuture.runAsync(() -> ingestBlocking(knowledgeBaseId, path), ingestionExecutor);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void resumePendingIngestion() {
        knowledgeBaseRepository.findAllByProcessingStatusIn(EnumSet.of(ProcessingStatus.PENDING, ProcessingStatus.PROCESSING))
                .forEach(knowledgeBase -> {
                    Path path = fileStorageService.resolve(
                            knowledgeBase.getUser().getId(),
                            knowledgeBase.getBot().getId(),
                            knowledgeBase.getId(),
                            knowledgeBase.getStoredFilename()
                    );
                    if (!Files.exists(path)) {
                        knowledgeBase.setProcessingStatus(ProcessingStatus.FAILED);
                        knowledgeBase.setErrorMessage("Stored file not found");
                        EntityFactory.touch(knowledgeBase, clock);
                        knowledgeBaseRepository.save(knowledgeBase);
                        return;
                    }
                    knowledgeBase.setProcessingStatus(ProcessingStatus.PENDING);
                    knowledgeBase.setErrorMessage(null);
                    EntityFactory.touch(knowledgeBase, clock);
                    knowledgeBaseRepository.save(knowledgeBase);
                    ingestAsync(knowledgeBase.getId(), path);
                });
    }

    private void scheduleIngestion(UUID knowledgeBaseId, Path path) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    ingestAsync(knowledgeBaseId, path);
                }
            });
            return;
        }

        ingestAsync(knowledgeBaseId, path);
    }

    private void ingestBlocking(UUID knowledgeBaseId, Path path) {
        try {
            KnowledgeBase knowledgeBase = knowledgeBaseRepository.findById(knowledgeBaseId).orElseThrow();
            knowledgeBase.setProcessingStatus(ProcessingStatus.PROCESSING);
            knowledgeBase.setErrorMessage(null);
            EntityFactory.touch(knowledgeBase, clock);
            knowledgeBaseRepository.save(knowledgeBase);

            String extracted = documentTextExtractor.extract(path, knowledgeBase.getContentType());
            if (extracted == null || extracted.isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "No extractable text found in document. Scanned/image PDFs are not supported yet.");
            }
            List<String> chunks = textChunker.chunk(extracted);
            if (chunks.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "No extractable text chunks found in document. Scanned/image PDFs are not supported yet.");
            }
            qdrantService.deleteByKnowledgeBaseId(knowledgeBase.getId());
            qdrantService.upsert(
                    knowledgeBase.getBot().getId(),
                    knowledgeBase.getUser().getId(),
                    knowledgeBase.getId(),
                    knowledgeBase.getOriginalFilename(),
                    chunks
            );
            knowledgeBase.setChunkCount(chunks.size());
            knowledgeBase.setProcessingStatus(ProcessingStatus.COMPLETED);
            knowledgeBase.setErrorMessage(null);
            EntityFactory.touch(knowledgeBase, clock);
            knowledgeBaseRepository.save(knowledgeBase);
        } catch (Exception exception) {
            KnowledgeBase knowledgeBase = knowledgeBaseRepository.findById(knowledgeBaseId).orElse(null);
            if (knowledgeBase == null) {
                return;
            }
            knowledgeBase.setProcessingStatus(ProcessingStatus.FAILED);
            knowledgeBase.setErrorMessage(exception.getMessage());
            EntityFactory.touch(knowledgeBase, clock);
            knowledgeBaseRepository.save(knowledgeBase);
        }
    }

    private KnowledgeBase requireOwned(UUID userId, UUID botId, UUID fileId) {
        return knowledgeBaseRepository.findByIdAndBotIdAndUserId(fileId, botId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File not found"));
    }

    private void validateFile(MultipartFile multipartFile) {
        if (multipartFile.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Empty file");
        }
        if (multipartFile.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File exceeds 50MB");
        }
        String contentType = multipartFile.getContentType();
        String fileName = multipartFile.getOriginalFilename() == null ? "" : multipartFile.getOriginalFilename().toLowerCase();
        boolean allowedType = contentType != null && ALLOWED_TYPES.contains(contentType);
        boolean allowedExtension = fileName.endsWith(".pdf") || fileName.endsWith(".doc") || fileName.endsWith(".docx");
        if (!allowedType && !allowedExtension) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF, DOC, DOCX are supported");
        }
    }

    private KnowledgeBaseDtos.FileResponse toResponse(KnowledgeBase knowledgeBase) {
        return new KnowledgeBaseDtos.FileResponse(
                knowledgeBase.getId(),
                knowledgeBase.getOriginalFilename(),
                knowledgeBase.getContentType(),
                knowledgeBase.getFileSize(),
                knowledgeBase.getChecksum(),
                knowledgeBase.getProcessingStatus(),
                knowledgeBase.getChunkCount(),
                knowledgeBase.getErrorMessage(),
                knowledgeBase.getCreatedAt(),
                knowledgeBase.getUpdatedAt()
        );
    }
}
