package ua.kpi.textedit.document;

public enum LineEnding {

    CRLF("\r\n"),
    LF("\n"),
    CR("\r");

    private final String separator;

    LineEnding(String separator) {
        this.separator = separator;
    }

    public String separator() {
        return separator;
    }

    public String apply(String normalizedText) {
        return this == LF ? normalizedText : normalizedText.replace("\n", separator);
    }

    public static String normalize(String text) {
        if (text.indexOf('\r') < 0) {
            return text;
        }
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    public static LineEnding detect(String text) {
        int crlf = 0;
        int lf = 0;
        int cr = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\r') {
                if (i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    crlf++;
                    i++;
                } else {
                    cr++;
                }
            } else if (c == '\n') {
                lf++;
            }
        }
        if (crlf == 0 && lf == 0 && cr == 0) {
            return systemDefault();
        }
        if (crlf >= lf && crlf >= cr) {
            return CRLF;
        }
        return lf >= cr ? LF : CR;
    }

    public static LineEnding systemDefault() {
        return "\r\n".equals(System.lineSeparator()) ? CRLF : LF;
    }
}
