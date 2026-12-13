package ua.kpi.textedit.ui;

import ua.kpi.textedit.snippet.Snippet;
import ua.kpi.textedit.snippet.SnippetService;
import ua.kpi.textedit.storage.StorageException;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;

public class SnippetManagerDialog extends JDialog {

    private final SnippetService snippets;
    private final DefaultListModel<Snippet> model = new DefaultListModel<>();
    private final JList<Snippet> list = new JList<>(model);
    private final JTextField abbreviation = new JTextField(20);
    private final JTextField description = new JTextField(20);
    private final JTextArea template = new JTextArea(8, 32);
    private final JButton deleteButton = new JButton("Видалити");
    private Snippet current;

    public SnippetManagerDialog(MainWindow window, SnippetService snippets) {
        super(window, "Керування сніпетами", true);
        this.snippets = snippets;

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index,
                                                          boolean selected, boolean focused) {
                Snippet s = (Snippet) value;
                return super.getListCellRendererComponent(l, s.abbreviation() + " — " + s.description(),
                        index, selected, focused);
            }
        });
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSnippet(list.getSelectedValue());
            }
        });
        template.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        template.setTabSize(4);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Скорочення:"), c);
        c.gridy = 1;
        form.add(new JLabel("Опис:"), c);
        c.gridy = 2;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Шаблон:"), c);
        c.gridx = 1;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(abbreviation, c);
        c.gridy = 1;
        form.add(description, c);
        c.gridy = 2;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        form.add(new JScrollPane(template), c);
        c.gridy = 3;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(new JLabel("<html>$0 — позиція курсора після вставки<br>"
                + "${1:текст} — поле для заповнення, Tab — наступне поле<br>"
                + "${DATE}, ${TIME} — дата і час, ${FILE} — назва файлу<br>"
                + "$$ — знак $</html>"), c);

        JScrollPane listScroll = new JScrollPane(list);
        listScroll.setPreferredSize(new Dimension(270, 300));

        JButton newButton = new JButton("Новий");
        JButton saveButton = new JButton("Зберегти");
        JButton closeButton = new JButton("Закрити");
        newButton.addActionListener(e -> {
            list.clearSelection();
            showSnippet(null);
            abbreviation.requestFocusInWindow();
        });
        saveButton.addActionListener(e -> save());
        deleteButton.addActionListener(e -> delete());
        closeButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(newButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);
        buttons.add(closeButton);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(listScroll, BorderLayout.WEST);
        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        reload(null);
        pack();
        setLocationRelativeTo(window);
    }

    private void reload(String select) {
        model.clear();
        for (Snippet snippet : snippets.list()) {
            model.addElement(snippet);
        }
        for (int i = 0; i < model.size(); i++) {
            if (model.get(i).abbreviation().equals(select)) {
                list.setSelectedIndex(i);
                return;
            }
        }
        if (!model.isEmpty()) {
            list.setSelectedIndex(0);
        } else {
            showSnippet(null);
        }
    }

    private void showSnippet(Snippet snippet) {
        current = snippet;
        abbreviation.setText(snippet == null ? "" : snippet.abbreviation());
        description.setText(snippet == null ? "" : snippet.description());
        template.setText(snippet == null ? "" : snippet.template());
        template.setCaretPosition(0);
        deleteButton.setEnabled(snippet != null);
    }

    private void save() {
        Snippet edited = new Snippet(current == null ? 0 : current.id(), abbreviation.getText(),
                template.getText(), description.getText(), "java");
        try {
            Snippet saved = snippets.save(edited);
            reload(saved.abbreviation());
        } catch (IllegalArgumentException | StorageException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Сніпети", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void delete() {
        if (current == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Видалити сніпет «" + current.abbreviation() + "»?",
                "Видалення", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            snippets.delete(current);
            reload(null);
        } catch (StorageException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Помилка", JOptionPane.ERROR_MESSAGE);
        }
    }
}
