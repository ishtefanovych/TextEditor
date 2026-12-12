package ua.kpi.textedit.storage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseContextTest {

    private DatabaseContext db;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseContext("jdbc:sqlite::memory:");
        db.migrate();
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    private int count(String sql) throws SQLException {
        try (Statement st = db.connection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.getInt(1);
        }
    }

    @Test
    void createsAllTables() throws SQLException {
        Set<String> tables = new HashSet<>();
        try (Statement st = db.connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }

        assertTrue(tables.containsAll(Set.of(
                "Macros", "MacroSteps", "Snippets", "Bookmarks", "RecentFiles", "Settings")));
    }

    @Test
    void setsSchemaVersion() throws SQLException {
        assertEquals(Migrations.latestVersion(), db.schemaVersion());
    }

    @Test
    void secondMigrateDoesNothing() throws SQLException {
        assertDoesNotThrow(() -> db.migrate());
        assertEquals(Migrations.latestVersion(), db.schemaVersion());
    }

    @Test
    void rollsBackFailedTransaction() throws SQLException {
        assertThrows(SQLException.class, () -> db.inTransaction(() -> {
            try (Statement st = db.connection().createStatement()) {
                st.execute("INSERT INTO Macros(name) VALUES ('test')");
                st.execute("INSERT INTO Macros(name) VALUES ('test')");
            }
        }));

        assertEquals(0, count("SELECT COUNT(*) FROM Macros"));
    }

    @Test
    void deletingMacroDeletesItsSteps() throws SQLException {
        try (Statement st = db.connection().createStatement()) {
            st.execute("INSERT INTO Macros(id, name) VALUES (1, 'comment')");
            st.execute("INSERT INTO MacroSteps(macro_id, position, command_type) VALUES (1, 0, 'LineStart')");
            st.execute("INSERT INTO MacroSteps(macro_id, position, command_type) VALUES (1, 1, 'InsertText')");
            st.execute("DELETE FROM Macros WHERE id = 1");
        }

        assertEquals(0, count("SELECT COUNT(*) FROM MacroSteps"));
    }
}
