package ua.kpi.textedit.ui;

import ua.kpi.textedit.document.Document;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.text.BadLocationException;
import java.awt.BorderLayout;
import java.awt.Font;

public class EditorTab extends JPanel {

    private final Document document;
    private final JTextArea textArea;

    public EditorTab(Document document) {
        super(new BorderLayout());
        this.document = document;
        textArea = new JTextArea(document.content());
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        textArea.setTabSize(4);
        add(new JScrollPane(textArea), BorderLayout.CENTER);
    }

    public Document document() {
        return document;
    }

    public JTextArea textArea() {
        return textArea;
    }

    public String title() {
        return (document.isModified() ? "*" : "") + document.title();
    }

    public int lineOfOffset(int offset) {
        try {
            return textArea.getLineOfOffset(offset) + 1;
        } catch (BadLocationException e) {
            return 1;
        }
    }

    public int caretLine() {
        return lineOfOffset(textArea.getCaretPosition());
    }

    public int caretColumn() {
        try {
            int caret = textArea.getCaretPosition();
            int line = textArea.getLineOfOffset(caret);
            return caret - textArea.getLineStartOffset(line) + 1;
        } catch (BadLocationException e) {
            return 1;
        }
    }
}
