package ua.kpi.textedit.storage;

import java.util.List;

public final class Migrations {

    private static final List<String> V1 = List.of(
            """
            CREATE TABLE Macros (
                id         INTEGER PRIMARY KEY AUTOINCREMENT,
                name       TEXT NOT NULL UNIQUE,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""",
            """
            CREATE TABLE MacroSteps (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                macro_id     INTEGER NOT NULL REFERENCES Macros(id) ON DELETE CASCADE,
                position     INTEGER NOT NULL,
                command_type TEXT NOT NULL,
                params       TEXT,
                UNIQUE (macro_id, position)
            )""",
            """
            CREATE TABLE Snippets (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                abbreviation TEXT NOT NULL UNIQUE,
                template     TEXT NOT NULL,
                description  TEXT,
                language     TEXT NOT NULL DEFAULT 'java'
            )""",
            """
            CREATE TABLE Bookmarks (
                id         INTEGER PRIMARY KEY AUTOINCREMENT,
                file_path  TEXT NOT NULL,
                line       INTEGER NOT NULL,
                comment    TEXT,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (file_path, line)
            )""",
            """
            CREATE TABLE RecentFiles (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                file_path TEXT NOT NULL UNIQUE,
                charset   TEXT,
                opened_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""",
            """
            CREATE TABLE Settings (
                key   TEXT PRIMARY KEY,
                value TEXT
            )"""
    );

    public static final List<List<String>> ALL = List.of(V1);

    private Migrations() {
    }

    public static int latestVersion() {
        return ALL.size();
    }
}
