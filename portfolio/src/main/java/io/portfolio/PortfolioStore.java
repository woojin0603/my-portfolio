package io.portfolio;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
class PortfolioStore {
    private final Portfolio initialContent;
    private final JsonMapper json;
    private final Path contentFile;

    PortfolioStore(Portfolio initialContent, JsonMapper json,
                   @Value("${portfolio-data.file:data/portfolio.json}") String contentFile) {
        this.initialContent = initialContent;
        this.json = json;
        this.contentFile = Path.of(contentFile).toAbsolutePath().normalize();
    }

    Portfolio read() throws IOException {
        byte[] content;
        try {
            content = Files.readAllBytes(contentFile);
        } catch (NoSuchFileException missingContent) {
            return initialContent;
        }
        return json.readValue(content, Portfolio.class);
    }

    void save(Portfolio portfolio) throws IOException {
        Path directory = contentFile.getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "portfolio-", ".tmp");
        try {
            Files.write(temporary, json.writerWithDefaultPrettyPrinter().writeValueAsBytes(portfolio));
            Files.move(temporary, contentFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}

