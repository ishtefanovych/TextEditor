package ua.kpi.textedit.ui;

import ua.kpi.textedit.bookmark.BookmarkService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class BookmarksDialog extends JDialog {

    private record Item(int line, String text) {
        @Override
        public String toString() {
            return "Рядок " + (line + 1) + ":   " + text;
        }
    }

    private final EditorTab tab;
    private final BookmarkService bookmarks;
    private final DefaultListModel<Item> model = new DefaultListModel<>();
    private final JList<Item> list = new JList<>(model);

    public BookmarksDialog(MainWindow window, EditorTab tab, BookmarkService bookmarks) {
        super(window, "Закладки — " + tab.document().title(), true);
        this.tab = tab;
        this.bookmarks = bookmarks;

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(tab.textArea().getFont());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    goToSelected();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(520, 280));

        JButton go = new JButton("Перейти");
        JButton remove = new JButton("Видалити");
        JButton clear = new JButton("Видалити всі");
        JButton close = new JButton("Закрити");
        go.addActionListener(e -> goToSelected());
        remove.addActionListener(e -> removeSelected());
        clear.addActionListener(e -> {
            bookmarks.clear(tab.document());
            reload();
        });
        close.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(go);
        buttons.add(remove);
        buttons.add(clear);
        buttons.add(close);

        JPanel root = new JPanel(new BorderLayout(0, 6));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(scroll, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(go);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        reload();
        pack();
        setLocationRelativeTo(window);
    }

    private void reload() {
        model.clear();
        Element root = tab.document().content().getDefaultRootElement();
        for (int line : bookmarks.lines(tab.document())) {
            model.addElement(new Item(line, lineText(root.getElement(line))));
        }
        if (!model.isEmpty()) {
            list.setSelectedIndex(0);
        }
    }

    private String lineText(Element line) {
        try {
            int start = line.getStartOffset();
            int length = Math.min(line.getEndOffset() - start - 1, 120);
            return tab.document().content().getText(start, Math.max(0, length)).strip();
        } catch (BadLocationException e) {
            return "";
        }
    }

    private void goToSelected() {
        Item item = list.getSelectedValue();
        if (item != null) {
            dispose();
            tab.goToLine(item.line());
        }
    }

    private void removeSelected() {
        Item item = list.getSelectedValue();
        if (item != null) {
            int index = list.getSelectedIndex();
            bookmarks.remove(tab.document(), item.line());
            reload();
            if (!model.isEmpty()) {
                list.setSelectedIndex(Math.min(index, model.size() - 1));
            }
        }
    }
}
