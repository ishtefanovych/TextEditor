package ua.kpi.textedit.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class AppLog {

    private static final Logger LOG = Logger.getLogger("TextEdit");

    private AppLog() {
    }

    public static void init(Path directory) {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT %4$s %5$s%6$s%n");
        try {
            Files.createDirectories(directory);
            FileHandler handler = new FileHandler(directory.resolve("textedit.log").toString(), 1_000_000, 1, true);
            handler.setEncoding("UTF-8");
            handler.setFormatter(new SimpleFormatter());
            LOG.addHandler(handler);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Не вдалося відкрити файл журналу", e);
        }
    }

    public static void info(String message) {
        LOG.info(message);
    }

    public static void error(String message, Throwable cause) {
        LOG.log(Level.SEVERE, message, cause);
    }
}
