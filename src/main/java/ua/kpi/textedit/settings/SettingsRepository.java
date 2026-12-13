package ua.kpi.textedit.settings;

import ua.kpi.textedit.storage.StorageService;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

public class SettingsRepository {

    private final StorageService storage;

    public SettingsRepository(StorageService storage) {
        this.storage = storage;
    }

    public Map<String, String> loadAll() throws SQLException {
        Map<String, String> values = new HashMap<>();
        try (Statement st = storage.db().connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT key, value FROM Settings")) {
            while (rs.next()) {
                values.put(rs.getString(1), rs.getString(2));
            }
        }
        return values;
    }

    public void save(String key, String value) throws SQLException {
        try (PreparedStatement st = storage.db().connection().prepareStatement(
                "INSERT INTO Settings(key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value")) {
            st.setString(1, key);
            st.setString(2, value);
            st.executeUpdate();
        }
    }
}
