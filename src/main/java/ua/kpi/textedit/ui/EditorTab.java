package ua.kpi.textedit.ui;

import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.editing.Indentation;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.DefaultEditorKit;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;

public class EditorTab extends JPanel {

    private final Document document;
    private final CodeArea textArea;
    private final JScrollPane scrollPane;
    private SnippetSupport snippetSupport;

    public EditorTab(Document document) {
        super(new BorderLayout());
        this.document = document;
        textArea = new CodeArea(document.content());
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        textArea.setTabSize(4);
        textArea.setCaret(new KeepSelectionCaret());
        textArea.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_H, InputEvent.CTRL_DOWN_MASK), "none");
        textArea.getActionMap().put(DefaultEditorKit.insertBreakAction, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (textArea.isEditable()) {
                    textArea.replaceSelection(Indentation.newLine(lineBeforeCaret()));
                }
            }
        });
        document.content().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                textArea.repaint();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                textArea.repaint();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        scrollPane = new JScrollPane(textArea);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void selectRange(int start, int end) {
        textArea.select(start, end);
        try {
            Rectangle2D view = textArea.modelToView2D(start);
            if (view != null) {
                textArea.scrollRectToVisible(view.getBounds());
            }
        } catch (BadLocationException ignored) {
        }
    }

    public void applySettings(Font font, int tabSize) {
        textArea.setFont(font);
        textArea.setTabSize(tabSize);
    }

    public void setGutter(JComponent gutter) {
        scrollPane.setRowHeaderView(gutter);
    }

    public void repaintGutter() {
        if (scrollPane.getRowHeader() != null && scrollPane.getRowHeader().getView() != null) {
            scrollPane.getRowHeader().getView().repaint();
        }
    }

    public void goToLine(int line) {
        goToOffset(document.content().getDefaultRootElement().getElement(line).getStartOffset());
    }

    public void goToOffset(int offset) {
        moveCaret(offset);
        try {
            Rectangle2D at = textArea.modelToView2D(textArea.getCaretPosition());
            if (at != null) {
                int visible = scrollPane.getViewport().getExtentSize().height;
                Rectangle target = at.getBounds();
                target.y = Math.max(0, target.y - visible / 2);
                target.height = visible;
                textArea.scrollRectToVisible(target);
            }
        } catch (BadLocationException ignored) {
        }
        textArea.requestFocusInWindow();
    }

    public void moveCaret(int offset) {
        int bounded = Math.max(0, Math.min(offset, document.content().getLength()));
        textArea.setCaretPosition(bounded);
    }

    private static class KeepSelectionCaret extends DefaultCaret {

        KeepSelectionCaret() {
            setBlinkRate(UIManager.getInt("TextArea.caretBlinkRate"));
        }

        @Override
        public void setSelectionVisible(boolean visible) {
            super.setSelectionVisible(true);
        }
    }

    public SnippetSupport snippetSupport() {
        return snippetSupport;
    }

    public void setSnippetSupport(SnippetSupport snippetSupport) {
        this.snippetSupport = snippetSupport;
    }

    public Document document() {
        return document;
    }

    public CodeArea textArea() {
        return textArea;
    }

    public String title() {
        return (document.isModified() ? "*" : "") + document.title();
    }

    public String lineBeforeCaret() {
        try {
            int caret = textArea.getSelectionStart();
            int start = textArea.getLineStartOffset(textArea.getLineOfOffset(caret));
            return textArea.getText(start, caret - start);
        } catch (BadLocationException e) {
            return "";
        }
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
