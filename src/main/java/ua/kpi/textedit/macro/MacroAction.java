package ua.kpi.textedit.macro;

public enum MacroAction {

    INSERT_TEXT("Ввести текст", false),
    NEW_LINE("Новий рядок", true),
    DELETE_BACKWARD("Видалити символ ліворуч", true),
    DELETE_FORWARD("Видалити символ праворуч", true),
    MOVE_LEFT("Курсор ліворуч", true),
    MOVE_RIGHT("Курсор праворуч", true),
    MOVE_UP("Курсор вгору", true),
    MOVE_DOWN("Курсор вниз", true),
    LINE_START("На початок рядка", false),
    LINE_END("На кінець рядка", false),
    WORD_LEFT("На слово ліворуч", true),
    WORD_RIGHT("На слово праворуч", true),
    DOC_START("На початок документа", false),
    DOC_END("На кінець документа", false);

    private final String label;
    private final boolean countable;

    MacroAction(String label, boolean countable) {
        this.label = label;
        this.countable = countable;
    }

    public String label() {
        return label;
    }

    public boolean isCountable() {
        return countable;
    }
}
