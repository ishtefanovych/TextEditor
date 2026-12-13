package ua.kpi.textedit.ui;

import ua.kpi.textedit.macro.Macro;
import ua.kpi.textedit.macro.MacroCommand;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.macro.MacroStep;
import ua.kpi.textedit.storage.StorageException;

import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.util.List;

public class MacroActions {

    private final MainWindow window;
    private final MacroService macros;

    public MacroActions(MainWindow window, MacroService macros) {
        this.window = window;
        this.macros = macros;
    }

    public void toggleRecording() {
        if (!macros.isRecording()) {
            macros.startRecording();
            window.statusBar().setMessage("Запис макросу... Ctrl+Shift+R — зупинити");
            return;
        }
        Macro recorded = macros.stopRecording();
        if (recorded == null) {
            window.statusBar().setMessage("Макрос порожній, нічого не записано");
            return;
        }
        askSave(recorded.steps());
        focusEditor();
    }

    private void focusEditor() {
        EditorTab tab = window.currentTab();
        if (tab != null) {
            tab.textArea().requestFocusInWindow();
        }
    }

    public void askSave(List<MacroStep> steps) {
        String name = JOptionPane.showInputDialog(window,
                "Назва макросу (залиште порожньою, щоб не зберігати):",
                "Збереження макросу", JOptionPane.QUESTION_MESSAGE);
        if (name == null || name.isBlank()) {
            window.statusBar().setMessage("Макрос записано, але не збережено. Ctrl+Shift+P — відтворити");
            return;
        }
        try {
            if (macros.exists(name)) {
                int answer = JOptionPane.showConfirmDialog(window,
                        "Макрос «" + name.trim() + "» вже існує. Замінити його?",
                        "Збереження макросу", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            macros.save(name, steps);
            window.statusBar().setMessage("Макрос «" + name.trim() + "» збережено");
        } catch (StorageException e) {
            window.showError(e.getMessage(), e.getCause());
        }
    }

    public void playLast() {
        Macro last = lastOrWarn();
        if (last != null) {
            play(last, 1);
        }
    }

    public void playLastTimes() {
        Macro last = lastOrWarn();
        if (last == null) {
            return;
        }
        Integer times = askTimes();
        if (times != null) {
            play(last, times);
        }
    }

    public Integer askTimes() {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(2, 1, MacroService.MAX_TIMES, 1));
        int answer = JOptionPane.showConfirmDialog(window, new Object[]{"Скільки разів відтворити?", spinner},
                "Відтворення макросу", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        return answer == JOptionPane.OK_OPTION ? (Integer) spinner.getValue() : null;
    }

    public void play(Macro macro, int times) {
        EditorTab tab = window.currentTab();
        if (tab == null) {
            return;
        }
        if (macros.isRecording()) {
            window.statusBar().setMessage("Не можна відтворювати макрос під час запису");
            return;
        }
        macros.setLast(macro);
        MacroCommand command = macros.play(tab.document(), tab.textArea().getCaretPosition(), macro, times);
        tab.moveCaret(command.caretAfterExecute());
        tab.textArea().requestFocusInWindow();
        window.statusBar().setMessage("Відтворено: " + command.name());
    }

    public void manage() {
        try {
            new MacroManagerDialog(window, this, macros).setVisible(true);
        } catch (StorageException e) {
            window.showError(e.getMessage(), e.getCause());
        }
    }

    private Macro lastOrWarn() {
        Macro last = macros.last();
        if (last == null) {
            JOptionPane.showMessageDialog(window,
                    "Ще немає записаного макросу.\nЗапишіть його (Ctrl+Shift+R) або виберіть у «Керування макросами».",
                    "Макроси", JOptionPane.INFORMATION_MESSAGE);
        }
        return last;
    }
}
