package ua.kpi.textedit.snippet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.storage.StorageService;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SnippetTest {

    @TempDir
    Path dir;

    private StorageService storage;
    private SnippetService snippets;
    private CompletionService completion;
    private final SnippetExpander expander = new SnippetExpander();

    @BeforeEach
    void setUp() {
        storage = new StorageService(dir.resolve("test.db"));
        storage.start();
        snippets = new SnippetService(storage);
        snippets.start();
        completion = new CompletionService(snippets);
    }

    @AfterEach
    void tearDown() {
        storage.stop();
    }

    @Test
    void defaultSnippetsAreCreatedByMigration() {
        assertTrue(snippets.find("psvm").isPresent());
        assertTrue(snippets.find("sout").isPresent());
        assertTrue(snippets.find("fori").isPresent());
        assertTrue(snippets.find("iter").isPresent());
    }

    @Test
    void expandsFinalCaretAndIndent() {
        SnippetExpander.Expansion e = expander.expand("if (x) {\n\t$0\n}", "    ", "A.java");

        assertEquals("if (x) {\n    \t\n    }", e.text());
        assertEquals(14, e.finalCaret());
        assertTrue(e.stops().isEmpty());
    }

    @Test
    void expandsPlaceholdersInOrder() {
        SnippetExpander.Expansion e = expander.expand("for (${2:String} ${1:item} : $3) {$0}", "", null);

        assertEquals("for (String item : ) {}", e.text());
        assertEquals(List.of(
                new SnippetExpander.Stop(1, 12, 4),
                new SnippetExpander.Stop(2, 5, 6),
                new SnippetExpander.Stop(3, 19, 0)), e.stops());
        assertEquals(22, e.finalCaret());
    }

    @Test
    void expandsVariablesAndDollar() {
        SnippetExpander.Expansion e = expander.expand("class ${FILE} // ${DATE} $$5 ${UNKNOWN}", "", "Point.java");

        assertEquals("class Point // " + LocalDate.now() + " $5 ", e.text());
        assertEquals(e.text().length(), e.finalCaret());
    }

    @Test
    void savesEditsAndDeletesSnippet() {
        Snippet saved = snippets.save(Snippet.create("hello", "System.out.println(\"Hello\");", "Привітання"));

        assertTrue(snippets.find("hello").isPresent());

        snippets.save(new Snippet(saved.id(), "hello", "print(\"hi\");", "Змінено", "java"));
        assertEquals("print(\"hi\");", snippets.find("hello").orElseThrow().template());

        snippets.delete(saved);
        assertTrue(snippets.find("hello").isEmpty());
    }

    @Test
    void rejectsDuplicateAndInvalidAbbreviation() {
        assertThrows(IllegalArgumentException.class, () -> snippets.save(Snippet.create("psvm", "x", "")));
        assertThrows(IllegalArgumentException.class, () -> snippets.save(Snippet.create("1abc", "x", "")));
        assertThrows(IllegalArgumentException.class, () -> snippets.save(Snippet.create("a b", "x", "")));
        assertThrows(IllegalArgumentException.class, () -> snippets.save(Snippet.create("abc", "", "")));
    }

    @Test
    void suggestionsPutSnippetsFirstThenKeywordsThenWords() {
        String text = "int counter = 0;\nString status = \"ok\";\nst";

        List<Suggestion> list = completion.suggest("st", text, text.length());

        assertEquals(Suggestion.Kind.KEYWORD, list.get(0).kind());
        assertTrue(list.stream().anyMatch(s -> s.label().equals("static")));
        assertTrue(list.stream().anyMatch(s -> s.label().equals("status") && s.kind() == Suggestion.Kind.WORD));

        List<Suggestion> withSnippet = completion.suggest("so", "", 0);
        assertEquals("sout", withSnippet.get(0).label());
        assertEquals(Suggestion.Kind.SNIPPET, withSnippet.get(0).kind());
    }

    @Test
    void suggestionsHaveNoDuplicates() {
        List<Suggestion> list = completion.suggest("tr", "try trim trim", 0);

        assertEquals(list.size(), list.stream().map(Suggestion::label).distinct().count());
    }

    @Test
    void findsPrefixBeforeCaret() {
        assertEquals("pri", CompletionService.prefixBefore("System.out.pri", 14));
        assertEquals("", CompletionService.prefixBefore("a = ", 4));
        assertEquals("змін", CompletionService.prefixBefore("x змін", 6));
    }
}
