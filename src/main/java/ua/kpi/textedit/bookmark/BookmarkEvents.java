package ua.kpi.textedit.bookmark;

import ua.kpi.textedit.core.event.Event;
import ua.kpi.textedit.document.Document;

public final class BookmarkEvents {

    private BookmarkEvents() {
    }

    public record Changed(Document document) implements Event {
    }
}
