package ua.kpi.textedit.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class DatabaseContext implements AutoCloseable {

    private final Connection connection;

    public DatabaseContext(String url) throws SQLException {
        connection = DriverManager.getConnection(url);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
    }

    public Connection connection() {
        return connection;
    }

    public int schemaVersion() throws SQLException {
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.getInt(1);
        }
    }

    public void migrate() throws SQLException {
        int current = schemaVersion();
        for (int version = current; version < Migrations.latestVersion(); version++) {
            List<String> scripts = Migrations.ALL.get(version);
            int target = version + 1;
            inTransaction(() -> {
                try (Statement st = connection.createStatement()) {
                    for (String sql : scripts) {
                        st.execute(sql);
                    }
                    st.execute("PRAGMA user_version = " + target);
                }
            });
        }
    }

    public void begin() throws SQLException {
        connection.setAutoCommit(false);
    }

    public void commit() throws SQLException {
        connection.commit();
        connection.setAutoCommit(true);
    }

    public void rollback() throws SQLException {
        connection.rollback();
        connection.setAutoCommit(true);
    }

    public void inTransaction(SqlAction action) throws SQLException {
        begin();
        try {
            action.run();
            commit();
        } catch (SQLException | RuntimeException e) {
            rollback();
            throw e;
        }
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
