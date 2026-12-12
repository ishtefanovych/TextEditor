package ua.kpi.textedit.editing;

public class ReplaceTextCommand extends TextCommand {

    private final int length;
    private final String replacement;
    private String replaced = "";

    public ReplaceTextCommand(TextBuffer buffer, int offset, int length, String replacement) {
        super(buffer, offset);
        this.length = length;
        this.replacement = replacement;
    }

    @Override
    public void execute() {
        replaced = buffer.text(offset, length);
        buffer.remove(offset, length);
        buffer.insert(offset, replacement);
    }

    @Override
    public void undo() {
        buffer.remove(offset, replacement.length());
        buffer.insert(offset, replaced);
    }

    @Override
    public String name() {
        return "Заміна тексту";
    }

    @Override
    public int caretAfterExecute() {
        return offset + replacement.length();
    }

    @Override
    public int caretAfterUndo() {
        return offset + replaced.length();
    }
}
