package ua.kpi.textedit.editing;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

class EditFilter extends DocumentFilter {

    private final TextBuffer buffer;
    private final HistoryManager history;

    EditFilter(TextBuffer buffer, HistoryManager history) {
        this.buffer = buffer;
        this.history = history;
    }

    private boolean passThrough() {
        return buffer.isDirect() || buffer.document().isLoading();
    }

    @Override
    public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs) throws BadLocationException {
        if (passThrough()) {
            super.insertString(fb, offset, text, attrs);
        } else if (text != null && !text.isEmpty()) {
            history.execute(new InsertTextCommand(buffer, offset, text));
        }
    }

    @Override
    public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
        if (passThrough()) {
            super.remove(fb, offset, length);
        } else if (length > 0) {
            history.execute(new DeleteTextCommand(buffer, offset, length));
        }
    }

    @Override
    public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
            throws BadLocationException {
        if (passThrough()) {
            super.replace(fb, offset, length, text, attrs);
            return;
        }
        boolean hasText = text != null && !text.isEmpty();
        if (length == 0 && hasText) {
            history.execute(new InsertTextCommand(buffer, offset, text));
        } else if (length > 0 && !hasText) {
            history.execute(new DeleteTextCommand(buffer, offset, length));
        } else if (length > 0) {
            history.execute(new ReplaceTextCommand(buffer, offset, length, text));
        }
    }
}
