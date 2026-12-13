package ua.kpi.textedit.ui;

import ua.kpi.textedit.bookmark.NavigationService;
import ua.kpi.textedit.document.Document;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;

public class GoToDialog extends JDialog {

    private final NavigationService navigation;
    private final EditorTab tab;
    private final JRadioButton byLine = new JRadioButton("Рядок", true);
    private final JRadioButton byPage = new JRadioButton("Сторінка");
    private final JTextField number = new JTextField(10);
    private final JLabel hint = new JLabel();
    private final JLabel error = new JLabel(" ");

    public GoToDialog(MainWindow window, EditorTab tab, NavigationService navigation) {
        super(window, "Перейти", true);
        this.navigation = navigation;
        this.tab = tab;

        ButtonGroup group = new ButtonGroup();
        group.add(byLine);
        group.add(byPage);
        byLine.addActionListener(e -> updateHint());
        byPage.addActionListener(e -> updateHint());
        error.setForeground(new Color(190, 0, 0));

        JPanel kind = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        kind.add(byLine);
        kind.add(byPage);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(kind);
        fields.add(number);
        fields.add(hint);
        fields.add(error);

        JButton ok = new JButton("Перейти");
        JButton cancel = new JButton("Скасувати");
        ok.addActionListener(e -> go());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);

        JPanel root = new JPanel(new BorderLayout(0, 6));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 8, 12));
        root.add(fields, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        number.setText(String.valueOf(tab.caretLine()));
        number.selectAll();
        updateHint();
        pack();
        setResizable(false);
        setLocationRelativeTo(window);
    }

    private void updateHint() {
        Document document = tab.document();
        if (byLine.isSelected()) {
            hint.setText("Від 1 до " + navigation.lineCount(document));
        } else {
            hint.setText("Від 1 до " + navigation.pageCount(document)
                    + " (сторінка = " + navigation.linesPerPage() + " рядків)");
        }
        error.setText(" ");
    }

    private void go() {
        int value;
        try {
            value = Integer.parseInt(number.getText().trim());
        } catch (NumberFormatException e) {
            error.setText("Введіть ціле число");
            return;
        }
        try {
            int offset = byLine.isSelected()
                    ? navigation.offsetOfLine(tab.document(), value)
                    : navigation.offsetOfPage(tab.document(), value);
            dispose();
            tab.goToOffset(offset);
        } catch (IllegalArgumentException e) {
            error.setText(e.getMessage());
        }
    }
}
