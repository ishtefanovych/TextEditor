package ua.kpi.textedit.highlight;

import org.junit.jupiter.api.Test;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.encoding.EncodingService;

import javax.swing.text.BadLocationException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class HighlightTest {

    private final JavaHighlightStrategy java = new JavaHighlightStrategy();

    private String describe(String line) {
        List<Token> tokens = new ArrayList<>();
        java.tokenize(line, HighlightStrategy.INITIAL_STATE, tokens);
        return tokens.stream()
                .map(t -> t.type() + ":" + line.substring(t.start(), t.end()))
                .collect(Collectors.joining(" "));
    }

    @Test
    void highlightsKeywordsTypesAndLiterals() {
        assertEquals("KEYWORD:public KEYWORD:static TYPE:String LITERAL:null",
                describe("public static String name = null;"));
    }

    @Test
    void highlightsStringsWithEscapesAndChars() {
        assertEquals("TYPE:String STRING:\"a \\\" b\" STRING:'\\n'",
                describe("String s = \"a \\\" b\" + '\\n';"));
    }

    @Test
    void highlightsNumbers() {
        assertEquals("NUMBER:42 NUMBER:0xFF NUMBER:1_000L NUMBER:3.14e-2 NUMBER:.5f",
                describe("x = 42 + 0xFF + 1_000L + 3.14e-2 + .5f;"));
    }

    @Test
    void highlightsCommentsAndAnnotations() {
        assertEquals("ANNOTATION:@Override KEYWORD:public KEYWORD:void COMMENT:// done",
                describe("@Override public void run() {} // done"));
        assertEquals("KEYWORD:int COMMENT:/* a */ KEYWORD:int",
                describe("int /* a */ int"));
    }

    @Test
    void commentMarkerInsideStringIsNotComment() {
        assertEquals("TYPE:String STRING:\"http://x\"", describe("String url = \"http://x\";"));
    }

    @Test
    void blockCommentContinuesOnNextLines() {
        List<Token> tokens = new ArrayList<>();
        int state = java.tokenize("int a; /* start", 0, tokens);
        assertEquals(JavaHighlightStrategy.BLOCK_COMMENT, state);

        tokens.clear();
        state = java.tokenize("still comment", state, tokens);
        assertEquals(JavaHighlightStrategy.BLOCK_COMMENT, state);
        assertEquals(List.of(new Token(0, 13, TokenType.COMMENT)), tokens);

        tokens.clear();
        state = java.tokenize("end */ int b;", state, tokens);
        assertEquals(HighlightStrategy.INITIAL_STATE, state);
        assertEquals(TokenType.COMMENT, tokens.get(0).type());
        assertEquals(TokenType.KEYWORD, tokens.get(1).type());
    }

    @Test
    void textBlockSpansLines() {
        List<Token> tokens = new ArrayList<>();
        int state = java.tokenize("String s = \"\"\"", 0, tokens);
        assertEquals(JavaHighlightStrategy.TEXT_BLOCK, state);

        tokens.clear();
        state = java.tokenize("  text // not a comment", state, tokens);
        assertEquals(JavaHighlightStrategy.TEXT_BLOCK, state);
        assertEquals(TokenType.STRING, tokens.get(0).type());

        tokens.clear();
        state = java.tokenize("  \"\"\";", state, tokens);
        assertEquals(HighlightStrategy.INITIAL_STATE, state);
    }

    @Test
    void documentStatesUpdateAfterEdit() throws BadLocationException {
        EventBus bus = new EventBus();
        Document doc = new DocumentService(new EncodingService(), bus).create();
        doc.content().insertString(0, "/*\nint a;\n*/\nint b;", null);
        DocumentHighlighter highlighter = new DocumentHighlighter(doc.content(), java);
        doc.content().addDocumentListener(highlighter);

        assertEquals(TokenType.COMMENT, highlighter.tokens(1).get(0).type());
        assertEquals(TokenType.KEYWORD, highlighter.tokens(3).get(0).type());

        doc.content().remove(0, 2);

        assertEquals(TokenType.KEYWORD, highlighter.tokens(1).get(0).type());
        assertEquals(TokenType.KEYWORD, highlighter.tokens(3).get(0).type());
    }

    @Test
    void serviceChoosesStrategyByExtension() {
        EventBus bus = new EventBus();
        HighlightService service = new HighlightService(bus);
        Document doc = new DocumentService(new EncodingService(), bus).create();

        assertEquals("Звичайний текст", service.strategyFor(doc).name());
        assertTrue(new JavaHighlightStrategy().supports("Main.JAVA"));
        assertFalse(new JavaHighlightStrategy().supports("notes.txt"));
    }

    @Test
    void stylesAreShared() {
        TokenStyle first = StyleFactory.forType(TokenType.KEYWORD);
        TokenStyle second = StyleFactory.get(first.color(), true, false);
        int before = StyleFactory.createdCount();

        for (int i = 0; i < 1000; i++) {
            StyleFactory.get(first.color(), true, false);
        }

        assertSame(first, second);
        assertSame(first, StyleFactory.forType(TokenType.LITERAL));
        assertEquals(before, StyleFactory.createdCount());
    }

    @Test
    void firstScreenOfLargeFileIsFast() throws BadLocationException {
        EventBus bus = new EventBus();
        Document doc = new DocumentService(new EncodingService(), bus).create();
        StringBuilder text = new StringBuilder();
        while (text.length() < 10 * 1024 * 1024) {
            text.append("    public static int value = 42; // comment \"text\"\n");
        }
        doc.content().insertString(0, text.toString(), null);
        DocumentHighlighter highlighter = new DocumentHighlighter(doc.content(), java);

        long start = System.nanoTime();
        for (int line = 0; line < 60; line++) {
            highlighter.tokens(line);
        }
        long firstScreenMs = (System.nanoTime() - start) / 1_000_000;

        start = System.nanoTime();
        int last = doc.content().getDefaultRootElement().getElementCount() - 1;
        highlighter.tokens(last);
        long lastLineMs = (System.nanoTime() - start) / 1_000_000;

        System.out.println("Highlight: first screen " + firstScreenMs + " ms, last line of 10 MB " + lastLineMs + " ms");
        assertTrue(firstScreenMs < 500);
        assertTrue(lastLineMs < 2000);
    }
}
