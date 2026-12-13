package ua.kpi.textedit.highlight;

import java.util.List;

public class PlainTextStrategy implements HighlightStrategy {

    @Override
    public String name() {
        return "Звичайний текст";
    }

    @Override
    public boolean supports(String fileName) {
        return true;
    }

    @Override
    public int tokenize(CharSequence line, int startState, List<Token> out) {
        return INITIAL_STATE;
    }
}
