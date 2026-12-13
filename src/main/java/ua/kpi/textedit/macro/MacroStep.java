package ua.kpi.textedit.macro;

public record MacroStep(MacroAction action, String param) {

    public static MacroStep text(String text) {
        return new MacroStep(MacroAction.INSERT_TEXT, text);
    }

    public static MacroStep of(MacroAction action) {
        return new MacroStep(action, action.isCountable() ? "1" : null);
    }

    public static MacroStep of(MacroAction action, int count) {
        return new MacroStep(action, String.valueOf(count));
    }

    public int count() {
        if (param == null) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(param));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public String describe() {
        if (action == MacroAction.INSERT_TEXT) {
            String visible = param.replace("\n", "↵").replace("\t", "→");
            return action.label() + ": «" + visible + "»";
        }
        return action.isCountable() && count() > 1 ? action.label() + " ×" + count() : action.label();
    }
}
