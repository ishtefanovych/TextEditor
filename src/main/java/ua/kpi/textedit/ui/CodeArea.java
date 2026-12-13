package ua.kpi.textedit.ui;

import ua.kpi.textedit.highlight.Token;

import javax.swing.JTextArea;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.View;
import java.util.List;
import java.util.function.IntFunction;

public class CodeArea extends JTextArea {

    private IntFunction<List<Token>> tokenSource = line -> List.of();

    public CodeArea(Document document) {
        super(document);
    }

    public void setTokenSource(IntFunction<List<Token>> tokenSource) {
        this.tokenSource = tokenSource;
        repaint();
    }

    public List<Token> tokens(int line) {
        return tokenSource == null ? List.of() : tokenSource.apply(line);
    }

    @Override
    public void updateUI() {
        setUI(new HighlightTextAreaUI());
    }

    private static class HighlightTextAreaUI extends BasicTextAreaUI {

        @Override
        public View create(Element element) {
            if (((JTextArea) getComponent()).getLineWrap()) {
                return super.create(element);
            }
            return new HighlightedView(element);
        }
    }
}
