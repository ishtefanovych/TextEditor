package ua.kpi.textedit.settings;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.Event;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.storage.StorageException;
import ua.kpi.textedit.storage.StorageService;

import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SettingsService implements IService {

    public static final String NAME = "settings";

    public static final String FONT_FAMILY = "editor.font.family";
    public static final String FONT_SIZE = "editor.font.size";
    public static final String TAB_SIZE = "editor.tab.size";
    public static final String PAGE_LINES = "navigation.page.lines";
    public static final String HIGHLIGHT = "highlight.enabled";
    public static final String AUTO_COMPLETION = "completion.auto";
    public static final String RESTORE_SESSION = "session.restore";
    public static final String SESSION_FILES = "session.files";
    public static final String SESSION_ACTIVE = "session.active";
    public static final String WINDOW_BOUNDS = "window.bounds";
    public static final String WINDOW_MAXIMIZED = "window.maximized";
    public static final String LAST_DIRECTORY = "dialog.lastDirectory";

    public record Changed() implements Event {
    }

    private final SettingsRepository repository;
    private final EventBus bus;
    private final Map<String, String> values = new ConcurrentHashMap<>();

    public SettingsService(StorageService storage, EventBus bus) {
        this.repository = new SettingsRepository(storage);
        this.bus = bus;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        try {
            values.clear();
            values.putAll(repository.loadAll());
        } catch (SQLException e) {
            throw new StorageException("Не вдалося завантажити налаштування", e);
        }
    }

    @Override
    public void stop() {
    }

    public String getString(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    public int getInt(String key, int defaultValue, int min, int max) {
        try {
            int value = Integer.parseInt(values.get(key));
            return value < min || value > max ? defaultValue : value;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = values.get(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    public void set(String key, Object value) {
        String text = String.valueOf(value);
        try {
            repository.save(key, text);
            values.put(key, text);
        } catch (SQLException e) {
            throw new StorageException("Не вдалося зберегти налаштування", e);
        }
    }

    public void applied() {
        bus.publish(new Changed());
    }

    public String fontFamily() {
        return getString(FONT_FAMILY, "Monospaced");
    }

    public int fontSize() {
        return getInt(FONT_SIZE, 14, 8, 40);
    }

    public int tabSize() {
        return getInt(TAB_SIZE, 4, 1, 16);
    }

    public int pageLines() {
        return getInt(PAGE_LINES, 50, 10, 1000);
    }

    public boolean highlight() {
        return getBoolean(HIGHLIGHT, true);
    }

    public boolean autoCompletion() {
        return getBoolean(AUTO_COMPLETION, true);
    }

    public boolean restoreSession() {
        return getBoolean(RESTORE_SESSION, true);
    }
}
