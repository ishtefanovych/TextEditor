package ua.kpi.textedit.ui;

import ua.kpi.textedit.snippet.Suggestion;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.Popup;
import javax.swing.PopupFactory;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class CompletionPopup {

    private final JList<Suggestion> list = new JList<>();
    private final JScrollPane scroll = new JScrollPane(list);
    private Popup popup;
    private int anchor = -1;

    public CompletionPopup(Runnable onAccept) {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFocusable(false);
        list.setCellRenderer(new Renderer());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onAccept.run();
                }
            }
        });
        scroll.setFocusable(false);
        scroll.setBorder(BorderFactory.createLineBorder(java.awt.Color.GRAY));
    }

    public void show(JTextArea area, List<Suggestion> suggestions, int anchor) {
        hide();
        this.anchor = anchor;
        list.setListData(suggestions.toArray(new Suggestion[0]));
        list.setSelectedIndex(0);
        list.setVisibleRowCount(Math.min(8, suggestions.size()));
        scroll.setPreferredSize(null);
        Dimension size = scroll.getPreferredSize();
        scroll.setPreferredSize(new Dimension(Math.max(320, size.width + 20), size.height));
        try {
            Rectangle at = area.modelToView2D(anchor).getBounds();
            Point point = new Point(at.x, at.y + at.height);
            SwingUtilities.convertPointToScreen(point, area);
            popup = PopupFactory.getSharedInstance().getPopup(area, scroll, point.x, point.y);
            popup.show();
        } catch (BadLocationException e) {
            hide();
        }
    }

    public void hide() {
        if (popup != null) {
            popup.hide();
            popup = null;
        }
        anchor = -1;
    }

    public boolean isVisible() {
        return popup != null;
    }

    public int anchor() {
        return anchor;
    }

    public Suggestion selected() {
        return list.getSelectedValue();
    }

    public void move(int delta) {
        int size = list.getModel().getSize();
        if (size == 0) {
            return;
        }
        int index = Math.max(0, Math.min(size - 1, list.getSelectedIndex() + delta));
        list.setSelectedIndex(index);
        list.ensureIndexIsVisible(index);
    }

    private static class Renderer extends DefaultListCellRenderer {

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focused) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
            Suggestion s = (Suggestion) value;
            String detail = s.detail() == null || s.detail().isEmpty() ? s.kind().title() : s.detail();
            String color = selected && isDark(list.getSelectionBackground()) ? "#dddddd" : "#707070";
            label.setText("<html><b>" + escape(s.label()) + "</b>&nbsp;&nbsp;<font color='" + color + "'>"
                    + escape(detail) + "</font></html>");
            return label;
        }

        private static boolean isDark(java.awt.Color c) {
            return (c.getRed() * 299 + c.getGreen() * 587 + c.getBlue() * 114) / 1000 < 128;
        }

        private static String escape(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
