package com.cloneai.knowledge;

import com.cloneai.common.domain.ProcessingStatus;

public final class KnowledgeBaseDtos {

    private KnowledgeBaseDtos() {
    }

    public record FileResponse(
            java.util.UUID id,
            String originalFilename,
            String contentType,
            long fileSize,
            String checksum,
            ProcessingStatus processingStatus,
            Integer chunkCount,
            String errorMessage,
            java.time.OffsetDateTime createdAt,
            java.time.OffsetDateTime updatedAt
    ) {
    }
}

