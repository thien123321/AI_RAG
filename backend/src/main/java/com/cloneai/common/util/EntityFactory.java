package com.cloneai.common.util;

import com.cloneai.common.domain.BaseEntity;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class EntityFactory {

    private EntityFactory() {
    }

    public static <T extends BaseEntity> T init(T entity, Clock clock) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        entity.setId(UUID.randomUUID());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    public static <T extends BaseEntity> T touch(T entity, Clock clock) {
        entity.setUpdatedAt(OffsetDateTime.now(clock));
        return entity;
    }
}

