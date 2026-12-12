package ua.kpi.textedit.editing;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class EditService implements IService {

    public static final String NAME = "edit";

    private final EventBus bus;
    private final TextSearch search = new TextSearch();
    private final Map<Document, Session> sessions = new ConcurrentHashMap<>();

    private record Session(TextBuffer buffer, HistoryManager history) {
    }

    public EditService(EventBus bus) {
        this.bus = bus;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        bus.subscribe(DocumentEvents.Saved.class, e -> withSession(e.document(), s -> s.history().markSaved()));
        bus.subscribe(DocumentEvents.EncodingChanged.class, e -> withSession(e.document(), s -> s.history().markUnsaved()));
        bus.subscribe(DocumentEvents.Reloaded.class, e -> withSession(e.document(), s -> s.history().clear()));
        bus.subscribe(DocumentEvents.Closed.class, e -> detach(e.document()));
    }

    @Override
    public void stop() {
        sessions.clear();
    }

    public void attach(Document document) {
        sessions.computeIfAbsent(document, d -> {
            TextBuffer buffer = new TextBuffer(d);
            HistoryManager history = new HistoryManager();
            history.addListener(() -> bus.publish(new EditEvents.HistoryChanged(d)));
            d.content().setDocumentFilter(new EditFilter(buffer, history));
            return new Session(buffer, history);
        });
    }

    public void detach(Document document) {
        Session session = sessions.remove(document);
        if (session != null) {
            document.content().setDocumentFilter(null);
        }
    }

    public HistoryManager history(Document document) {
        return session(document).history();
    }

    public TextBuffer buffer(Document document) {
        return session(document).buffer();
    }

    public void execute(Document document, ICommand command) {
        session(document).history().execute(command);
    }

    public int undo(Document document) {
        HistoryManager history = history(document);
        ICommand command = history.undo();
        syncModified(document, history);
        return command instanceof TextCommand text ? text.caretAfterUndo() : -1;
    }

    public int redo(Document document) {
        HistoryManager history = history(document);
        ICommand command = history.redo();
        syncModified(document, history);
        return command instanceof TextCommand text ? text.caretAfterExecute() : -1;
    }

    public void replace(Document document, int start, int end, String replacement) {
        execute(document, new ReplaceTextCommand(buffer(document), start, end - start, replacement));
    }

    public int replaceAll(Document document, String query, String replacement, SearchOptions options) {
        TextBuffer buffer = buffer(document);
        List<TextSearch.Match> matches = search.findAll(buffer.text(), query, options, replacement);
        if (matches.isEmpty()) {
            return 0;
        }
        List<ICommand> commands = new ArrayList<>();
        for (int i = matches.size() - 1; i >= 0; i--) {
            TextSearch.Match match = matches.get(i);
            commands.add(new ReplaceTextCommand(buffer, match.start(), match.length(), match.replacement()));
        }
        execute(document, new CompositeCommand("Замінити все (" + matches.size() + ")", commands));
        return matches.size();
    }

    public TextSearch search() {
        return search;
    }

    private void syncModified(Document document, HistoryManager history) {
        if (history.isAtSavedState()) {
            document.setModified(false);
        }
    }

    private Session session(Document document) {
        attach(document);
        return sessions.get(document);
    }

    private void withSession(Document document, Consumer<Session> action) {
        Session session = sessions.get(document);
        if (session != null) {
            action.accept(session);
        }
    }
}
