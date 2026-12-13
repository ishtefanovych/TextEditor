package ua.kpi.textedit.snippet;

import ua.kpi.textedit.core.IService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CompletionService implements IService {

    public static final String NAME = "completion";
    public static final int MAX_SUGGESTIONS = 50;
    public static final int WORD_WINDOW = 50_000;

    private static final Pattern WORD = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]{2,}");

    private static final List<String> KEYWORDS = List.of(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "continue",
            "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for", "if",
            "implements", "import", "instanceof", "int", "interface", "long", "new", "null", "package",
            "private", "protected", "public", "record", "return", "short", "static", "super", "switch",
            "synchronized", "this", "throw", "throws", "try", "var", "void", "volatile", "while", "yield",
            "String", "Integer", "List", "Map", "System");

    private final SnippetService snippets;

    public CompletionService(SnippetService snippets) {
        this.snippets = snippets;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
    }

    public List<Suggestion> suggest(String prefix, String text, int caret) {
        List<Suggestion> result = new ArrayList<>();
        if (prefix.isEmpty()) {
            return result;
        }
        Set<String> used = new LinkedHashSet<>();
        for (Snippet snippet : snippets.list()) {
            if (startsWith(snippet.abbreviation(), prefix) && used.add(snippet.abbreviation())) {
                result.add(new Suggestion(Suggestion.Kind.SNIPPET, snippet.abbreviation(), snippet.description(), snippet));
            }
        }
        for (String keyword : KEYWORDS) {
            if (startsWith(keyword, prefix) && !keyword.equals(prefix) && used.add(keyword)) {
                result.add(new Suggestion(Suggestion.Kind.KEYWORD, keyword, Suggestion.Kind.KEYWORD.title(), null));
            }
        }
        for (String word : wordsAround(text, caret)) {
            if (result.size() >= MAX_SUGGESTIONS) {
                break;
            }
            if (startsWith(word, prefix) && !word.equals(prefix) && used.add(word)) {
                result.add(new Suggestion(Suggestion.Kind.WORD, word, Suggestion.Kind.WORD.title(), null));
            }
        }
        return result.size() > MAX_SUGGESTIONS ? result.subList(0, MAX_SUGGESTIONS) : result;
    }

    public static String prefixBefore(String text, int caret) {
        int start = caret;
        while (start > 0 && isWordChar(text.charAt(start - 1))) {
            start--;
        }
        return text.substring(start, caret);
    }

    public static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private Set<String> wordsAround(String text, int caret) {
        int from = Math.max(0, caret - WORD_WINDOW);
        int to = Math.min(text.length(), caret + WORD_WINDOW);
        Set<String> words = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Matcher matcher = WORD.matcher(text).region(from, to);
        while (matcher.find()) {
            if (matcher.end() != caret) {
                words.add(matcher.group());
            }
        }
        return words;
    }

    private static boolean startsWith(String value, String prefix) {
        return value.regionMatches(true, 0, prefix, 0, prefix.length());
    }
}
