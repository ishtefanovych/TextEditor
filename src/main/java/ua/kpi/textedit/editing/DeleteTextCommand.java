package ua.kpi.textedit.editing;

public class DeleteTextCommand extends TextCommand {

    private int length;
    private String removed = "";

    public DeleteTextCommand(TextBuffer buffer, int offset, int length) {
        super(buffer, offset);
        this.length = length;
    }

    @Override
    public void execute() {
        removed = buffer.text(offset, length);
        buffer.remove(offset, length);
    }

    @Override
    public void undo() {
        buffer.insert(offset, removed);
    }

    @Override
    public String name() {
        return "Видалення тексту";
    }

    @Override
    public boolean mergeWith(ICommand next) {
        if (!(next instanceof DeleteTextCommand delete) || !isRecent(delete) || delete.length != 1 || length == 0) {
            return false;
        }
        if (delete.offset + 1 == offset) {
            offset = delete.offset;
            removed = delete.removed + removed;
        } else if (delete.offset == offset) {
            removed = removed + delete.removed;
        } else {
            return false;
        }
        length += 1;
        touch(delete);
        return true;
    }

    @Override
    public int caretAfterExecute() {
        return offset;
    }

    @Override
    public int caretAfterUndo() {
        return offset + removed.length();
    }
}
