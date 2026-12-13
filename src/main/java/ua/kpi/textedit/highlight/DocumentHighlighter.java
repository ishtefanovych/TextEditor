package ua.kpi.textedit.highlight;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.PlainDocument;
import javax.swing.text.Segment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DocumentHighlighter implements DocumentListener {

    private final PlainDocument content;
    private final Segment segment = new Segment();
    private HighlightStrategy strategy;
    private int[] startStates = new int[16];
    private int validLines = 1;

    public DocumentHighlighter(PlainDocument content, HighlightStrategy strategy) {
        this.content = content;
        this.strategy = strategy;
    }

    public HighlightStrategy strategy() {
        return strategy;
    }

    public void setStrategy(HighlightStrategy strategy) {
        this.strategy = strategy;
        validLines = 1;
    }

    public List<Token> tokens(int line) {
        List<Token> tokens = new ArrayList<>();
        Element root = content.getDefaultRootElement();
        if (line < 0 || line >= root.getElementCount()) {
            return tokens;
        }
        ensureStates(line);
        strategy.tokenize(lineText(root, line), startStates[line], tokens);
        return tokens;
    }

    public int validLines() {
        return validLines;
    }

    private void ensureStates(int line) {
        if (startStates.length <= line + 1) {
            int size = Math.max(line + 2, startStates.length * 2);
            startStates = Arrays.copyOf(startStates, size);
        }
        startStates[0] = HighlightStrategy.INITIAL_STATE;
        Element root = content.getDefaultRootElement();
        List<Token> ignored = new ArrayList<>();
        while (validLines <= line) {
            int previous = validLines - 1;
            ignored.clear();
            startStates[validLines] = strategy.tokenize(lineText(root, previous), startStates[previous], ignored);
            validLines++;
        }
    }

    private Segment lineText(Element root, int line) {
        Element element = root.getElement(line);
        int start = element.getStartOffset();
        int end = Math.min(element.getEndOffset(), content.getLength() + 1) - 1;
        try {
            content.getText(start, Math.max(0, end - start), segment);
        } catch (BadLocationException e) {
            segment.count = 0;
        }
        return segment;
    }

    private void invalidateFrom(int offset) {
        int line = content.getDefaultRootElement().getElementIndex(offset);
        validLines = Math.min(validLines, line + 1);
    }

    @Override
    public void insertUpdate(DocumentEvent e) {
        invalidateFrom(e.getOffset());
    }

    @Override
    public void removeUpdate(DocumentEvent e) {
        invalidateFrom(e.getOffset());
    }

    @Override
    public void changedUpdate(DocumentEvent e) {
    }
}
