package ua.kpi.textedit.editing;

import org.junit.jupiter.api.Test;

import java.util.regex.PatternSyntaxException;

import static org.junit.jupiter.api.Assertions.*;

class TextSearchTest {

    private final TextSearch search = new TextSearch();
    private final String text = "Main main MAIN domain main_class";

    @Test
    void findsIgnoringCase() {
        assertEquals(5, search.findAll(text, "main", SearchOptions.simple(), null).size());
    }

    @Test
    void findsWithMatchCase() {
        SearchOptions options = new SearchOptions(true, false, false, true);

        assertEquals(3, search.findAll(text, "main", options, null).size());
    }

    @Test
    void findsWholeWords() {
        SearchOptions options = new SearchOptions(false, true, false, true);

        assertEquals(3, search.findAll(text, "main", options, null).size());
    }

    @Test
    void wholeWordWorksForCyrillic() {
        SearchOptions options = new SearchOptions(false, true, false, true);

        assertEquals(1, search.findAll("рядок рядки рядок_1", "рядок", options, null).size());
    }

    @Test
    void literalSearchEscapesSpecialCharacters() {
        assertEquals(1, search.findAll("a.b axb", "a.b", SearchOptions.simple(), null).size());
    }

    @Test
    void findNextWrapsAround() {
        TextSearch.Match match = search.findNext(text, "Main", 20, SearchOptions.simple()).orElseThrow();

        assertEquals(22, match.start());

        TextSearch.Match wrapped = search.findNext(text, "MAIN", 28, new SearchOptions(true, false, false, true))
                .orElseThrow();
        assertEquals(10, wrapped.start());
    }

    @Test
    void findNextWithoutWrapStops() {
        SearchOptions options = new SearchOptions(true, false, false, false);

        assertTrue(search.findNext(text, "Main", 1, options).isEmpty());
    }

    @Test
    void findPreviousGoesBackward() {
        TextSearch.Match match = search.findPrevious(text, "main", 10, SearchOptions.simple()).orElseThrow();

        assertEquals(5, match.start());
    }

    @Test
    void invalidRegexThrows() {
        assertThrows(PatternSyntaxException.class,
                () -> search.findAll(text, "(", new SearchOptions(false, false, true, true), null));
    }

    @Test
    void emptyMatchesAreIgnored() {
        assertTrue(search.findAll(text, "x*", new SearchOptions(false, false, true, true), null).isEmpty());
        assertTrue(search.findNext(text, "x*", 0, new SearchOptions(false, false, true, true)).isEmpty());
    }
}
