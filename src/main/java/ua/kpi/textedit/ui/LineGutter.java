package ua.kpi.textedit.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

public class LineGutter extends JComponent {

    private static final Color BACKGROUND = new Color(245, 245, 245);
    private static final Color NUMBER = new Color(140, 140, 140);
    private static final Color CURRENT = new Color(40, 40, 40);
    private static final Color BOOKMARK = new Color(40, 110, 220);
    private static final int MARKER_WIDTH = 14;

    private final JTextArea area;
    private final IntPredicate hasBookmark;
    private int digits = 0;
    private int width;

    public LineGutter(JTextArea area, IntPredicate hasBookmark, IntConsumer onClick) {
        this.area = area;
        this.hasBookmark = hasBookmark;
        setFont(area.getFont());
        setBackground(BACKGROUND);
        setOpaque(true);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(220, 220, 220)));
        updateWidth();

        area.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        area.addCaretListener(e -> repaint());
        area.addPropertyChangeListener("font", e -> {
            setFont(area.getFont());
            digits = 0;
            updateWidth();
            revalidate();
            repaint();
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int offset = area.viewToModel2D(new Point(0, e.getY()));
                if (offset >= 0) {
                    onClick.accept(area.getDocument().getDefaultRootElement().getElementIndex(offset));
                }
            }
        });
    }

    private void changed() {
        updateWidth();
        revalidate();
        repaint();
    }

    private boolean updateWidth() {
        int lines = area.getDocument().getDefaultRootElement().getElementCount();
        int newDigits = Math.max(3, String.valueOf(lines).length());
        if (newDigits == digits) {
            return false;
        }
        digits = newDigits;
        FontMetrics fm = getFontMetrics(getFont());
        width = MARKER_WIDTH + fm.charWidth('0') * digits + 10;
        return true;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(width, area.getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Rectangle clip = g.getClipBounds();
        g.setColor(getBackground());
        g.fillRect(clip.x, clip.y, clip.width, clip.height);

        Element root = area.getDocument().getDefaultRootElement();
        FontMetrics fm = g.getFontMetrics(getFont());
        int caretLine = root.getElementIndex(area.getCaretPosition());
        int first = root.getElementIndex(area.viewToModel2D(new Point(0, clip.y)));
        int last = root.getElementIndex(area.viewToModel2D(new Point(0, clip.y + clip.height)));
        int right = getWidth() - 6;
        try {
            for (int line = first; line <= last; line++) {
                Rectangle2D r = area.modelToView2D(root.getElement(line).getStartOffset());
                if (r == null) {
                    continue;
                }
                int y = (int) r.getY();
                int height = (int) r.getHeight();
                if (hasBookmark.test(line)) {
                    g.setColor(BOOKMARK);
                    g.fillRoundRect(3, y + 2, MARKER_WIDTH - 6, height - 4, 4, 4);
                }
                String number = String.valueOf(line + 1);
                g.setColor(line == caretLine ? CURRENT : NUMBER);
                g.drawString(number, right - fm.stringWidth(number), y + fm.getAscent());
            }
        } catch (BadLocationException ignored) {
        }
    }
}
