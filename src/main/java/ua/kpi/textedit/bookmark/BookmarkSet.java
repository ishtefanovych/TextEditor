package ua.kpi.textedit.bookmark;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Element;
import javax.swing.text.PlainDocument;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;

public class BookmarkSet implements DocumentListener {

    private final PlainDocument content;
    private final Runnable onChange;
    private final TreeSet<Integer> lines = new TreeSet<>();

    public BookmarkSet(PlainDocument content, Runnable onChange) {
        this.content = content;
        this.onChange = onChange;
    }

    public boolean toggle(int line) {
        boolean added = lines.add(line);
        if (!added) {
            lines.remove(line);
        }
        onChange.run();
        return added;
    }

    public boolean contains(int line) {
        return lines.contains(line);
    }

    public List<Integer> lines() {
        return List.copyOf(lines);
    }

    public void set(List<Integer> newLines) {
        lines.clear();
        int count = lineCount();
        for (int line : newLines) {
            if (line >= 0 && line < count) {
                lines.add(line);
            }
        }
        onChange.run();
    }

    public void clear() {
        lines.clear();
        onChange.run();
    }

    public Integer next(int fromLine) {
        if (lines.isEmpty()) {
            return null;
        }
        Integer next = lines.higher(fromLine);
        return next != null ? next : lines.first();
    }

    public Integer previous(int fromLine) {
        if (lines.isEmpty()) {
            return null;
        }
        Integer previous = lines.lower(fromLine);
        return previous != null ? previous : lines.last();
    }

    private int lineCount() {
        return content.getDefaultRootElement().getElementCount();
    }

    @Override
    public void insertUpdate(DocumentEvent e) {
        Element root = content.getDefaultRootElement();
        DocumentEvent.ElementChange change = e.getChange(root);
        if (change == null || lines.isEmpty()) {
            return;
        }
        int index = change.getIndex();
        int delta = change.getChildrenAdded().length - change.getChildrenRemoved().length;
        boolean atLineStart = e.getOffset() == root.getElement(index).getStartOffset();
        int firstShifted = atLineStart ? index : index + 1;
        shift(firstShifted, delta);
    }

    @Override
    public void removeUpdate(DocumentEvent e) {
        Element root = content.getDefaultRootElement();
        DocumentEvent.ElementChange change = e.getChange(root);
        if (change == null || lines.isEmpty()) {
            return;
        }
        int index = change.getIndex();
        int removed = change.getChildrenRemoved().length;
        int delta = change.getChildrenAdded().length - removed;
        int lastRemoved = index + removed - 1;
        NavigableSet<Integer> merged = lines.subSet(index, false, lastRemoved, true);
        boolean changed = !merged.isEmpty();
        if (changed) {
            merged.clear();
            lines.add(index);
        }
        if (!shift(lastRemoved + 1, delta) && changed) {
            onChange.run();
        }
    }

    @Override
    public void changedUpdate(DocumentEvent e) {
    }

    private boolean shift(int fromLine, int delta) {
        if (delta == 0) {
            return false;
        }
        NavigableSet<Integer> moved = lines.tailSet(fromLine, true);
        if (moved.isEmpty()) {
            return false;
        }
        List<Integer> old = List.copyOf(moved);
        moved.clear();
        for (int line : old) {
            lines.add(line + delta);
        }
        onChange.run();
        return true;
    }
}
