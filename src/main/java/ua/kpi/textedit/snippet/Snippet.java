package ua.kpi.textedit.snippet;

public record Snippet(long id, String abbreviation, String template, String description, String language) {

    public static Snippet create(String abbreviation, String template, String description) {
        return new Snippet(0, abbreviation, template, description, "java");
    }

    @Override
    public String toString() {
        return abbreviation;
    }
}
