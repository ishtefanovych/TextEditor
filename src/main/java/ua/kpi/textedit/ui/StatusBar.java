package ua.kpi.textedit.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;

public class StatusBar extends JPanel {

    private final JLabel message = new JLabel(" ");
    private final JLabel position = new JLabel();
    private final JLabel encoding = new JLabel();
    private final JLabel lineEnding = new JLabel();
    private final JLabel language = new JLabel();
    private final JLabel recording = new JLabel("● Запис макросу");

    public StatusBar() {
        super(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        recording.setForeground(new Color(200, 0, 0));
        recording.setVisible(false);
        right.add(recording);
        right.add(position);
        right.add(separator());
        right.add(encoding);
        right.add(separator());
        right.add(lineEnding);
        right.add(separator());
        right.add(language);

        add(message, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);

        setPosition(1, 1, 1);
        setEncoding("UTF-8");
        setLineEnding("CRLF");
    }

    private JSeparator separator() {
        JSeparator separator = new JSeparator(SwingConstants.VERTICAL);
        separator.setPreferredSize(new Dimension(1, 14));
        return separator;
    }

    public void setMessage(String text) {
        message.setText(text == null || text.isEmpty() ? " " : text);
    }

    public void setPosition(int line, int column, int page) {
        position.setText("Рядок " + line + ", стовпець " + column + ", стор. " + page);
    }

    public void setEncoding(String name) {
        encoding.setText(name);
    }

    public void setLineEnding(String name) {
        lineEnding.setText(name);
    }

    public void setRecording(boolean recording) {
        this.recording.setVisible(recording);
    }

    public void setLanguage(String name) {
        language.setText(name);
    }

    public void clearDocumentInfo() {
        language.setText(" ");
        position.setText(" ");
        encoding.setText(" ");
        lineEnding.setText(" ");
    }
}
