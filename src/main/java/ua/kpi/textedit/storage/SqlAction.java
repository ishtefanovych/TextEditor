package ua.kpi.textedit.storage;

import java.sql.SQLException;

@FunctionalInterface
public interface SqlAction {

    void run() throws SQLException;
}
