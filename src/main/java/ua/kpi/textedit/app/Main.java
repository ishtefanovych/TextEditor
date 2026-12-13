package ua.kpi.textedit.app;

import ua.kpi.textedit.bookmark.BookmarkService;
import ua.kpi.textedit.bookmark.NavigationService;
import ua.kpi.textedit.core.ServiceRegistry;
import ua.kpi.textedit.core.event.ErrorOccurred;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.highlight.HighlightService;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.settings.RecentFilesService;
import ua.kpi.textedit.settings.SettingsService;
import ua.kpi.textedit.snippet.CompletionService;
import ua.kpi.textedit.snippet.SnippetService;
import ua.kpi.textedit.storage.StorageService;
import ua.kpi.textedit.ui.MainWindow;
import ua.kpi.textedit.ui.UiStrings;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.plaf.metal.OceanTheme;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Main {

    private static long lastErrorDialog;

    public static void main(String[] args) {
        Locale.setDefault(Locale.of("uk", "UA"));
        AppLog.init(AppPaths.dataDir());
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> showUnexpected(e));
        installLookAndFeel();
        UiStrings.install();

        EventBus bus = new EventBus();
        ServiceRegistry registry = new ServiceRegistry();
        bus.subscribe(ErrorOccurred.class, e -> AppLog.error(e.message(), e.cause()));

        try {
            StorageService storage = new StorageService(AppPaths.database());
            EncodingService encodings = new EncodingService();
            EditService edits = new EditService(bus);
            SnippetService snippets = new SnippetService(storage);
            registry.register(storage);
            registry.register(new SettingsService(storage, bus));
            registry.register(encodings);
            registry.register(new DocumentService(encodings, bus));
            registry.register(edits);
            registry.register(new MacroService(storage, edits, bus));
            registry.register(snippets);
            registry.register(new CompletionService(snippets));
            registry.register(new BookmarkService(storage, bus));
            registry.register(new NavigationService());
            registry.register(new HighlightService(bus));
            registry.register(new RecentFilesService(storage, bus));
            registry.startAll();
            AppLog.info("Запуск, сервіси: " + registry.names());
        } catch (RuntimeException e) {
            AppLog.error("Не вдалося запустити програму", e);
            JOptionPane.showMessageDialog(null,
                    "Не вдалося запустити програму:\n" + e.getMessage(),
                    "TextEdit", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow(registry, bus);
            window.setVisible(true);
            SettingsService settings = registry.get(SettingsService.class);
            if (args.length > 0) {
                List<Path> paths = new ArrayList<>();
                for (String arg : args) {
                    paths.add(Path.of(arg));
                }
                window.files().openAll(paths, paths.size() - 1);
            } else if (settings.restoreSession() && !window.sessionFiles().isEmpty()) {
                window.files().openAll(window.sessionFiles(), window.sessionActive());
            } else {
                window.files().newDocument();
            }
        });
    }

    private static void installLookAndFeel() {
        System.setProperty("swing.plaf.metal.controlFont", "Dialog-PLAIN-13");
        System.setProperty("swing.plaf.metal.userFont", "Dialog-PLAIN-13");
        System.setProperty("swing.plaf.metal.systemFont", "Dialog-PLAIN-13");
        System.setProperty("swing.plaf.metal.smallFont", "Dialog-PLAIN-12");
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        try {
            MetalLookAndFeel.setCurrentTheme(new OceanTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception ignored) {
        }
        JFrame.setDefaultLookAndFeelDecorated(true);
        JDialog.setDefaultLookAndFeelDecorated(true);
    }

    private static void showUnexpected(Throwable e) {
        AppLog.error("Непередбачена помилка", e);
        long now = System.currentTimeMillis();
        if (now - lastErrorDialog < 3000) {
            return;
        }
        lastErrorDialog = now;
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                "Сталася непередбачена помилка:\n" + e
                        + "\n\nПрограма продовжує роботу, відкриті документи не втрачено.\n"
                        + "Подробиці записано в журнал: " + AppPaths.dataDir().resolve("textedit.log"),
                "TextEdit", JOptionPane.ERROR_MESSAGE));
    }
}
