package ua.kpi.textedit.highlight;

public record Token(int start, int length, TokenType type) {

    public int end() {
        return start + length;
    }
}
