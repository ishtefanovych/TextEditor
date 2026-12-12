package ua.kpi.textedit.editing;

public record SearchOptions(boolean matchCase, boolean wholeWord, boolean regex, boolean wrap) {

    public static SearchOptions simple() {
        return new SearchOptions(false, false, false, true);
    }
}
