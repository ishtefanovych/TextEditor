package ua.kpi.textedit.editing;

public class InsertTextCommand extends TextCommand {

    private String text;

    public InsertTextCommand(TextBuffer buffer, int offset, String text) {
        super(buffer, offset);
        this.text = text;
    }

    @Override
    public void execute() {
        buffer.insert(offset, text);
    }

    @Override
    public void undo() {
        buffer.remove(offset, text.length());
    }

    @Override
    public String name() {
        return "Введення тексту";
    }

    @Override
    public boolean mergeWith(ICommand next) {
        if (!(next instanceof InsertTextCommand insert) || !isRecent(insert)) {
            return false;
        }
        boolean adjacent = insert.offset == offset + text.length();
        boolean typing = insert.text.length() == 1;
        if (!adjacent || !typing || endsWithWhitespace()) {
            return false;
        }
        text += insert.text;
        touch(insert);
        return true;
    }

    private boolean endsWithWhitespace() {
        return !text.isEmpty() && Character.isWhitespace(text.charAt(text.length() - 1));
    }

    @Override
    public int caretAfterExecute() {
        return offset + text.length();
    }

    @Override
    public int caretAfterUndo() {
        return offset;
    }

    public String text() {
        return text;
    }
}
