package ua.kpi.textedit.app;

import ua.kpi.textedit.core.ServiceRegistry;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.storage.StorageService;
import ua.kpi.textedit.ui.MainWindow;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        EventBus bus = new EventBus();
        ServiceRegistry registry = new ServiceRegistry();

        try {
            registry.register(new StorageService(AppPaths.database()));
            registry.startAll();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null,
                    "Не вдалося запустити програму:\n" + e.getMessage(),
                    "TextEdit", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        SwingUtilities.invokeLater(() -> new MainWindow(registry, bus).setVisible(true));
    }
}
