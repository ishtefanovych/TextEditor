package ua.kpi.textedit.macro;

import ua.kpi.textedit.core.event.Event;

public final class MacroEvents {

    private MacroEvents() {
    }

    public record RecordingChanged(boolean recording) implements Event {
    }

    public record MacrosChanged() implements Event {
    }
}
