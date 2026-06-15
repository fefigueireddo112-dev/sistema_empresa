package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.DataStore;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

final class SerializedDataStorePersistence implements DataStorePersistence {
    private final Path dataDir;
    private final Path dataFile;

    SerializedDataStorePersistence(Path dataDir, String fileName) {
        this.dataDir = dataDir;
        this.dataFile = dataDir.resolve(fileName);
    }

    @Override
    public Optional<DataStore> load() throws IOException, ClassNotFoundException {
        Files.createDirectories(dataDir);
        if (!Files.exists(dataFile)) {
            return Optional.empty();
        }
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(dataFile))) {
            return Optional.of((DataStore) input.readObject());
        }
    }

    @Override
    public void save(DataStore store) throws IOException {
        Path tempFile = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
        Files.createDirectories(dataDir);
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(tempFile))) {
            output.writeObject(store);
        }
        try {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            Files.deleteIfExists(tempFile);
            throw exception;
        }
    }

    @Override
    public Path dataFile() {
        return dataFile;
    }

    @Override
    public boolean isFileBacked() {
        return true;
    }

    @Override
    public void preserveFailedLoad() {
        if (!Files.exists(dataFile)) {
            return;
        }
        try {
            Files.createDirectories(Path.of("backups"));
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Files.copy(dataFile, Path.of("backups", "recovery-failed-load-" + timestamp + ".db"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException backupException) {
            SystemLogService.error("Falha ao preservar banco corrompido", backupException);
        }
    }
}
