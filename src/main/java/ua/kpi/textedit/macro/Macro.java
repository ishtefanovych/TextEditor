package ua.kpi.textedit.macro;

import java.util.List;

public record Macro(long id, String name, List<MacroStep> steps) {

    public Macro {
        steps = List.copyOf(steps);
    }

    public boolean isSaved() {
        return id > 0;
    }

    @Override
    public String toString() {
        return name + " (" + steps.size() + " кр.)";
    }
}
