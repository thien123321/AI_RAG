package com.cloneai.common.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SlugUtils {

    private SlugUtils() {
    }

    public static String toSlug(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\w\\s-]", "")
                .trim()
                .replaceAll("[\\s_]+", "-")
                .replaceAll("-{2,}", "-")
                .toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? "bot" : normalized;
    }
}

