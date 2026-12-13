package ua.kpi.textedit.highlight;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentEvents;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class HighlightService implements IService {

    public static final String NAME = "highlight";

    private final EventBus bus;
    private final HighlightStrategy plain = new PlainTextStrategy();
    private final List<HighlightStrategy> strategies = List.of(new JavaHighlightStrategy(), plain);
    private final Map<Document, DocumentHighlighter> highlighters = new ConcurrentHashMap<>();
    private boolean enabled = true;

    public HighlightService(EventBus bus) {
        this.bus = bus;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        bus.subscribe(DocumentEvents.Saved.class, e -> detectAgain(e.document()));
        bus.subscribe(DocumentEvents.Closed.class, e -> detach(e.document()));
    }

    @Override
    public void stop() {
        highlighters.clear();
    }

    public void attach(Document document) {
        highlighters.computeIfAbsent(document, d -> {
            DocumentHighlighter highlighter = new DocumentHighlighter(d.content(), strategyFor(d));
            d.content().addDocumentListener(highlighter);
            return highlighter;
        });
    }

    public void detach(Document document) {
        DocumentHighlighter highlighter = highlighters.remove(document);
        if (highlighter != null) {
            document.content().removeDocumentListener(highlighter);
        }
    }

    public List<Token> tokens(Document document, int line) {
        DocumentHighlighter highlighter = highlighters.get(document);
        if (!enabled || highlighter == null) {
            return List.of();
        }
        return highlighter.tokens(line);
    }

    public List<HighlightStrategy> strategies() {
        return strategies;
    }

    public HighlightStrategy strategy(Document document) {
        DocumentHighlighter highlighter = highlighters.get(document);
        return highlighter != null ? highlighter.strategy() : strategyFor(document);
    }

    public void setStrategy(Document document, HighlightStrategy strategy) {
        attach(document);
        highlighters.get(document).setStrategy(strategy);
        bus.publish(new HighlightEvents.Changed(document));
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        for (Document document : highlighters.keySet()) {
            bus.publish(new HighlightEvents.Changed(document));
        }
    }

    public HighlightStrategy strategyFor(Document document) {
        String fileName = document.path() != null ? document.path().getFileName().toString() : document.title();
        for (HighlightStrategy strategy : strategies) {
            if (strategy != plain && strategy.supports(fileName)) {
                return strategy;
            }
        }
        return plain;
    }

    private void detectAgain(Document document) {
        DocumentHighlighter highlighter = highlighters.get(document);
        if (highlighter == null) {
            return;
        }
        HighlightStrategy detected = strategyFor(document);
        if (detected != plain && highlighter.strategy() != detected) {
            setStrategy(document, detected);
        }
    }
}
