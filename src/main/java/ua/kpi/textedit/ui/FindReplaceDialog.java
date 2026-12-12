package ua.kpi.textedit.ui;

import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.editing.SearchOptions;
import ua.kpi.textedit.editing.TextSearch;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Optional;
import java.util.regex.PatternSyntaxException;

public class FindReplaceDialog extends JDialog {

    private final MainWindow window;
    private final EditService edits;
    private final JTextField findField = new JTextField(28);
    private final JTextField replaceField = new JTextField(28);
    private final JLabel replaceLabel = new JLabel("Замінити на:");
    private final JCheckBox matchCase = new JCheckBox("Враховувати регістр");
    private final JCheckBox wholeWord = new JCheckBox("Ціле слово");
    private final JCheckBox regex = new JCheckBox("Регулярний вираз");
    private final JCheckBox wrap = new JCheckBox("Циклічно", true);
    private final JButton replaceButton = new JButton("Замінити");
    private final JButton replaceAllButton = new JButton("Замінити все");
    private final JLabel message = new JLabel(" ");

    public FindReplaceDialog(MainWindow window, EditService edits) {
        super(window, "Пошук", false);
        this.window = window;
        this.edits = edits;

        JPanel fields = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        fields.add(new JLabel("Знайти:"), c);
        c.gridy = 1;
        fields.add(replaceLabel, c);
        c.gridx = 1;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        fields.add(findField, c);
        c.gridy = 1;
        fields.add(replaceField, c);

        JPanel options = new JPanel(new GridLayout(2, 2));
        options.add(matchCase);
        options.add(wholeWord);
        options.add(regex);
        options.add(wrap);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        fields.add(options, c);
        c.gridy = 3;
        fields.add(message, c);

        JButton nextButton = new JButton("Знайти далі");
        JButton previousButton = new JButton("Знайти попереднє");
        JButton closeButton = new JButton("Закрити");
        nextButton.addActionListener(e -> findNext());
        previousButton.addActionListener(e -> findPrevious());
        replaceButton.addActionListener(e -> replace());
        replaceAllButton.addActionListener(e -> replaceAll());
        closeButton.addActionListener(e -> setVisible(false));

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 4));
        buttons.add(nextButton);
        buttons.add(previousButton);
        buttons.add(replaceButton);
        buttons.add(replaceAllButton);
        buttons.add(closeButton);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints r = new GridBagConstraints();
        r.anchor = GridBagConstraints.NORTH;
        r.fill = GridBagConstraints.HORIZONTAL;
        r.weightx = 1;
        root.add(fields, r);
        r.weightx = 0;
        r.insets = new Insets(4, 8, 0, 0);
        root.add(buttons, r);
        setContentPane(root);

        findField.addActionListener(e -> findNext());
        replaceField.addActionListener(e -> replace());
        getRootPane().setDefaultButton(nextButton);
        getRootPane().registerKeyboardAction(e -> setVisible(false),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public void open(boolean replaceMode) {
        setTitle(replaceMode ? "Заміна" : "Пошук");
        replaceLabel.setVisible(replaceMode);
        replaceField.setVisible(replaceMode);
        replaceButton.setVisible(replaceMode);
        replaceAllButton.setVisible(replaceMode);
        EditorTab tab = window.currentTab();
        if (tab != null) {
            String selected = tab.textArea().getSelectedText();
            if (selected != null && !selected.isEmpty() && !selected.contains("\n")) {
                findField.setText(selected);
            }
        }
        message.setText(" ");
        pack();
        if (!isVisible()) {
            setLocationRelativeTo(window);
        }
        setVisible(true);
        findField.requestFocusInWindow();
        findField.selectAll();
    }

    public boolean hasQuery() {
        return !findField.getText().isEmpty();
    }

    private SearchOptions options() {
        return new SearchOptions(matchCase.isSelected(), wholeWord.isSelected(), regex.isSelected(), wrap.isSelected());
    }

    public void findNext() {
        EditorTab tab = window.currentTab();
        if (tab == null || !hasQuery()) {
            return;
        }
        int from = tab.textArea().getSelectionEnd();
        try {
            show(edits.search().findNext(tab.document().text(), findField.getText(), from, options()), tab);
        } catch (PatternSyntaxException e) {
            setMessage("Помилка в регулярному виразі");
        }
    }

    public void findPrevious() {
        EditorTab tab = window.currentTab();
        if (tab == null || !hasQuery()) {
            return;
        }
        int before = tab.textArea().getSelectionStart();
        try {
            show(edits.search().findPrevious(tab.document().text(), findField.getText(), before, options()), tab);
        } catch (PatternSyntaxException e) {
            setMessage("Помилка в регулярному виразі");
        }
    }

    private void replace() {
        EditorTab tab = window.currentTab();
        if (tab == null || !hasQuery()) {
            return;
        }
        int start = tab.textArea().getSelectionStart();
        int end = tab.textArea().getSelectionEnd();
        try {
            List<TextSearch.Match> matches = edits.search().findAll(tab.document().text(), findField.getText(),
                    options(), replaceField.getText());
            for (TextSearch.Match match : matches) {
                if (match.start() == start && match.end() == end) {
                    edits.replace(tab.document(), start, end, match.replacement());
                    tab.textArea().setCaretPosition(start + match.replacement().length());
                    break;
                }
            }
        } catch (PatternSyntaxException e) {
            setMessage("Помилка в регулярному виразі");
            return;
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            setMessage("Неправильний шаблон заміни");
            return;
        }
        findNext();
    }

    private void replaceAll() {
        EditorTab tab = window.currentTab();
        if (tab == null || !hasQuery()) {
            return;
        }
        try {
            int count = edits.replaceAll(tab.document(), findField.getText(), replaceField.getText(), options());
            setMessage(count == 0 ? "Збігів не знайдено" : "Замінено: " + count);
        } catch (PatternSyntaxException e) {
            setMessage("Помилка в регулярному виразі");
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            setMessage("Неправильний шаблон заміни");
        }
    }

    private void show(Optional<TextSearch.Match> result, EditorTab tab) {
        if (result.isEmpty()) {
            setMessage("Не знайдено: " + findField.getText());
            return;
        }
        TextSearch.Match match = result.get();
        tab.selectRange(match.start(), match.end());
        setMessage("Рядок " + tab.lineOfOffset(match.start()));
    }

    private void setMessage(String text) {
        message.setText(text);
        window.statusBar().setMessage(text);
    }
}
