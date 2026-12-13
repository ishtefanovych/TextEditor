package ua.kpi.textedit.editing;

public final class Indentation {

    private Indentation() {
    }

    public static String leading(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return line.substring(0, i);
    }

    public static String newLine(String lineBeforeCaret) {
        String indent = leading(lineBeforeCaret);
        if (lineBeforeCaret.stripTrailing().endsWith("{")) {
            boolean spaces = !indent.isEmpty() && indent.indexOf('\t') < 0;
            indent += spaces ? "    " : "\t";
        }
        return "\n" + indent;
    }
}
