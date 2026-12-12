package ua.kpi.textedit.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class StorageServiceTest {

    @TempDir
    Path dir;

    @Test
    void createsDatabaseOnFirstStart() throws SQLException {
        Path file = dir.resolve("data").resolve("textedit.db");
        StorageService storage = new StorageService(file);

        storage.start();

        assertTrue(Files.exists(file));
        assertEquals(Migrations.latestVersion(), storage.db().schemaVersion());
        assertFalse(Files.exists(dir.resolve("data").resolve("textedit.db.bak")));
        storage.stop();
    }

    @Test
    void makesBackupBeforeUpgradingOldSchema() throws SQLException {
        Path file = dir.resolve("textedit.db");
        try (DatabaseContext old = new DatabaseContext("jdbc:sqlite:" + file);
             Statement st = old.connection().createStatement()) {
            st.execute("CREATE TABLE Legacy (id INTEGER)");
        }
        StorageService storage = new StorageService(file);

        storage.start();

        assertTrue(Files.exists(dir.resolve("textedit.db.bak")));
        assertEquals(Migrations.latestVersion(), storage.db().schemaVersion());
        storage.stop();
    }

    @Test
    void dbIsUnavailableAfterStop() {
        StorageService storage = new StorageService(dir.resolve("textedit.db"));
        storage.start();

        storage.stop();

        assertThrows(IllegalStateException.class, storage::db);
    }
}
