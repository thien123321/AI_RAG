package com.cloneai.apikey;

import com.cloneai.common.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bots/{botId}/api-keys")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;
    private final CurrentUser currentUser;

    public ApiKeyController(ApiKeyService apiKeyService, CurrentUser currentUser) {
        this.apiKeyService = apiKeyService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<ApiKeyDtos.ApiKeyResponse> list(@PathVariable UUID botId) {
        return apiKeyService.list(currentUser.require().userId(), botId);
    }

    @PostMapping
    public ApiKeyDtos.CreateApiKeyResponse create(@PathVariable UUID botId, @Valid @RequestBody ApiKeyDtos.CreateApiKeyRequest request) {
        return apiKeyService.create(currentUser.require().userId(), botId, request);
    }

    @PostMapping("/{keyId}/revoke")
    public ResponseEntity<Void> revoke(@PathVariable UUID botId, @PathVariable UUID keyId) {
        apiKeyService.revoke(currentUser.require().userId(), botId, keyId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{keyId}/rotate")
    public ApiKeyDtos.CreateApiKeyResponse rotate(@PathVariable UUID botId, @PathVariable UUID keyId) {
        return apiKeyService.rotate(currentUser.require().userId(), botId, keyId);
    }
}
