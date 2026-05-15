package com.cloneai.knowledge;

import com.cloneai.common.config.AppProperties;
import com.cloneai.common.exception.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class DocumentTextExtractor {

    private final AppProperties properties;
    private final TesseractOcrService tesseractOcrService;

    public DocumentTextExtractor(AppProperties properties, TesseractOcrService tesseractOcrService) {
        this.properties = properties;
        this.tesseractOcrService = tesseractOcrService;
    }

    public String extract(Path path, String contentType) throws IOException {
        String lower = path.getFileName().toString().toLowerCase();
        if (lower.endsWith(".pdf") || "application/pdf".equalsIgnoreCase(contentType)) {
            return extractPdf(path);
        }
        if (lower.endsWith(".docx") || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equalsIgnoreCase(contentType)) {
            return extractDocx(path);
        }
        if (lower.endsWith(".doc") || "application/msword".equalsIgnoreCase(contentType)) {
            return extractDoc(path);
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type");
    }

    private String extractPdf(Path path) throws IOException {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            String extracted = new PDFTextStripper().getText(document);
            if (!extracted.isBlank()) {
                return extracted;
            }

            PDFRenderer renderer = new PDFRenderer(document);
            StringBuilder builder = new StringBuilder();
            for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
                String ocrText = tesseractOcrService.extract(
                        renderer.renderImageWithDPI(pageIndex, properties.ocr().dpi(), ImageType.GRAY)
                );
                if (!ocrText.isBlank()) {
                    if (builder.length() > 0) {
                        builder.append("\n\n");
                    }
                    builder.append(ocrText);
                }
            }
            return builder.toString();
        }
    }

    private String extractDocx(Path path) throws IOException {
        try (InputStream inputStream = Files.newInputStream(path);
             XWPFDocument document = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String extractDoc(Path path) throws IOException {
        try (InputStream inputStream = Files.newInputStream(path);
             HWPFDocument document = new HWPFDocument(inputStream);
             WordExtractor extractor = new WordExtractor(document)) {
            return extractor.getText();
        }
    }
}
