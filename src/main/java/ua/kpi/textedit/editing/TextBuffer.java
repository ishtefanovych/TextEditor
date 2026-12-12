package ua.kpi.textedit.editing;

import ua.kpi.textedit.document.Document;

import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;

public class TextBuffer {

    private final Document document;
    private boolean direct;

    public TextBuffer(Document document) {
        this.document = document;
    }

    public void insert(int offset, String text) {
        run(() -> content().insertString(offset, text, null));
    }

    public void remove(int offset, int length) {
        run(() -> content().remove(offset, length));
    }

    public String text(int offset, int length) {
        try {
            return content().getText(offset, length);
        } catch (BadLocationException e) {
            throw new IllegalArgumentException("Неправильна позиція в тексті: " + offset, e);
        }
    }

    public String text() {
        return document.text();
    }

    public int length() {
        return content().getLength();
    }

    public Document document() {
        return document;
    }

    boolean isDirect() {
        return direct;
    }

    private PlainDocument content() {
        return document.content();
    }

    private void run(Edit edit) {
        direct = true;
        try {
            edit.apply();
        } catch (BadLocationException e) {
            throw new IllegalArgumentException("Неправильна позиція в тексті", e);
        } finally {
            direct = false;
        }
    }

    private interface Edit {
        void apply() throws BadLocationException;
    }
}
