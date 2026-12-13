package ua.kpi.textedit.ui;

import ua.kpi.textedit.highlight.StyleFactory;
import ua.kpi.textedit.highlight.Token;
import ua.kpi.textedit.highlight.TokenStyle;

import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.PlainView;
import javax.swing.text.Segment;
import javax.swing.text.Utilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.List;

public class HighlightedView extends PlainView {

    private Font baseFont;
    private Font boldFont;
    private Font italicFont;

    public HighlightedView(Element element) {
        super(element);
    }

    @Override
    protected float drawUnselectedText(Graphics2D g, float x, float y, int p0, int p1) throws BadLocationException {
        CodeArea area = (CodeArea) getContainer();
        Element root = getDocument().getDefaultRootElement();
        int line = root.getElementIndex(p0);
        List<Token> tokens = area.tokens(line);
        if (tokens.isEmpty()) {
            return super.drawUnselectedText(g, x, y, p0, p1);
        }
        prepareFonts(g, area.getFont());
        Color plain = area.isEnabled() ? area.getForeground() : area.getDisabledTextColor();
        int lineStart = root.getElement(line).getStartOffset();
        int position = p0;
        for (Token token : tokens) {
            int start = lineStart + token.start();
            int end = lineStart + token.end();
            if (end <= position) {
                continue;
            }
            if (start >= p1) {
                break;
            }
            if (start > position) {
                x = drawRun(g, x, y, position, start, plain, baseFont);
                position = start;
            }
            int runEnd = Math.min(end, p1);
            TokenStyle style = StyleFactory.forType(token.type());
            x = drawRun(g, x, y, position, runEnd, style.color(), fontFor(style));
            position = runEnd;
        }
        if (position < p1) {
            x = drawRun(g, x, y, position, p1, plain, baseFont);
        }
        g.setFont(baseFont);
        return x;
    }

    private float drawRun(Graphics2D g, float x, float y, int p0, int p1, Color color, Font font)
            throws BadLocationException {
        Segment segment = getLineBuffer();
        getDocument().getText(p0, p1 - p0, segment);
        g.setColor(color);
        g.setFont(font);
        return Utilities.drawTabbedText(segment, x, y, g, this, p0);
    }

    private Font fontFor(TokenStyle style) {
        if (style.bold()) {
            return boldFont;
        }
        return style.italic() ? italicFont : baseFont;
    }

    private void prepareFonts(Graphics2D g, Font font) {
        if (font.equals(baseFont)) {
            return;
        }
        baseFont = font;
        boldFont = sameWidth(g, font, font.deriveFont(Font.BOLD)) ? font.deriveFont(Font.BOLD) : font;
        italicFont = sameWidth(g, font, font.deriveFont(Font.ITALIC)) ? font.deriveFont(Font.ITALIC) : font;
    }

    private static boolean sameWidth(Graphics2D g, Font a, Font b) {
        FontMetrics fa = g.getFontMetrics(a);
        FontMetrics fb = g.getFontMetrics(b);
        return fa.charWidth('W') == fb.charWidth('W') && fa.charWidth('i') == fb.charWidth('i')
                && fa.charWidth('Ж') == fb.charWidth('Ж');
    }
}
