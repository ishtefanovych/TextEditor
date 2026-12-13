package ua.kpi.textedit.settings;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.ErrorOccurred;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentEvents;
import ua.kpi.textedit.storage.DatabaseContext;
import ua.kpi.textedit.storage.StorageService;

import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class RecentFilesService implements IService {

    public static final String NAME = "recent";
    public static final int LIMIT = 10;

    private final StorageService storage;
    private final EventBus bus;

    public RecentFilesService(StorageService storage, EventBus bus) {
        this.storage = storage;
        this.bus = bus;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        bus.subscribe(DocumentEvents.Opened.class, e -> remember(e.document()));
        bus.subscribe(DocumentEvents.Saved.class, e -> remember(e.document()));
    }

    @Override
    public void stop() {
    }

    public void remember(Document document) {
        if (document.path() == null) {
            return;
        }
        DatabaseContext db = storage.db();
        try {
            db.inTransaction(() -> {
                try (PreparedStatement st = db.connection().prepareStatement(
                        "INSERT INTO RecentFiles(file_path, charset, opened_at) VALUES (?, ?, strftime('%Y-%m-%d %H:%M:%f', 'now')) "
                                + "ON CONFLICT(file_path) DO UPDATE SET charset = excluded.charset, opened_at = excluded.opened_at")) {
                    st.setString(1, document.path().toString());
                    st.setString(2, document.charset().name());
                    st.executeUpdate();
                }
                try (Statement st = db.connection().createStatement()) {
                    st.executeUpdate("DELETE FROM RecentFiles WHERE id NOT IN "
                            + "(SELECT id FROM RecentFiles ORDER BY opened_at DESC LIMIT " + LIMIT + ")");
                }
            });
        } catch (SQLException e) {
            bus.publish(new ErrorOccurred("Не вдалося оновити список недавніх файлів", e));
        }
    }

    public List<Path> list() {
        List<Path> paths = new ArrayList<>();
        try (Statement st = storage.db().connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT file_path FROM RecentFiles ORDER BY opened_at DESC")) {
            while (rs.next()) {
                paths.add(Path.of(rs.getString(1)));
            }
        } catch (SQLException e) {
            bus.publish(new ErrorOccurred("Не вдалося прочитати список недавніх файлів", e));
        }
        return paths;
    }

    public void remove(Path path) {
        try (PreparedStatement st = storage.db().connection().prepareStatement(
                "DELETE FROM RecentFiles WHERE file_path = ?")) {
            st.setString(1, path.toString());
            st.executeUpdate();
        } catch (SQLException e) {
            bus.publish(new ErrorOccurred("Не вдалося оновити список недавніх файлів", e));
        }
    }

    public void clear() {
        try (Statement st = storage.db().connection().createStatement()) {
            st.executeUpdate("DELETE FROM RecentFiles");
        } catch (SQLException e) {
            bus.publish(new ErrorOccurred("Не вдалося очистити список недавніх файлів", e));
        }
    }
}
