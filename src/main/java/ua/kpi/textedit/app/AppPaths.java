package ua.kpi.textedit.app;

import java.nio.file.Path;

public final class AppPaths {

    private AppPaths() {
    }

    public static Path dataDir() {
        String appData = System.getenv("APPDATA");
        Path base = appData != null
                ? Path.of(appData)
                : Path.of(System.getProperty("user.home"), ".config");
        return base.resolve("TextEdit");
    }

    public static Path database() {
        return dataDir().resolve("textedit.db");
    }
}
