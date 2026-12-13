package ua.kpi.textedit.highlight;

import java.util.List;

public interface HighlightStrategy {

    int INITIAL_STATE = 0;

    String name();

    boolean supports(String fileName);

    int tokenize(CharSequence line, int startState, List<Token> out);
}
