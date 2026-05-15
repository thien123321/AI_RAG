package com.cloneai.common.security;

import java.util.UUID;

public record BotApiPrincipal(UUID apiKeyId, UUID botId, UUID userId, String keyName) {
}

