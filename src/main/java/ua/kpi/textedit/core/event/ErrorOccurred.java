package ua.kpi.textedit.core.event;

public record ErrorOccurred(String message, Throwable cause) implements Event {

    public ErrorOccurred(String message) {
        this(message, null);
    }
}
