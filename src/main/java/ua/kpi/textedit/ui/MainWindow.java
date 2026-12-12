package ua.kpi.textedit.ui;

import ua.kpi.textedit.core.ServiceRegistry;
import ua.kpi.textedit.core.event.ErrorOccurred;
import ua.kpi.textedit.core.event.EventBus;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainWindow extends JFrame {

    private static final int CTRL = InputEvent.CTRL_DOWN_MASK;
    private static final int SHIFT = InputEvent.SHIFT_DOWN_MASK;

    private final ServiceRegistry registry;
    private final JTabbedPane tabs = new JTabbedPane();
    private final StatusBar statusBar = new StatusBar();

    public MainWindow(ServiceRegistry registry, EventBus bus) {
        super("TextEdit");
        this.registry = registry;

        setJMenuBar(createMenuBar());
        add(tabs, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        bus.subscribe(ErrorOccurred.class, e -> SwingUtilities.invokeLater(() -> showError(e)));

        setSize(1000, 700);
        setLocationRelativeTo(null);
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("Файл");
        file.add(item("Новий", KeyEvent.VK_N, CTRL));
        file.add(item("Відкрити...", KeyEvent.VK_O, CTRL));
        file.add(item("Зберегти", KeyEvent.VK_S, CTRL));
        file.add(item("Зберегти як...", KeyEvent.VK_S, CTRL | SHIFT));
        file.addSeparator();
        JMenuItem exit = new JMenuItem("Вихід");
        exit.addActionListener(e -> exit());
        file.add(exit);

        JMenu edit = new JMenu("Правка");
        edit.add(item("Скасувати", KeyEvent.VK_Z, CTRL));
        edit.add(item("Повторити", KeyEvent.VK_Y, CTRL));
        edit.addSeparator();
        edit.add(item("Вирізати", KeyEvent.VK_X, CTRL));
        edit.add(item("Копіювати", KeyEvent.VK_C, CTRL));
        edit.add(item("Вставити", KeyEvent.VK_V, CTRL));
        edit.addSeparator();
        edit.add(item("Знайти...", KeyEvent.VK_F, CTRL));
        edit.add(item("Замінити...", KeyEvent.VK_H, CTRL));

        JMenu navigation = new JMenu("Навігація");
        navigation.add(item("Перейти на рядок / сторінку...", KeyEvent.VK_G, CTRL));
        navigation.addSeparator();
        navigation.add(item("Додати / зняти закладку", KeyEvent.VK_F2, CTRL));
        navigation.add(item("Наступна закладка", KeyEvent.VK_F2, 0));
        navigation.add(item("Попередня закладка", KeyEvent.VK_F2, SHIFT));
        navigation.add(item("Список закладок...", 0, 0));

        JMenu macros = new JMenu("Макроси");
        macros.add(item("Почати / зупинити запис", KeyEvent.VK_R, CTRL | SHIFT));
        macros.add(item("Відтворити останній", KeyEvent.VK_P, CTRL | SHIFT));
        macros.add(item("Керування макросами...", 0, 0));

        JMenu snippets = new JMenu("Сніпети");
        snippets.add(item("Підказки", KeyEvent.VK_SPACE, CTRL));
        snippets.add(item("Керування сніпетами...", 0, 0));

        JMenu settings = new JMenu("Налаштування");
        settings.add(item("Кодування...", 0, 0));
        settings.add(item("Параметри...", 0, 0));

        JMenu help = new JMenu("Довідка");
        JMenuItem about = new JMenuItem("Про програму");
        about.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "TextEdit 0.1\nТекстовий редактор з підтримкою кодувань,\nмакросів, сніпетів і підсвічування Java.",
                "Про програму", JOptionPane.INFORMATION_MESSAGE));
        help.add(about);

        bar.add(file);
        bar.add(edit);
        bar.add(navigation);
        bar.add(macros);
        bar.add(snippets);
        bar.add(settings);
        bar.add(help);
        return bar;
    }

    private JMenuItem item(String text, int key, int modifiers) {
        JMenuItem item = new JMenuItem(text);
        if (key != 0) {
            item.setAccelerator(KeyStroke.getKeyStroke(key, modifiers));
        }
        item.setEnabled(false);
        return item;
    }

    private void showError(ErrorOccurred event) {
        JOptionPane.showMessageDialog(this, event.message(), "Помилка", JOptionPane.ERROR_MESSAGE);
    }

    private void exit() {
        dispose();
        registry.stopAll();
        System.exit(0);
    }

    public StatusBar statusBar() {
        return statusBar;
    }

    public JTabbedPane tabs() {
        return tabs;
    }
}
