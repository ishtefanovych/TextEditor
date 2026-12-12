package ua.kpi.textedit.editing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextSearch {

    public record Match(int start, int end, String replacement) {

        public int length() {
            return end - start;
        }
    }

    public Pattern compile(String query, SearchOptions options) {
        String regex = options.regex() ? query : Pattern.quote(query);
        if (options.wholeWord()) {
            regex = "(?<![\\p{L}\\p{N}_])(?:" + regex + ")(?![\\p{L}\\p{N}_])";
        }
        int flags = options.matchCase() ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
        return Pattern.compile(regex, flags | Pattern.MULTILINE);
    }

    public Optional<Match> findNext(String text, String query, int from, SearchOptions options) {
        if (query.isEmpty()) {
            return Optional.empty();
        }
        Matcher matcher = compile(query, options).matcher(text);
        if (find(matcher, from)) {
            return Optional.of(new Match(matcher.start(), matcher.end(), null));
        }
        if (options.wrap() && from > 0 && find(matcher, 0) && matcher.start() < from) {
            return Optional.of(new Match(matcher.start(), matcher.end(), null));
        }
        return Optional.empty();
    }

    public Optional<Match> findPrevious(String text, String query, int before, SearchOptions options) {
        List<Match> all = findAll(text, query, options, null);
        Match last = null;
        for (Match match : all) {
            if (match.end() <= before) {
                last = match;
            }
        }
        if (last == null && options.wrap() && !all.isEmpty()) {
            Match candidate = all.get(all.size() - 1);
            if (candidate.end() > before) {
                last = candidate;
            }
        }
        return Optional.ofNullable(last);
    }

    public List<Match> findAll(String text, String query, SearchOptions options, String replacement) {
        List<Match> matches = new ArrayList<>();
        if (query.isEmpty()) {
            return matches;
        }
        Matcher matcher = compile(query, options).matcher(text);
        String template = replacement == null || options.regex()
                ? replacement
                : Matcher.quoteReplacement(replacement);
        StringBuilder sb = new StringBuilder();
        int appendPosition = 0;
        while (matcher.find()) {
            if (matcher.end() == matcher.start()) {
                continue;
            }
            String value = null;
            if (template != null) {
                int before = sb.length() + (matcher.start() - appendPosition);
                matcher.appendReplacement(sb, template);
                value = sb.substring(before);
                appendPosition = matcher.end();
            }
            matches.add(new Match(matcher.start(), matcher.end(), value));
        }
        return matches;
    }

    private boolean find(Matcher matcher, int from) {
        while (from <= matcher.regionEnd() && matcher.find(from)) {
            if (matcher.end() > matcher.start()) {
                return true;
            }
            from = matcher.end() + 1;
        }
        return false;
    }
}
