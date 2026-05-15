package com.cloneai.knowledge;

import com.cloneai.common.config.AppProperties;
import com.cloneai.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

@Service
public class TesseractOcrService {

    private final AppProperties properties;

    public TesseractOcrService(AppProperties properties) {
        this.properties = properties;
    }

    public String extract(BufferedImage image) throws IOException {
        if (!properties.ocr().enabled()) {
            return "";
        }

        Path tempImage = Files.createTempFile("cloneai-ocr-", ".png");
        try {
            ImageIO.write(image, "png", tempImage.toFile());
            Process process = new ProcessBuilder(
                    "tesseract",
                    tempImage.toAbsolutePath().toString(),
                    "stdout",
                    "-l",
                    properties.ocr().languages(),
                    "--psm",
                    "1"
            ).redirectErrorStream(true).start();

            int exitCode;
            try {
                boolean completed = process.waitFor(properties.ocr().timeoutSeconds(), TimeUnit.SECONDS);
                if (!completed) {
                    process.destroyForcibly();
                    throw new ApiException(
                            HttpStatus.BAD_GATEWAY,
                            "OCR timed out after " + properties.ocr().timeoutSeconds() + "s"
                    );
                }
                exitCode = process.exitValue();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("OCR interrupted", exception);
            }

            if (exitCode != 0) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "OCR failed while processing scanned PDF");
            }

            String output;
            try (var input = process.getInputStream()) {
                output = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }

            return output == null ? "" : output.trim();
        } finally {
            Files.deleteIfExists(tempImage);
        }
    }
}
