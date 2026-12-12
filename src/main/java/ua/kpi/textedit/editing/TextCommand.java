package ua.kpi.textedit.editing;

public abstract class TextCommand implements ICommand {

    private static final long MERGE_TIMEOUT_MS = 1000;

    protected final TextBuffer buffer;
    protected int offset;
    private long lastChange = System.currentTimeMillis();

    protected TextCommand(TextBuffer buffer, int offset) {
        this.buffer = buffer;
        this.offset = offset;
    }

    public abstract int caretAfterExecute();

    public abstract int caretAfterUndo();

    protected boolean isRecent(TextCommand next) {
        return next.lastChange - lastChange <= MERGE_TIMEOUT_MS;
    }

    protected void touch(TextCommand next) {
        lastChange = next.lastChange;
    }
}
