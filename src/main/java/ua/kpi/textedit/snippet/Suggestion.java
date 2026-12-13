package ua.kpi.textedit.snippet;

public record Suggestion(Kind kind, String label, String detail, Snippet snippet) {

    public enum Kind {
        SNIPPET("сніпет"),
        KEYWORD("ключове слово"),
        WORD("слово");

        private final String title;

        Kind(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }
    }
}
