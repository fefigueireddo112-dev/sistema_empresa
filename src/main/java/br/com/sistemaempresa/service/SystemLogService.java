package br.com.sistemaempresa.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public final class SystemLogService {
    private static final Path LOG_FILE = Path.of("logs", "sistema.log");

    private SystemLogService() {
    }

    public static void info(String message) {
        write("INFO", message);
    }

    public static void error(String message, Exception exception) {
        write("ERRO", exception == null ? message : message + " - " + exception.getMessage());
    }

    private static void write(String level, String message) {
        try {
            Files.createDirectories(LOG_FILE.getParent());
            Files.writeString(LOG_FILE,
                    "[%s] %s %s%n".formatted(level, LocalDateTime.now(), message),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // Logging must never interrupt business flow.
        }
    }
}
