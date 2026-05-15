package com.cloneai.knowledge;

import com.cloneai.common.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bots/{botId}/files")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;
    private final CurrentUser currentUser;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService, CurrentUser currentUser) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<KnowledgeBaseDtos.FileResponse> list(@PathVariable UUID botId) {
        return knowledgeBaseService.list(currentUser.require().userId(), botId);
    }

    @PostMapping
    public KnowledgeBaseDtos.FileResponse upload(@PathVariable UUID botId, @RequestParam("file") MultipartFile file) throws IOException {
        return knowledgeBaseService.upload(currentUser.require().userId(), botId, file);
    }

    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> delete(@PathVariable UUID botId, @PathVariable UUID fileId) {
        knowledgeBaseService.delete(currentUser.require().userId(), botId, fileId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{fileId}/retry")
    public KnowledgeBaseDtos.FileResponse retry(@PathVariable UUID botId, @PathVariable UUID fileId) {
        return knowledgeBaseService.retry(currentUser.require().userId(), botId, fileId);
    }
}
