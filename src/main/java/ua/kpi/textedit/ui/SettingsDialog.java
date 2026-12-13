package ua.kpi.textedit.ui;

import ua.kpi.textedit.settings.SettingsService;
import ua.kpi.textedit.storage.StorageException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

public class SettingsDialog extends JDialog {

    private final SettingsService settings;
    private final JComboBox<String> fontFamily;
    private final JSpinner fontSize;
    private final JSpinner tabSize;
    private final JSpinner pageLines;
    private final JCheckBox highlight = new JCheckBox("Підсвічування синтаксису");
    private final JCheckBox autoCompletion = new JCheckBox("Показувати підказки під час введення");
    private final JCheckBox restoreSession = new JCheckBox("Відкривати файли попереднього сеансу");

    public SettingsDialog(MainWindow window, SettingsService settings) {
        super(window, "Параметри", true);
        this.settings = settings;

        fontFamily = new JComboBox<>(monospacedFonts().toArray(new String[0]));
        fontFamily.setSelectedItem(settings.fontFamily());
        fontSize = new JSpinner(new SpinnerNumberModel(settings.fontSize(), 8, 40, 1));
        tabSize = new JSpinner(new SpinnerNumberModel(settings.tabSize(), 1, 16, 1));
        pageLines = new JSpinner(new SpinnerNumberModel(settings.pageLines(), 10, 1000, 10));
        highlight.setSelected(settings.highlight());
        autoCompletion.setSelected(settings.autoCompletion());
        restoreSession.setSelected(settings.restoreSession());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        addRow(form, c, 0, "Шрифт:", fontFamily);
        addRow(form, c, 1, "Розмір шрифту:", fontSize);
        addRow(form, c, 2, "Ширина табуляції:", tabSize);
        addRow(form, c, 3, "Рядків на сторінці:", pageLines);
        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = 4;
        form.add(highlight, c);
        c.gridy = 5;
        form.add(autoCompletion, c);
        c.gridy = 6;
        form.add(restoreSession, c);

        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Скасувати");
        ok.addActionListener(e -> save());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setResizable(false);
        setLocationRelativeTo(window);
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridy = row;
        c.gridx = 0;
        c.fill = GridBagConstraints.NONE;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    private void save() {
        try {
            settings.set(SettingsService.FONT_FAMILY, fontFamily.getSelectedItem());
            settings.set(SettingsService.FONT_SIZE, fontSize.getValue());
            settings.set(SettingsService.TAB_SIZE, tabSize.getValue());
            settings.set(SettingsService.PAGE_LINES, pageLines.getValue());
            settings.set(SettingsService.HIGHLIGHT, highlight.isSelected());
            settings.set(SettingsService.AUTO_COMPLETION, autoCompletion.isSelected());
            settings.set(SettingsService.RESTORE_SESSION, restoreSession.isSelected());
            settings.applied();
            dispose();
        } catch (StorageException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Помилка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private List<String> monospacedFonts() {
        List<String> fonts = new ArrayList<>();
        fonts.add("Monospaced");
        for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            FontMetrics fm = getFontMetrics(new Font(name, Font.PLAIN, 14));
            if (fm.charWidth('i') == fm.charWidth('W') && fm.charWidth('i') == fm.charWidth('Ж')
                    && new Font(name, Font.PLAIN, 14).canDisplay('Ж')) {
                fonts.add(name);
            }
        }
        if (!fonts.contains(settings.fontFamily())) {
            fonts.add(settings.fontFamily());
        }
        return fonts;
    }
}
