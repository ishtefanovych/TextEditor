package ua.kpi.textedit.highlight;

import java.util.List;
import java.util.Set;

public class JavaHighlightStrategy implements HighlightStrategy {

    public static final int BLOCK_COMMENT = 1;
    public static final int TEXT_BLOCK = 2;

    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
            "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float",
            "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native",
            "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp",
            "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void",
            "volatile", "while", "var", "record", "yield", "sealed", "permits");

    private static final Set<String> LITERALS = Set.of("true", "false", "null");

    @Override
    public String name() {
        return "Java";
    }

    @Override
    public boolean supports(String fileName) {
        return fileName != null && fileName.toLowerCase().endsWith(".java");
    }

    @Override
    public int tokenize(CharSequence s, int state, List<Token> out) {
        int n = s.length();
        int i = 0;
        if (state == BLOCK_COMMENT) {
            int end = indexOf(s, "*/", 0);
            if (end < 0) {
                add(out, 0, n, TokenType.COMMENT);
                return BLOCK_COMMENT;
            }
            add(out, 0, end + 2, TokenType.COMMENT);
            i = end + 2;
        } else if (state == TEXT_BLOCK) {
            int end = closingTextBlock(s, 0);
            if (end < 0) {
                add(out, 0, n, TokenType.STRING);
                return TEXT_BLOCK;
            }
            add(out, 0, end, TokenType.STRING);
            i = end;
        }

        while (i < n) {
            char c = s.charAt(i);
            char next = i + 1 < n ? s.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                add(out, i, n - i, TokenType.COMMENT);
                return INITIAL_STATE;
            }
            if (c == '/' && next == '*') {
                int end = indexOf(s, "*/", i + 2);
                if (end < 0) {
                    add(out, i, n - i, TokenType.COMMENT);
                    return BLOCK_COMMENT;
                }
                add(out, i, end + 2 - i, TokenType.COMMENT);
                i = end + 2;
            } else if (startsWith(s, "\"\"\"", i)) {
                int end = closingTextBlock(s, i + 3);
                if (end < 0) {
                    add(out, i, n - i, TokenType.STRING);
                    return TEXT_BLOCK;
                }
                add(out, i, end - i, TokenType.STRING);
                i = end;
            } else if (c == '"' || c == '\'') {
                int end = closingQuote(s, i + 1, c);
                add(out, i, end - i, TokenType.STRING);
                i = end;
            } else if (c == '@' && Character.isJavaIdentifierStart(next)) {
                int end = i + 1;
                while (end < n && (Character.isJavaIdentifierPart(s.charAt(end)) || s.charAt(end) == '.')) {
                    end++;
                }
                add(out, i, end - i, TokenType.ANNOTATION);
                i = end;
            } else if (Character.isDigit(c) || (c == '.' && Character.isDigit(next))) {
                int end = scanNumber(s, i);
                add(out, i, end - i, TokenType.NUMBER);
                i = end;
            } else if (Character.isJavaIdentifierStart(c)) {
                int end = i + 1;
                while (end < n && Character.isJavaIdentifierPart(s.charAt(end))) {
                    end++;
                }
                String word = s.subSequence(i, end).toString();
                if (KEYWORDS.contains(word)) {
                    add(out, i, end - i, TokenType.KEYWORD);
                } else if (LITERALS.contains(word)) {
                    add(out, i, end - i, TokenType.LITERAL);
                } else if (Character.isUpperCase(c)) {
                    add(out, i, end - i, TokenType.TYPE);
                }
                i = end;
            } else {
                i++;
            }
        }
        return INITIAL_STATE;
    }

    private static int scanNumber(CharSequence s, int i) {
        int n = s.length();
        int end = i;
        while (end < n) {
            char c = s.charAt(end);
            boolean sign = (c == '+' || c == '-') && end > i
                    && (s.charAt(end - 1) == 'e' || s.charAt(end - 1) == 'E')
                    && !isHex(s, i);
            if (Character.isLetterOrDigit(c) || c == '_' || c == '.' || sign) {
                end++;
            } else {
                break;
            }
        }
        return end;
    }

    private static boolean isHex(CharSequence s, int i) {
        return i + 1 < s.length() && s.charAt(i) == '0' && (s.charAt(i + 1) == 'x' || s.charAt(i + 1) == 'X');
    }

    private static int closingQuote(CharSequence s, int from, char quote) {
        int i = from;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == quote) {
                return i + 1;
            } else {
                i++;
            }
        }
        return s.length();
    }

    private static int closingTextBlock(CharSequence s, int from) {
        int i = from;
        while (i < s.length()) {
            if (s.charAt(i) == '\\') {
                i += 2;
            } else if (startsWith(s, "\"\"\"", i)) {
                return i + 3;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static boolean startsWith(CharSequence s, String prefix, int at) {
        if (at + prefix.length() > s.length()) {
            return false;
        }
        for (int k = 0; k < prefix.length(); k++) {
            if (s.charAt(at + k) != prefix.charAt(k)) {
                return false;
            }
        }
        return true;
    }

    private static int indexOf(CharSequence s, String what, int from) {
        for (int i = from; i + what.length() <= s.length(); i++) {
            if (startsWith(s, what, i)) {
                return i;
            }
        }
        return -1;
    }

    private static void add(List<Token> out, int start, int length, TokenType type) {
        if (length > 0) {
            out.add(new Token(start, length, type));
        }
    }
}
