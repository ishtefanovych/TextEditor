package ua.kpi.textedit.ui;

import ua.kpi.textedit.app.AppLog;
import ua.kpi.textedit.bookmark.BookmarkEvents;
import ua.kpi.textedit.bookmark.BookmarkService;
import ua.kpi.textedit.bookmark.NavigationService;
import ua.kpi.textedit.core.ServiceRegistry;
import ua.kpi.textedit.core.event.ErrorOccurred;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentEvents;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.editing.EditEvents;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.editing.HistoryManager;
import ua.kpi.textedit.encoding.BomDetector;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.highlight.HighlightEvents;
import ua.kpi.textedit.highlight.HighlightService;
import ua.kpi.textedit.highlight.HighlightStrategy;
import ua.kpi.textedit.macro.MacroEvents;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.snippet.CompletionService;
import ua.kpi.textedit.settings.RecentFilesService;
import ua.kpi.textedit.settings.SettingsService;
import ua.kpi.textedit.snippet.SnippetService;
import ua.kpi.textedit.storage.StorageException;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MainWindow extends JFrame {

    private static final int CTRL = InputEvent.CTRL_DOWN_MASK;
    private static final int SHIFT = InputEvent.SHIFT_DOWN_MASK;

    private final ServiceRegistry registry;
    private final EncodingService encodings;
    private final EditService edits;
    private final FileActions files;
    private final FindReplaceDialog findDialog;
    private final MacroService macros;
    private final MacroActions macroActions;
    private final SnippetService snippets;
    private final CompletionService completion;
    private final BookmarkService bookmarks;
    private final NavigationService navigation;
    private final HighlightService highlight;
    private final JMenu syntaxMenu = new JMenu("Синтаксис");
    private final ButtonGroup syntaxGroup = new ButtonGroup();
    private final JMenuItem recordItem = new JMenuItem("Почати запис");
    private final JMenuItem undoItem = new JMenuItem("Скасувати");
    private final JMenuItem redoItem = new JMenuItem("Повторити");
    private final JTabbedPane tabs = new JTabbedPane();
    private final StatusBar statusBar = new StatusBar();
    private final JMenu reopenMenu = new JMenu("Перевідкрити в кодуванні");
    private final JMenu convertMenu = new JMenu("Перетворити на кодування");
    private final JCheckBoxMenuItem bomItem = new JCheckBoxMenuItem("Зберігати з BOM");
    private final JMenu recentMenu = new JMenu("Недавні файли");
    private final SettingsService settings;
    private final RecentFilesService recent;

    public MainWindow(ServiceRegistry registry, EventBus bus) {
        super("TextEdit");
        this.registry = registry;
        this.encodings = registry.get(EncodingService.class);
        this.edits = registry.get(EditService.class);
        this.settings = registry.get(SettingsService.class);
        this.recent = registry.get(RecentFilesService.class);
        this.files = new FileActions(this, registry.get(DocumentService.class), settings);
        this.findDialog = new FindReplaceDialog(this, edits);
        this.macros = registry.get(MacroService.class);
        this.macroActions = new MacroActions(this, macros);
        this.snippets = registry.get(SnippetService.class);
        this.completion = registry.get(CompletionService.class);
        this.bookmarks = registry.get(BookmarkService.class);
        this.navigation = registry.get(NavigationService.class);
        this.highlight = registry.get(HighlightService.class);

        setJMenuBar(createMenuBar());
        add(tabs, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
        tabs.addChangeListener(e -> updateStatus());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        bus.subscribe(ErrorOccurred.class, e -> SwingUtilities.invokeLater(() -> showError(e.message(), e.cause())));
        bus.subscribe(DocumentEvents.Opened.class, e -> SwingUtilities.invokeLater(() ->
                statusBar.setMessage("Відкрито " + e.document().title() + " за " + e.millis() + " мс, кодування "
                        + e.document().charset().name())));
        bus.subscribe(DocumentEvents.Saved.class, e -> SwingUtilities.invokeLater(this::refreshTabs));
        bus.subscribe(DocumentEvents.EncodingChanged.class, e -> SwingUtilities.invokeLater(this::refreshTabs));
        bus.subscribe(DocumentEvents.Reloaded.class, e -> SwingUtilities.invokeLater(this::refreshTabs));
        bus.subscribe(EditEvents.HistoryChanged.class, e -> SwingUtilities.invokeLater(this::updateEditMenu));
        bus.subscribe(BookmarkEvents.Changed.class, e -> SwingUtilities.invokeLater(() -> {
            for (EditorTab tab : editorTabs()) {
                if (tab.document() == e.document()) {
                    tab.repaintGutter();
                }
            }
        }));
        bus.subscribe(HighlightEvents.Changed.class, e -> SwingUtilities.invokeLater(() -> {
            for (EditorTab tab : editorTabs()) {
                if (tab.document() == e.document()) {
                    tab.textArea().repaint();
                }
            }
            updateStatus();
        }));
        bus.subscribe(SettingsService.Changed.class, e -> SwingUtilities.invokeLater(this::applySettings));
        bus.subscribe(MacroEvents.RecordingChanged.class, e -> SwingUtilities.invokeLater(() -> {
            statusBar.setRecording(e.recording());
            recordItem.setText(e.recording() ? "Зупинити запис" : "Почати запис");
        }));

        setIconImages(loadIcons());
        restoreBounds();
        applySettings();
    }

    private List<Image> loadIcons() {
        List<Image> icons = new ArrayList<>();
        for (int size : new int[]{16, 32, 48, 256}) {
            URL url = getClass().getResource("/icons/textedit-" + size + ".png");
            if (url != null) {
                icons.add(Toolkit.getDefaultToolkit().getImage(url));
            }
        }
        return icons;
    }

    private Font editorFont() {
        return new Font(settings.fontFamily(), Font.PLAIN, settings.fontSize());
    }

    private void applySettings() {
        Font font = editorFont();
        for (EditorTab tab : editorTabs()) {
            tab.applySettings(font, settings.tabSize());
        }
        navigation.setLinesPerPage(settings.pageLines());
        if (highlight.isEnabled() != settings.highlight()) {
            highlight.setEnabled(settings.highlight());
        }
        updateStatus();
    }

    private void restoreBounds() {
        setSize(1000, 700);
        setLocationRelativeTo(null);
        String[] parts = settings.getString(SettingsService.WINDOW_BOUNDS, "").split(",");
        if (parts.length == 4) {
            try {
                Rectangle bounds = new Rectangle(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                if (bounds.width >= 400 && bounds.height >= 300 && screen.intersects(bounds)) {
                    setBounds(bounds);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        if (settings.getBoolean(SettingsService.WINDOW_MAXIMIZED, false)) {
            setExtendedState(MAXIMIZED_BOTH);
        }
    }

    private void saveSession(List<Path> openFiles, int active) {
        try {
            boolean maximized = (getExtendedState() & MAXIMIZED_BOTH) == MAXIMIZED_BOTH;
            settings.set(SettingsService.WINDOW_MAXIMIZED, maximized);
            if (!maximized) {
                Rectangle b = getBounds();
                settings.set(SettingsService.WINDOW_BOUNDS, b.x + "," + b.y + "," + b.width + "," + b.height);
            }
            StringBuilder paths = new StringBuilder();
            for (Path path : openFiles) {
                paths.append(path).append('\n');
            }
            settings.set(SettingsService.SESSION_FILES, paths.toString());
            settings.set(SettingsService.SESSION_ACTIVE, active);
        } catch (StorageException e) {
            AppLog.error("Не вдалося зберегти сеанс", e);
        }
    }

    public List<Path> sessionFiles() {
        List<Path> paths = new ArrayList<>();
        for (String line : settings.getString(SettingsService.SESSION_FILES, "").split("\n")) {
            if (!line.isBlank() && Files.isRegularFile(Path.of(line))) {
                paths.add(Path.of(line));
            }
        }
        return paths;
    }

    public int sessionActive() {
        return settings.getInt(SettingsService.SESSION_ACTIVE, 0, 0, 1000);
    }

    private void rebuildRecentMenu() {
        recentMenu.removeAll();
        List<Path> paths = recent.list();
        if (paths.isEmpty()) {
            JMenuItem empty = new JMenuItem("(порожньо)");
            empty.setEnabled(false);
            recentMenu.add(empty);
            return;
        }
        int number = 1;
        for (Path path : paths) {
            String parent = path.getParent() != null ? path.getParent().toString() : "";
            JMenuItem item = item(number++ + ". " + path.getFileName() + "   —   " + parent, 0, 0, () -> openRecent(path));
            item.setToolTipText(path.toString());
            recentMenu.add(item);
        }
        recentMenu.addSeparator();
        recentMenu.add(item("Очистити список", 0, 0, recent::clear));
    }

    private void openRecent(Path path) {
        if (!Files.isRegularFile(path)) {
            JOptionPane.showMessageDialog(this, "Файл не знайдено:\n" + path + "\nЙого буде прибрано зі списку.",
                    "Недавні файли", JOptionPane.WARNING_MESSAGE);
            recent.remove(path);
            return;
        }
        files.openPath(path);
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("Файл");
        file.add(item("Новий", KeyEvent.VK_N, CTRL, files::newDocument));
        file.add(item("Відкрити...", KeyEvent.VK_O, CTRL, files::open));
        recentMenu.addMenuListener(new MenuListener() {
            @Override
            public void menuSelected(MenuEvent e) {
                rebuildRecentMenu();
            }

            @Override
            public void menuDeselected(MenuEvent e) {
            }

            @Override
            public void menuCanceled(MenuEvent e) {
            }
        });
        file.add(recentMenu);
        file.addSeparator();
        file.add(item("Зберегти", KeyEvent.VK_S, CTRL, () -> files.save(currentTab())));
        file.add(item("Зберегти як...", KeyEvent.VK_S, CTRL | SHIFT, () -> files.saveAs(currentTab())));
        file.add(item("Закрити вкладку", KeyEvent.VK_W, CTRL, () -> files.close(currentTab())));
        file.addSeparator();
        file.add(item("Вихід", 0, 0, this::exit));

        JMenu edit = new JMenu("Правка");
        undoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, CTRL));
        undoItem.addActionListener(e -> undo());
        redoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, CTRL));
        redoItem.addActionListener(e -> redo());
        edit.add(undoItem);
        edit.add(redoItem);
        edit.addSeparator();
        edit.add(item("Вирізати", KeyEvent.VK_X, CTRL, () -> withTab(t -> t.textArea().cut())));
        edit.add(item("Копіювати", KeyEvent.VK_C, CTRL, () -> withTab(t -> t.textArea().copy())));
        edit.add(item("Вставити", KeyEvent.VK_V, CTRL, () -> withTab(t -> t.textArea().paste())));
        edit.add(item("Виділити все", KeyEvent.VK_A, CTRL, () -> withTab(t -> t.textArea().selectAll())));
        edit.addSeparator();
        edit.add(item("Знайти...", KeyEvent.VK_F, CTRL, () -> withTab(t -> findDialog.open(false))));
        edit.add(item("Наступний збіг", KeyEvent.VK_F3, 0, () -> findAgain(true)));
        edit.add(item("Попередній збіг", KeyEvent.VK_F3, SHIFT, () -> findAgain(false)));
        edit.add(item("Замінити...", KeyEvent.VK_H, CTRL, () -> withTab(t -> findDialog.open(true))));

        JMenu encoding = new JMenu("Кодування");
        for (Charset charset : encodings.supported()) {
            reopenMenu.add(item(charset.name(), 0, 0, () -> files.reopenIn(currentTab(), charset)));
            convertMenu.add(item(charset.name(), 0, 0, () -> files.convertTo(currentTab(), charset)));
        }
        bomItem.addActionListener(e -> files.setBom(currentTab(), bomItem.isSelected()));
        encoding.add(reopenMenu);
        encoding.add(convertMenu);
        encoding.addSeparator();
        encoding.add(bomItem);

        JMenu navigationMenu = new JMenu("Навігація");
        navigationMenu.add(item("Перейти на рядок / сторінку...", KeyEvent.VK_G, CTRL,
                () -> withTab(t -> new GoToDialog(this, t, navigation).setVisible(true))));
        navigationMenu.addSeparator();
        navigationMenu.add(item("Додати / зняти закладку", KeyEvent.VK_F2, CTRL, () -> withTab(this::toggleBookmark)));
        navigationMenu.add(item("Наступна закладка", KeyEvent.VK_F2, 0, () -> withTab(t -> jumpToBookmark(t, true))));
        navigationMenu.add(item("Попередня закладка", KeyEvent.VK_F2, SHIFT, () -> withTab(t -> jumpToBookmark(t, false))));
        navigationMenu.add(item("Список закладок...", 0, 0,
                () -> withTab(t -> new BookmarksDialog(this, t, bookmarks).setVisible(true))));
        navigationMenu.add(item("Видалити всі закладки", 0, 0, () -> withTab(t -> bookmarks.clear(t.document()))));

        JMenu macroMenu = new JMenu("Макроси");
        recordItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, CTRL | SHIFT));
        recordItem.addActionListener(e -> withTab(t -> macroActions.toggleRecording()));
        macroMenu.add(recordItem);
        macroMenu.add(item("Відтворити останній", KeyEvent.VK_P, CTRL | SHIFT, () -> withTab(t -> macroActions.playLast())));
        macroMenu.add(item("Відтворити кілька разів...", 0, 0, () -> withTab(t -> macroActions.playLastTimes())));
        macroMenu.addSeparator();
        macroMenu.add(item("Керування макросами...", 0, 0, macroActions::manage));

        JMenu snippetMenu = new JMenu("Сніпети");
        snippetMenu.add(item("Підказки", KeyEvent.VK_SPACE, CTRL,
                () -> withTab(t -> t.snippetSupport().showCompletion())));
        snippetMenu.add(item("Керування сніпетами...", 0, 0,
                () -> new SnippetManagerDialog(this, snippets).setVisible(true)));

        JMenu settingsMenu = new JMenu("Налаштування");
        for (HighlightStrategy strategy : highlight.strategies()) {
            JRadioButtonMenuItem radio = new JRadioButtonMenuItem(strategy.name());
            radio.addActionListener(e -> withTab(t -> highlight.setStrategy(t.document(), strategy)));
            syntaxGroup.add(radio);
            syntaxMenu.add(radio);
        }
        settingsMenu.add(syntaxMenu);
        settingsMenu.addSeparator();
        settingsMenu.add(item("Параметри...", KeyEvent.VK_S, CTRL | InputEvent.ALT_DOWN_MASK,
                () -> new SettingsDialog(this, settings).setVisible(true)));

        JMenu help = new JMenu("Довідка");
        help.add(item("Про програму", 0, 0, () -> JOptionPane.showMessageDialog(this,
                "TextEdit 1.0\nТекстовий редактор з підтримкою кодувань,\nмакросів, сніпетів, закладок і підсвічування Java.\n\nКурсовий проєкт, КПІ ім. Ігоря Сікорського, 2026",
                "Про програму", JOptionPane.INFORMATION_MESSAGE)));

        bar.add(file);
        bar.add(edit);
        bar.add(encoding);
        bar.add(navigationMenu);
        bar.add(macroMenu);
        bar.add(snippetMenu);
        bar.add(settingsMenu);
        bar.add(help);
        return bar;
    }

    private JMenuItem item(String text, int key, int modifiers, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        if (key != 0) {
            item.setAccelerator(KeyStroke.getKeyStroke(key, modifiers));
        }
        item.addActionListener(e -> action.run());
        return item;
    }

    private JMenuItem stub(String text, int key, int modifiers) {
        JMenuItem item = item(text, key, modifiers, () -> {
        });
        item.setEnabled(false);
        return item;
    }

    private void withTab(Consumer<EditorTab> action) {
        EditorTab tab = currentTab();
        if (tab != null) {
            action.accept(tab);
        }
    }

    private void undo() {
        withTab(t -> {
            int caret = edits.undo(t.document());
            if (caret >= 0) {
                t.moveCaret(caret);
            }
            refreshTab(t);
        });
    }

    private void redo() {
        withTab(t -> {
            int caret = edits.redo(t.document());
            if (caret >= 0) {
                t.moveCaret(caret);
            }
            refreshTab(t);
        });
    }

    private void toggleBookmark(EditorTab tab) {
        int line = tab.caretLine() - 1;
        boolean added = bookmarks.toggle(tab.document(), line);
        statusBar.setMessage((added ? "Закладку додано: рядок " : "Закладку знято: рядок ") + (line + 1));
    }

    private void jumpToBookmark(EditorTab tab, boolean forward) {
        int line = tab.caretLine() - 1;
        Integer target = forward ? bookmarks.next(tab.document(), line) : bookmarks.previous(tab.document(), line);
        if (target == null) {
            statusBar.setMessage("Закладок немає. Ctrl+F2 — додати закладку");
            return;
        }
        tab.goToLine(target);
        statusBar.setMessage("Закладка: рядок " + (target + 1));
    }

    private void findAgain(boolean forward) {
        if (!findDialog.hasQuery()) {
            withTab(t -> findDialog.open(false));
        } else if (forward) {
            findDialog.findNext();
        } else {
            findDialog.findPrevious();
        }
    }

    private void updateEditMenu() {
        EditorTab tab = currentTab();
        HistoryManager history = tab != null ? edits.history(tab.document()) : null;
        boolean canUndo = history != null && history.canUndo();
        boolean canRedo = history != null && history.canRedo();
        undoItem.setEnabled(canUndo);
        redoItem.setEnabled(canRedo);
        undoItem.setText(canUndo ? "Скасувати: " + history.undoName() : "Скасувати");
        redoItem.setText(canRedo ? "Повторити: " + history.redoName() : "Повторити");
    }

    public void addTab(Document document) {
        edits.attach(document);
        EditorTab tab = new EditorTab(document);
        tab.applySettings(editorFont(), settings.tabSize());
        MacroRecorder.install(tab.textArea(), macros);
        tab.setSnippetSupport(new SnippetSupport(tab, snippets, completion, edits, macros, statusBar::setMessage,
                settings::autoCompletion));
        bookmarks.attach(document);
        highlight.attach(document);
        tab.textArea().setTokenSource(line -> highlight.tokens(document, line));
        tab.setGutter(new LineGutter(tab.textArea(), line -> bookmarks.has(document, line),
                line -> bookmarks.toggle(document, line)));
        tab.textArea().addCaretListener(e -> updatePosition());
        document.content().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                SwingUtilities.invokeLater(() -> refreshTab(tab));
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                SwingUtilities.invokeLater(() -> refreshTab(tab));
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        tabs.addTab(tab.title(), tab);
        tabs.setSelectedComponent(tab);
        refreshTab(tab);
        tab.textArea().requestFocusInWindow();
    }

    public void removeTab(EditorTab tab) {
        tabs.remove(tab);
        updateStatus();
    }

    public boolean hasTab(Document document) {
        for (EditorTab tab : editorTabs()) {
            if (tab.document() == document) {
                return true;
            }
        }
        return false;
    }

    public void selectTab(Document document) {
        for (EditorTab tab : editorTabs()) {
            if (tab.document() == document) {
                tabs.setSelectedComponent(tab);
                return;
            }
        }
    }

    public EditorTab currentTab() {
        return (EditorTab) tabs.getSelectedComponent();
    }

    public List<EditorTab> editorTabs() {
        List<EditorTab> list = new ArrayList<>();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            list.add((EditorTab) tabs.getComponentAt(i));
        }
        return list;
    }

    private void refreshTab(EditorTab tab) {
        int index = tabs.indexOfComponent(tab);
        if (index < 0) {
            return;
        }
        tabs.setTitleAt(index, tab.title());
        Document document = tab.document();
        tabs.setToolTipTextAt(index, document.path() != null ? document.path().toString() : null);
        if (tab == currentTab()) {
            setTitle(tab.title() + " — TextEdit");
        }
    }

    private void refreshTabs() {
        for (EditorTab tab : editorTabs()) {
            refreshTab(tab);
        }
        updateStatus();
    }

    private void updateStatus() {
        EditorTab tab = currentTab();
        boolean hasTab = tab != null;
        reopenMenu.setEnabled(hasTab && tab.document().path() != null);
        convertMenu.setEnabled(hasTab);
        syntaxMenu.setEnabled(hasTab);
        updateEditMenu();
        if (!hasTab) {
            setTitle("TextEdit");
            statusBar.clearDocumentInfo();
            bomItem.setEnabled(false);
            return;
        }
        Document document = tab.document();
        setTitle(tab.title() + " — TextEdit");
        statusBar.setEncoding(document.charset().name() + (document.hasBom() ? " BOM" : ""));
        statusBar.setLineEnding(document.lineEnding().name());
        bomItem.setEnabled(BomDetector.supportsBom(document.charset()));
        String language = highlight.strategy(document).name();
        statusBar.setLanguage(language);
        for (int i = 0; i < syntaxMenu.getItemCount(); i++) {
            JMenuItem radio = syntaxMenu.getItem(i);
            radio.setSelected(radio.getText().equals(language));
        }
        bomItem.setSelected(document.hasBom());
        updatePosition();
    }

    private void updatePosition() {
        EditorTab tab = currentTab();
        if (tab != null) {
            statusBar.setPosition(tab.caretLine(), tab.caretColumn(), navigation.pageOfLine(tab.caretLine() - 1));
        }
    }

    public void showError(String message, Throwable cause) {
        AppLog.error(message, cause);
        String details = "";
        if (cause instanceof NoSuchFileException) {
            details = "\nФайл не знайдено.";
        } else if (cause != null && cause.getMessage() != null) {
            details = "\n" + cause.getMessage();
        }
        JOptionPane.showMessageDialog(this, message + details, "Помилка", JOptionPane.ERROR_MESSAGE);
    }

    public FileActions files() {
        return files;
    }

    public StatusBar statusBar() {
        return statusBar;
    }

    private void exit() {
        List<Path> openFiles = new ArrayList<>();
        int active = 0;
        for (EditorTab tab : editorTabs()) {
            if (tab.document().path() != null) {
                if (tab == currentTab()) {
                    active = openFiles.size();
                }
                openFiles.add(tab.document().path());
            }
        }
        if (!files.closeAll()) {
            return;
        }
        saveSession(openFiles, active);
        dispose();
        registry.stopAll();
        System.exit(0);
    }
}
