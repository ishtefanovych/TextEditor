package ua.kpi.textedit.snippet;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class SnippetExpander {

    public record Stop(int index, int start, int length) {
    }

    public record Expansion(String text, List<Stop> stops, int finalCaret) {
    }

    public Expansion expand(String template, String indent, String fileName) {
        Map<String, String> variables = Map.of(
                "DATE", LocalDate.now().toString(),
                "TIME", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                "FILE", baseName(fileName));
        StringBuilder out = new StringBuilder();
        TreeMap<Integer, Stop> stops = new TreeMap<>();
        int finalCaret = -1;
        int i = 0;
        while (i < template.length()) {
            char c = template.charAt(i);
            if (c == '\n') {
                out.append('\n').append(indent);
                i++;
            } else if (c == '$' && i + 1 < template.length()) {
                char next = template.charAt(i + 1);
                if (next == '$') {
                    out.append('$');
                    i += 2;
                } else if (Character.isDigit(next)) {
                    int number = next - '0';
                    if (number == 0) {
                        finalCaret = out.length();
                    } else {
                        stops.putIfAbsent(number, new Stop(number, out.length(), 0));
                    }
                    i += 2;
                } else if (next == '{') {
                    int close = template.indexOf('}', i);
                    if (close < 0) {
                        out.append(c);
                        i++;
                        continue;
                    }
                    String body = template.substring(i + 2, close);
                    int colon = body.indexOf(':');
                    String head = colon >= 0 ? body.substring(0, colon) : body;
                    if (!head.isEmpty() && head.chars().allMatch(Character::isDigit)) {
                        int number = Integer.parseInt(head);
                        String value = colon >= 0 ? body.substring(colon + 1) : "";
                        if (number == 0) {
                            finalCaret = out.length();
                        } else {
                            stops.putIfAbsent(number, new Stop(number, out.length(), value.length()));
                        }
                        out.append(value);
                    } else {
                        out.append(variables.getOrDefault(head, ""));
                    }
                    i = close + 1;
                } else {
                    out.append(c);
                    i++;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        if (finalCaret < 0) {
            finalCaret = out.length();
        }
        List<Stop> ordered = new ArrayList<>(stops.values());
        ordered.sort(Comparator.comparingInt(Stop::index));
        return new Expansion(out.toString(), ordered, finalCaret);
    }

    private static String baseName(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "Main";
        }
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
