package br.com.sistemaempresa.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BackupService {
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final DatabaseService databaseService;

    public BackupService(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    public Path createBackup(String reason) {
        try {
            databaseService.save();
            Files.createDirectories(Path.of("backups"));
            if (!databaseService.isFileBacked()) {
                Path marker = Path.of("backups", "backup-" + reason + "-" + FILE_DATE.format(LocalDateTime.now()) + ".txt");
                Files.writeString(marker, "Persistencia JDBC ativa. Use dump do banco para backup fisico.%n".formatted());
                SystemLogService.info("Backup JDBC sinalizado: " + marker);
                return marker;
            }
            Path backup = Path.of("backups", "backup-" + reason + "-" + FILE_DATE.format(LocalDateTime.now()) + ".db");
            Files.copy(databaseService.databaseFile(), backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            SystemLogService.info("Backup criado: " + backup);
            return backup;
        } catch (IOException exception) {
            SystemLogService.error("Falha ao criar backup", exception);
            return Path.of("backups");
        }
    }
}
