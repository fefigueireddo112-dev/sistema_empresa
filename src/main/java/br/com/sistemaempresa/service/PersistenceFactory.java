package br.com.sistemaempresa.service;

import java.nio.file.Path;

final class PersistenceFactory {
    private PersistenceFactory() {
    }

    static DataStorePersistence create(Path dataDir, String fileName) {
        String jdbcUrl = System.getenv("ORION_DB_URL");
        if (jdbcUrl != null && !jdbcUrl.isBlank()) {
            return new JdbcDataStorePersistence(
                    jdbcUrl.trim(),
                    valueOrBlank(System.getenv("ORION_DB_USER")),
                    valueOrBlank(System.getenv("ORION_DB_PASSWORD")));
        }
        return new SerializedDataStorePersistence(dataDir, fileName);
    }

    private static String valueOrBlank(String value) {
        return value == null ? "" : value;
    }
}
