package com.cloneai.common.security;

import java.util.UUID;

public record AuthenticatedUser(UUID userId, String email) {
}

