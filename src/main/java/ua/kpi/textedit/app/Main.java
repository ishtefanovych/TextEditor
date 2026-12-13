package ua.kpi.textedit.app;

import ua.kpi.textedit.bookmark.BookmarkService;
import ua.kpi.textedit.bookmark.NavigationService;
import ua.kpi.textedit.core.ServiceRegistry;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.highlight.HighlightService;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.snippet.CompletionService;
import ua.kpi.textedit.snippet.SnippetService;
import ua.kpi.textedit.storage.StorageService;
import ua.kpi.textedit.ui.MainWindow;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        EventBus bus = new EventBus();
        ServiceRegistry registry = new ServiceRegistry();

        try {
            StorageService storage = new StorageService(AppPaths.database());
            EncodingService encodings = new EncodingService();
            EditService edits = new EditService(bus);
            registry.register(storage);
            registry.register(encodings);
            registry.register(new DocumentService(encodings, bus));
            registry.register(edits);
            SnippetService snippets = new SnippetService(storage);
            registry.register(new MacroService(storage, edits, bus));
            registry.register(snippets);
            registry.register(new CompletionService(snippets));
            registry.register(new BookmarkService(storage, bus));
            registry.register(new NavigationService());
            registry.register(new HighlightService(bus));
            registry.startAll();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null,
                    "Не вдалося запустити програму:\n" + e.getMessage(),
                    "TextEdit", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow(registry, bus);
            window.setVisible(true);
            if (args.length == 0) {
                window.files().newDocument();
            }
            for (String arg : args) {
                window.files().openPath(Path.of(arg));
            }
        });
    }
}
