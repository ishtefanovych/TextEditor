package ua.kpi.textedit.editing;

import ua.kpi.textedit.core.event.Event;
import ua.kpi.textedit.document.Document;

public final class EditEvents {

    private EditEvents() {
    }

    public record HistoryChanged(Document document) implements Event {
    }
}
