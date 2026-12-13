package ua.kpi.textedit.highlight;

import ua.kpi.textedit.core.event.Event;
import ua.kpi.textedit.document.Document;

public final class HighlightEvents {

    private HighlightEvents() {
    }

    public record Changed(Document document) implements Event {
    }
}
