package ua.kpi.textedit.bookmark;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.ErrorOccurred;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentEvents;
import ua.kpi.textedit.storage.StorageService;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BookmarkService implements IService {

    public static final String NAME = "bookmark";

    private final EventBus bus;
    private final BookmarkRepository repository;
    private final Map<Document, BookmarkSet> sets = new ConcurrentHashMap<>();

    public BookmarkService(StorageService storage, EventBus bus) {
        this.bus = bus;
        this.repository = new BookmarkRepository(storage);
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        bus.subscribe(DocumentEvents.Saved.class, e -> persist(e.document()));
        bus.subscribe(DocumentEvents.Reloaded.class, e -> load(e.document()));
        bus.subscribe(DocumentEvents.Closed.class, e -> detach(e.document()));
    }

    @Override
    public void stop() {
        sets.clear();
    }

    public void attach(Document document) {
        if (sets.containsKey(document)) {
            return;
        }
        BookmarkSet set = new BookmarkSet(document.content(),
                () -> bus.publish(new BookmarkEvents.Changed(document)));
        document.content().addDocumentListener(set);
        sets.put(document, set);
        load(document);
    }

    public void detach(Document document) {
        BookmarkSet set = sets.remove(document);
        if (set != null) {
            document.content().removeDocumentListener(set);
        }
    }

    public boolean toggle(Document document, int line) {
        boolean added = set(document).toggle(line);
        if (!document.isModified()) {
            persist(document);
        }
        return added;
    }

    public boolean has(Document document, int line) {
        BookmarkSet set = sets.get(document);
        return set != null && set.contains(line);
    }

    public List<Integer> lines(Document document) {
        return set(document).lines();
    }

    public Integer next(Document document, int fromLine) {
        return set(document).next(fromLine);
    }

    public Integer previous(Document document, int fromLine) {
        return set(document).previous(fromLine);
    }

    public void remove(Document document, int line) {
        if (has(document, line)) {
            toggle(document, line);
        }
    }

    public void clear(Document document) {
        set(document).clear();
        if (!document.isModified()) {
            persist(document);
        }
    }

    private BookmarkSet set(Document document) {
        attach(document);
        return sets.get(document);
    }

    private void load(Document document) {
        BookmarkSet set = sets.get(document);
        if (set == null || document.path() == null) {
            return;
        }
        try {
            set.set(repository.findLines(document.path()));
        } catch (SQLException e) {
            bus.publish(new ErrorOccurred("Не вдалося завантажити закладки", e));
        }
    }

    private void persist(Document document) {
        BookmarkSet set = sets.get(document);
        if (set == null || document.path() == null) {
            return;
        }
        try {
            repository.replaceLines(document.path(), set.lines());
        } catch (SQLException e) {
            bus.publish(new ErrorOccurred("Не вдалося зберегти закладки", e));
        }
    }
}
