package com.cloneai;

import com.cloneai.common.util.SlugUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlugUtilsTest {

    @Test
    void shouldGenerateNormalizedSlug() {
        assertEquals("bot-tu-van-ai", SlugUtils.toSlug("Bot Tư Vấn AI"));
    }
}

