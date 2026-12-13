package ua.kpi.textedit.bookmark;

import ua.kpi.textedit.storage.DatabaseContext;
import ua.kpi.textedit.storage.StorageService;

import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BookmarkRepository {

    private final StorageService storage;

    public BookmarkRepository(StorageService storage) {
        this.storage = storage;
    }

    public List<Integer> findLines(Path file) throws SQLException {
        List<Integer> lines = new ArrayList<>();
        try (PreparedStatement st = storage.db().connection().prepareStatement(
                "SELECT line FROM Bookmarks WHERE file_path = ? ORDER BY line")) {
            st.setString(1, key(file));
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    lines.add(rs.getInt(1) - 1);
                }
            }
        }
        return lines;
    }

    public void replaceLines(Path file, List<Integer> lines) throws SQLException {
        DatabaseContext db = storage.db();
        db.inTransaction(() -> {
            try (PreparedStatement delete = db.connection().prepareStatement(
                    "DELETE FROM Bookmarks WHERE file_path = ?")) {
                delete.setString(1, key(file));
                delete.executeUpdate();
            }
            try (PreparedStatement insert = db.connection().prepareStatement(
                    "INSERT INTO Bookmarks(file_path, line) VALUES (?, ?)")) {
                for (int line : lines) {
                    insert.setString(1, key(file));
                    insert.setInt(2, line + 1);
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        });
    }

    private static String key(Path file) {
        return file.toAbsolutePath().normalize().toString();
    }
}
