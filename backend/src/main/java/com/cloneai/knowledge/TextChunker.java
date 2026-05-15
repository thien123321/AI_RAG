package com.cloneai.knowledge;

import com.cloneai.common.config.AppProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {

    private final AppProperties properties;

    public TextChunker(AppProperties properties) {
        this.properties = properties;
    }

    public List<String> chunk(String text) {
        String normalized = text.replace("\r", "\n").replaceAll("\\n{3,}", "\n\n").trim();
        List<String> chunks = new ArrayList<>();
        int chunkSize = properties.ingestion().chunkSize();
        int overlap = properties.ingestion().chunkOverlap();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(normalized.length(), start + chunkSize);
            chunks.add(normalized.substring(start, end));
            if (end == normalized.length()) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }
        return chunks;
    }
}

