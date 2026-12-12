package ua.kpi.textedit.editing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.encoding.EncodingService;

import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class EditServiceTest {

    @TempDir
    Path dir;

    private DocumentService documents;
    private EditService edits;
    private Document doc;
    private PlainDocument content;

    @BeforeEach
    void setUp() {
        EventBus bus = new EventBus();
        documents = new DocumentService(new EncodingService(), bus);
        edits = new EditService(bus);
        edits.start();
        doc = documents.create();
        edits.attach(doc);
        content = doc.content();
    }

    private void type(int offset, String text) throws BadLocationException {
        for (int i = 0; i < text.length(); i++) {
            content.replace(offset + i, 0, String.valueOf(text.charAt(i)), null);
        }
    }

    @Test
    void typingGoesToHistoryAndUndoRestoresText() throws BadLocationException {
        type(0, "hello");

        assertEquals("hello", doc.text());
        assertTrue(edits.history(doc).canUndo());

        edits.undo(doc);
        assertEquals("", doc.text());

        edits.redo(doc);
        assertEquals("hello", doc.text());
    }

    @Test
    void typingIsGroupedByWords() throws BadLocationException {
        type(0, "one two");

        assertEquals(2, edits.history(doc).size());
        edits.undo(doc);
        assertEquals("one ", doc.text());
        edits.undo(doc);
        assertEquals("", doc.text());
    }

    @Test
    void backspacesAreGrouped() throws BadLocationException {
        content.insertString(0, "abcdef", null);
        edits.history(doc).markSaved();

        content.remove(5, 1);
        content.remove(4, 1);
        content.remove(3, 1);

        assertEquals("abc", doc.text());
        int caret = edits.undo(doc);
        assertEquals("abcdef", doc.text());
        assertEquals(6, caret);
    }

    @Test
    void replaceSelectionIsOneCommand() throws BadLocationException {
        content.insertString(0, "old text", null);
        edits.history(doc).clear();

        content.replace(0, 3, "new", null);

        assertEquals("new text", doc.text());
        edits.undo(doc);
        assertEquals("old text", doc.text());
        assertFalse(edits.history(doc).canUndo());
    }

    @Test
    void newEditClearsRedo() throws BadLocationException {
        type(0, "abc");
        edits.undo(doc);

        type(0, "x");

        assertFalse(edits.history(doc).canRedo());
    }

    @Test
    void historyIsLimited() {
        HistoryManager history = new HistoryManager(3);
        TextBuffer buffer = edits.buffer(doc);
        for (int i = 0; i < 5; i++) {
            history.execute(new InsertTextCommand(buffer, 0, i + " "));
        }

        assertEquals(3, history.size());
    }

    @Test
    void undoToSavedStateClearsModifiedFlag() throws BadLocationException, IOException {
        Path file = dir.resolve("a.txt");
        Files.writeString(file, "text");
        Document opened = documents.open(file, null);
        edits.attach(opened);

        opened.content().insertString(0, "more ", null);
        assertTrue(opened.isModified());

        edits.undo(opened);
        assertFalse(opened.isModified());
    }

    @Test
    void mergeStopsAfterSave() throws BadLocationException, IOException {
        type(0, "abc");
        documents.saveAs(doc, dir.resolve("b.txt"));

        type(3, "def");
        edits.undo(doc);

        assertEquals("abc", doc.text());
        assertFalse(doc.isModified());
    }

    @Test
    void reloadClearsHistory() throws BadLocationException, IOException {
        Path file = dir.resolve("c.txt");
        Files.writeString(file, "text");
        Document opened = documents.open(file, null);
        edits.attach(opened);
        opened.content().insertString(0, "x", null);

        documents.reload(opened, documents.read(file, StandardCharsets.UTF_8));

        assertEquals("text", opened.text());
        assertFalse(edits.history(opened).canUndo());
    }

    @Test
    void replaceAllIsUndoneAtOnce() throws BadLocationException {
        content.insertString(0, "cat dog cat bird Cat", null);
        edits.history(doc).clear();

        int count = edits.replaceAll(doc, "cat", "fox", SearchOptions.simple());

        assertEquals(3, count);
        assertEquals("fox dog fox bird fox", doc.text());
        edits.undo(doc);
        assertEquals("cat dog cat bird Cat", doc.text());
    }

    @Test
    void replaceAllWithRegexGroups() throws BadLocationException {
        content.insertString(0, "int a = 1;\nint b = 22;", null);

        int count = edits.replaceAll(doc, "(\\w+) = (\\d+)", "$2 -> $1", new SearchOptions(true, false, true, true));

        assertEquals(2, count);
        assertEquals("int 1 -> a;\nint 22 -> b;", doc.text());
    }

    @Test
    void randomEditsAreFullyUndone() throws BadLocationException {
        Random random = new Random(42);
        content.insertString(0, "The quick brown fox jumps over the lazy dog", null);
        edits.history(doc).clear();
        String original = doc.text();

        for (int i = 0; i < 300; i++) {
            int length = content.getLength();
            int offset = random.nextInt(length + 1);
            switch (random.nextInt(3)) {
                case 0 -> content.insertString(offset, String.valueOf((char) ('a' + random.nextInt(26))), null);
                case 1 -> {
                    if (offset < length) {
                        content.remove(offset, Math.min(1 + random.nextInt(3), length - offset));
                    }
                }
                default -> {
                    int removeLength = Math.min(random.nextInt(4), length - offset);
                    content.replace(offset, removeLength, "XY", null);
                }
            }
        }
        while (edits.history(doc).canUndo()) {
            edits.undo(doc);
        }

        assertEquals(original, doc.text());
    }
}
