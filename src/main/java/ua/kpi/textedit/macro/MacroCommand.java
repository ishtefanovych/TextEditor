package ua.kpi.textedit.macro;

import ua.kpi.textedit.editing.DeleteTextCommand;
import ua.kpi.textedit.editing.ICommand;
import ua.kpi.textedit.editing.Indentation;
import ua.kpi.textedit.editing.InsertTextCommand;
import ua.kpi.textedit.editing.TextBuffer;
import ua.kpi.textedit.editing.TextCommand;

import java.util.ArrayList;
import java.util.List;

public class MacroCommand extends TextCommand {

    private final Macro macro;
    private final int times;
    private final List<ICommand> done = new ArrayList<>();
    private boolean played;
    private int caret;
    private int endCaret;

    public MacroCommand(TextBuffer buffer, int caret, Macro macro, int times) {
        super(buffer, caret);
        this.macro = macro;
        this.times = times;
    }

    @Override
    public void execute() {
        if (played) {
            for (ICommand command : done) {
                command.execute();
            }
            return;
        }
        caret = offset;
        for (int i = 0; i < times; i++) {
            for (MacroStep step : macro.steps()) {
                apply(step);
            }
        }
        endCaret = caret;
        played = true;
    }

    @Override
    public void undo() {
        for (int i = done.size() - 1; i >= 0; i--) {
            done.get(i).undo();
        }
    }

    @Override
    public String name() {
        return "Макрос «" + macro.name() + "»" + (times > 1 ? " ×" + times : "");
    }

    @Override
    public int caretAfterExecute() {
        return endCaret;
    }

    @Override
    public int caretAfterUndo() {
        return offset;
    }

    public boolean changedText() {
        return !done.isEmpty();
    }

    private void apply(MacroStep step) {
        int n = step.count();
        switch (step.action()) {
            case INSERT_TEXT -> {
                run(new InsertTextCommand(buffer, caret, step.param()));
                caret += step.param().length();
            }
            case NEW_LINE -> {
                for (int i = 0; i < n; i++) {
                    int lineStart = buffer.lineStart(buffer.lineOf(caret));
                    String text = Indentation.newLine(buffer.text(lineStart, caret - lineStart));
                    run(new InsertTextCommand(buffer, caret, text));
                    caret += text.length();
                }
            }
            case DELETE_BACKWARD -> {
                int k = Math.min(n, caret);
                if (k > 0) {
                    run(new DeleteTextCommand(buffer, caret - k, k));
                    caret -= k;
                }
            }
            case DELETE_FORWARD -> {
                int k = Math.min(n, buffer.length() - caret);
                if (k > 0) {
                    run(new DeleteTextCommand(buffer, caret, k));
                }
            }
            case MOVE_LEFT -> caret = Math.max(0, caret - n);
            case MOVE_RIGHT -> caret = Math.min(buffer.length(), caret + n);
            case MOVE_UP -> caret = moveLines(-n);
            case MOVE_DOWN -> caret = moveLines(n);
            case LINE_START -> caret = buffer.lineStart(buffer.lineOf(caret));
            case LINE_END -> caret = buffer.lineEnd(buffer.lineOf(caret));
            case WORD_LEFT -> {
                for (int i = 0; i < n; i++) {
                    caret = wordLeft(caret);
                }
            }
            case WORD_RIGHT -> {
                for (int i = 0; i < n; i++) {
                    caret = wordRight(caret);
                }
            }
            case DOC_START -> caret = 0;
            case DOC_END -> caret = buffer.length();
        }
    }

    private void run(ICommand command) {
        command.execute();
        done.add(command);
    }

    private int moveLines(int delta) {
        int line = buffer.lineOf(caret);
        int column = caret - buffer.lineStart(line);
        int target = Math.max(0, Math.min(buffer.lineCount() - 1, line + delta));
        return Math.min(buffer.lineStart(target) + column, buffer.lineEnd(target));
    }

    private int wordRight(int position) {
        int length = buffer.length();
        if (position >= length) {
            return length;
        }
        if (isWordChar(buffer.charAt(position))) {
            while (position < length && isWordChar(buffer.charAt(position))) {
                position++;
            }
        } else {
            position++;
        }
        while (position < length && buffer.charAt(position) == ' ') {
            position++;
        }
        return position;
    }

    private int wordLeft(int position) {
        if (position <= 0) {
            return 0;
        }
        position--;
        while (position > 0 && buffer.charAt(position) == ' ') {
            position--;
        }
        if (isWordChar(buffer.charAt(position))) {
            while (position > 0 && isWordChar(buffer.charAt(position - 1))) {
                position--;
            }
        }
        return position;
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }
}
