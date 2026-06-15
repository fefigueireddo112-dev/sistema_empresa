package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.DataStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

interface DataStorePersistence {
    Optional<DataStore> load() throws IOException, ClassNotFoundException;

    void save(DataStore store) throws IOException;

    Path dataFile();

    boolean isFileBacked();

    void preserveFailedLoad();
}
