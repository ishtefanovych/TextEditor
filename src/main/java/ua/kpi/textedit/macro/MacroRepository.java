package ua.kpi.textedit.macro;

import ua.kpi.textedit.storage.DatabaseContext;
import ua.kpi.textedit.storage.StorageService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MacroRepository {

    private final StorageService storage;

    public MacroRepository(StorageService storage) {
        this.storage = storage;
    }

    public Macro save(String name, List<MacroStep> steps) throws SQLException {
        DatabaseContext db = storage.db();
        Connection connection = db.connection();
        long[] id = new long[1];
        db.inTransaction(() -> {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM Macros WHERE name = ?")) {
                delete.setString(1, name);
                delete.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO Macros(name) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, name);
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    keys.next();
                    id[0] = keys.getLong(1);
                }
            }
            try (PreparedStatement insertStep = connection.prepareStatement(
                    "INSERT INTO MacroSteps(macro_id, position, command_type, params) VALUES (?, ?, ?, ?)")) {
                for (int i = 0; i < steps.size(); i++) {
                    MacroStep step = steps.get(i);
                    insertStep.setLong(1, id[0]);
                    insertStep.setInt(2, i);
                    insertStep.setString(3, step.action().name());
                    insertStep.setString(4, step.param());
                    insertStep.addBatch();
                }
                insertStep.executeBatch();
            }
        });
        return new Macro(id[0], name, steps);
    }

    public List<Macro> findAll() throws SQLException {
        Connection connection = storage.db().connection();
        Map<Long, String> names = new LinkedHashMap<>();
        Map<Long, List<MacroStep>> steps = new LinkedHashMap<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM Macros ORDER BY name COLLATE NOCASE")) {
            while (rs.next()) {
                names.put(rs.getLong(1), rs.getString(2));
                steps.put(rs.getLong(1), new ArrayList<>());
            }
        }
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT macro_id, command_type, params FROM MacroSteps ORDER BY macro_id, position")) {
            while (rs.next()) {
                List<MacroStep> list = steps.get(rs.getLong(1));
                MacroAction action = parseAction(rs.getString(2));
                if (list != null && action != null) {
                    list.add(new MacroStep(action, rs.getString(3)));
                }
            }
        }
        List<Macro> macros = new ArrayList<>();
        for (Map.Entry<Long, String> entry : names.entrySet()) {
            macros.add(new Macro(entry.getKey(), entry.getValue(), steps.get(entry.getKey())));
        }
        return macros;
    }

    public boolean exists(String name) throws SQLException {
        try (PreparedStatement st = storage.db().connection().prepareStatement("SELECT 1 FROM Macros WHERE name = ?")) {
            st.setString(1, name);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement st = storage.db().connection().prepareStatement("DELETE FROM Macros WHERE id = ?")) {
            st.setLong(1, id);
            st.executeUpdate();
        }
    }

    private static MacroAction parseAction(String name) {
        try {
            return MacroAction.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
