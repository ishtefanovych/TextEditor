package ua.kpi.textedit.ui;

import ua.kpi.textedit.macro.MacroAction;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.macro.MacroStep;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JTextArea;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.JTextComponent;
import javax.swing.text.Keymap;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.ActionEvent;
import java.util.Map;
import java.util.function.Consumer;

public final class MacroRecorder {

    private static final Map<String, MacroAction> ACTIONS = Map.ofEntries(
            Map.entry(DefaultEditorKit.backwardAction, MacroAction.MOVE_LEFT),
            Map.entry(DefaultEditorKit.forwardAction, MacroAction.MOVE_RIGHT),
            Map.entry(DefaultEditorKit.upAction, MacroAction.MOVE_UP),
            Map.entry(DefaultEditorKit.downAction, MacroAction.MOVE_DOWN),
            Map.entry(DefaultEditorKit.beginLineAction, MacroAction.LINE_START),
            Map.entry(DefaultEditorKit.endLineAction, MacroAction.LINE_END),
            Map.entry(DefaultEditorKit.previousWordAction, MacroAction.WORD_LEFT),
            Map.entry(DefaultEditorKit.nextWordAction, MacroAction.WORD_RIGHT),
            Map.entry(DefaultEditorKit.beginAction, MacroAction.DOC_START),
            Map.entry(DefaultEditorKit.endAction, MacroAction.DOC_END),
            Map.entry(DefaultEditorKit.deletePrevCharAction, MacroAction.DELETE_BACKWARD),
            Map.entry(DefaultEditorKit.deleteNextCharAction, MacroAction.DELETE_FORWARD),
            Map.entry(DefaultEditorKit.insertBreakAction, MacroAction.NEW_LINE));

    private MacroRecorder() {
    }

    public static void install(JTextArea area, MacroService macros) {
        ActionMap map = area.getActionMap();
        for (Map.Entry<String, MacroAction> entry : ACTIONS.entrySet()) {
            Action original = map.get(entry.getKey());
            if (original != null) {
                map.put(entry.getKey(), wrap(original, e -> {
                    if (!hasSelection(area)) {
                        macros.record(MacroStep.of(entry.getValue()));
                    }
                }));
            }
        }
        wrapText(map, DefaultEditorKit.insertTabAction, "\t", macros);

        Action paste = map.get(DefaultEditorKit.pasteAction);
        if (paste != null) {
            map.put(DefaultEditorKit.pasteAction, wrap(paste, e -> {
                String text = clipboardText();
                if (macros.isRecording() && text != null && !text.isEmpty()) {
                    macros.record(MacroStep.text(text));
                }
            }));
        }

        Keymap keymap = JTextComponent.addKeymap(null, area.getKeymap());
        Action typed = area.getKeymap().getDefaultAction();
        keymap.setDefaultAction(wrap(typed, e -> {
            if (macros.isRecording() && isPrintable(e)) {
                macros.record(MacroStep.text(e.getActionCommand()));
            }
        }));
        area.setKeymap(keymap);
    }

    private static void wrapText(ActionMap map, String name, String text, MacroService macros) {
        Action original = map.get(name);
        if (original != null) {
            map.put(name, wrap(original, e -> macros.record(MacroStep.text(text))));
        }
    }

    private static Action wrap(Action original, Consumer<ActionEvent> before) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                before.accept(e);
                original.actionPerformed(e);
            }
        };
    }

    private static boolean hasSelection(JTextArea area) {
        return area.getSelectionStart() != area.getSelectionEnd();
    }

    private static boolean isPrintable(ActionEvent e) {
        String text = e.getActionCommand();
        int modifiers = e.getModifiers();
        if (text == null || text.isEmpty()) {
            return false;
        }
        if ((modifiers & ActionEvent.ALT_MASK) != (modifiers & ActionEvent.CTRL_MASK)) {
            return false;
        }
        char c = text.charAt(0);
        return c >= 0x20 && c != 0x7F;
    }

    private static String clipboardText() {
        try {
            return (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
        } catch (Exception e) {
            return null;
        }
    }
}
