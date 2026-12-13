package ua.kpi.textedit.editing;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class HistoryManager {

    public static final int DEFAULT_LIMIT = 1000;

    private final Deque<ICommand> undoStack = new ArrayDeque<>();
    private final Deque<ICommand> redoStack = new ArrayDeque<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private final int limit;
    private ICommand savedTop;
    private boolean savedValid = true;

    public HistoryManager() {
        this(DEFAULT_LIMIT);
    }

    public HistoryManager(int limit) {
        this.limit = limit;
    }

    public void execute(ICommand command) {
        command.execute();
        record(command);
    }

    public void record(ICommand command) {
        ICommand top = undoStack.peek();
        boolean merged = top != null && !isAtSavedState() && top.mergeWith(command);
        if (!merged) {
            undoStack.push(command);
            if (undoStack.size() > limit) {
                undoStack.removeLast();
            }
        }
        redoStack.clear();
        changed();
    }

    public ICommand undo() {
        if (undoStack.isEmpty()) {
            return null;
        }
        ICommand command = undoStack.pop();
        command.undo();
        redoStack.push(command);
        changed();
        return command;
    }

    public ICommand redo() {
        if (redoStack.isEmpty()) {
            return null;
        }
        ICommand command = redoStack.pop();
        command.execute();
        undoStack.push(command);
        changed();
        return command;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public String undoName() {
        return undoStack.isEmpty() ? "" : undoStack.peek().name();
    }

    public String redoName() {
        return redoStack.isEmpty() ? "" : redoStack.peek().name();
    }

    public int size() {
        return undoStack.size();
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
        markSaved();
    }

    public void markSaved() {
        savedTop = undoStack.peek();
        savedValid = true;
        changed();
    }

    public void markUnsaved() {
        savedValid = false;
        changed();
    }

    public boolean isAtSavedState() {
        return savedValid && undoStack.peek() == savedTop;
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private void changed() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }
}
