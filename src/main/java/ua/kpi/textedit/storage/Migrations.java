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


    private static final List<String> V2 = List.of(
            snippet("psvm", "public static void main(String[] args) {\n\t$0\n}", "Метод main"),
            snippet("sout", "System.out.println($0);", "Вивід у консоль"),
            snippet("fori", "for (int i = 0; i < ${1:n}; i++) {\n\t$0\n}", "Цикл з лічильником"),
            snippet("iter", "for (${1:String} ${2:item} : ${3:items}) {\n\t$0\n}", "Цикл for-each"),
            snippet("ifn", "if (${1:value} == null) {\n\t$0\n}", "Перевірка на null"),
            snippet("try", "try {\n\t$0\n} catch (${1:Exception} e) {\n\te.printStackTrace();\n}", "Блок try-catch"),
            snippet("cls", "public class ${FILE} {\n\n\t$0\n}", "Клас з назвою файлу"),
            snippet("todo", "// TODO ${DATE}: $0", "Коментар TODO з датою")
    );

    public static final List<List<String>> ALL = List.of(V1, V2);

    private Migrations() {
    }

    private static String snippet(String abbreviation, String template, String description) {
        return "INSERT INTO Snippets(abbreviation, template, description, language) VALUES ('"
                + abbreviation + "', '" + template + "', '"
                + description + "', 'java')";
    }

    public static int latestVersion() {
        return ALL.size();
    }
}
