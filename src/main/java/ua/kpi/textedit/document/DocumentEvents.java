package ua.kpi.textedit.document;

import ua.kpi.textedit.core.event.Event;

public final class DocumentEvents {

    private DocumentEvents() {
    }

    public record Opened(Document document, long millis) implements Event {
    }

    public record Saved(Document document) implements Event {
    }

    public record Closed(Document document) implements Event {
    }

    public record EncodingChanged(Document document) implements Event {
    }

    public record Reloaded(Document document) implements Event {
    }
}
