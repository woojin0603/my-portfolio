package io.portfolio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;
import java.util.Properties;

import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

final class AdminAccountFile {
    static final String DEFAULT_PATH = "data/admin.properties";
    private final Path path;

    AdminAccountFile(Path path) {
        this.path = path.toAbsolutePath().normalize();
    }

    static PasswordEncoder passwordEncoder() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    Optional<Account> read() throws IOException {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
        } catch (NoSuchFileException missing) {
            return Optional.empty();
        }

        String username = properties.getProperty("username", "");
        String hash = properties.getProperty("passwordHash", "");
        if (username.isBlank() || !hash.matches("[0-9a-f]{96}")) {
            throw new IOException("Invalid administrator account file: " + path);
        }
        return Optional.of(new Account(username, hash));
    }

    void initialize(String username, String password) throws IOException {
        if (username == null || username.isBlank() || password == null || password.length() < 12) {
            throw new IllegalArgumentException("Provide a username and a password of at least 12 characters.");
        }

        Properties properties = new Properties();
        properties.setProperty("username", username.strip());
        properties.setProperty("passwordHash", passwordEncoder().encode(password));
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        properties.store(content, "Portfolio administrator");

        Files.createDirectories(path.getParent());
        Files.write(path, content.toByteArray(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }

    record Account(String username, String passwordHash) {}
}

