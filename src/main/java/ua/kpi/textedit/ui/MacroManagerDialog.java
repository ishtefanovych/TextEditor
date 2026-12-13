package ua.kpi.textedit.ui;

import ua.kpi.textedit.macro.Macro;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.macro.MacroStep;
import ua.kpi.textedit.storage.StorageException;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class MacroManagerDialog extends JDialog {

    private final MacroActions actions;
    private final MacroService macros;
    private final DefaultListModel<Macro> model = new DefaultListModel<>();
    private final JList<Macro> list = new JList<>(model);
    private final JTextArea preview = new JTextArea();
    private final JSpinner times = new JSpinner(new SpinnerNumberModel(1, 1, MacroService.MAX_TIMES, 1));
    private final JButton playButton = new JButton("Відтворити");
    private final JButton deleteButton = new JButton("Видалити");

    public MacroManagerDialog(MainWindow window, MacroActions actions, MacroService macros) {
        super(window, "Керування макросами", true);
        this.actions = actions;
        this.macros = macros;

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> showSelected());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    playSelected();
                }
            }
        });
        preview.setEditable(false);
        preview.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));

        JScrollPane listScroll = new JScrollPane(list);
        listScroll.setPreferredSize(new Dimension(220, 260));
        JScrollPane previewScroll = new JScrollPane(preview);
        previewScroll.setPreferredSize(new Dimension(320, 260));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listScroll, previewScroll);

        JButton saveLastButton = new JButton("Зберегти останній запис...");
        JButton closeButton = new JButton("Закрити");
        playButton.addActionListener(e -> playSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        saveLastButton.addActionListener(e -> saveLast());
        closeButton.addActionListener(e -> dispose());
        saveLastButton.setEnabled(macros.last() != null && !macros.last().isSaved());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(new JLabel("Повторів:"));
        buttons.add(times);
        buttons.add(playButton);
        buttons.add(deleteButton);
        buttons.add(saveLastButton);
        buttons.add(closeButton);

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(split, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        reload();
        pack();
        setLocationRelativeTo(window);
    }

    private void reload() {
        model.clear();
        for (Macro macro : macros.list()) {
            model.addElement(macro);
        }
        if (!model.isEmpty()) {
            list.setSelectedIndex(0);
        }
        showSelected();
    }

    private void showSelected() {
        Macro macro = list.getSelectedValue();
        playButton.setEnabled(macro != null);
        deleteButton.setEnabled(macro != null);
        if (macro == null) {
            preview.setText(model.isEmpty() ? "Збережених макросів немає" : "");
            return;
        }
        StringBuilder text = new StringBuilder();
        int number = 1;
        for (MacroStep step : macro.steps()) {
            text.append(number++).append(". ").append(step.describe()).append('\n');
        }
        preview.setText(text.toString());
        preview.setCaretPosition(0);
    }

    private void playSelected() {
        Macro macro = list.getSelectedValue();
        if (macro != null) {
            dispose();
            actions.play(macro, (Integer) times.getValue());
        }
    }

    private void deleteSelected() {
        Macro macro = list.getSelectedValue();
        if (macro == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Видалити макрос «" + macro.name() + "»?",
                "Видалення", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            macros.delete(macro);
            reload();
        } catch (StorageException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Помилка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveLast() {
        Macro last = macros.last();
        if (last != null) {
            actions.askSave(last.steps());
            reload();
        }
    }
}
