package ua.kpi.textedit.storage;

import ua.kpi.textedit.core.IService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;

public class StorageService implements IService {

    public static final String NAME = "storage";

    private final Path dbFile;
    private DatabaseContext db;

    public StorageService(Path dbFile) {
        this.dbFile = dbFile;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        boolean existed = Files.exists(dbFile);
        try {
            Files.createDirectories(dbFile.toAbsolutePath().getParent());
            db = new DatabaseContext("jdbc:sqlite:" + dbFile.toAbsolutePath());
            if (existed && db.schemaVersion() < Migrations.latestVersion()) {
                backup();
            }
            db.migrate();
        } catch (SQLException | IOException e) {
            throw new StorageException("Не вдалося відкрити базу даних " + dbFile, e);
        }
    }

    private void backup() throws IOException {
        Path copy = dbFile.resolveSibling(dbFile.getFileName() + ".bak");
        Files.copy(dbFile, copy, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void stop() {
        if (db == null) {
            return;
        }
        try {
            db.close();
        } catch (SQLException e) {
            throw new StorageException("Не вдалося закрити базу даних", e);
        } finally {
            db = null;
        }
    }

    public DatabaseContext db() {
        if (db == null) {
            throw new IllegalStateException("Сховище не запущено");
        }
        return db;
    }
}
