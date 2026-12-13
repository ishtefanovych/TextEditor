package ua.kpi.textedit.bookmark;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.storage.StorageService;

import javax.swing.text.BadLocationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookmarkServiceTest {

    private static final String TEXT = "line 1\nline 2\nline 3\nline 4\nline 5\nline 6";

    @TempDir
    Path dir;

    private StorageService storage;
    private DocumentService documents;
    private BookmarkService bookmarks;
    private final NavigationService navigation = new NavigationService();
    private Document doc;

    @BeforeEach
    void setUp() throws IOException {
        EventBus bus = new EventBus();
        storage = new StorageService(dir.resolve("test.db"));
        storage.start();
        documents = new DocumentService(new EncodingService(), bus);
        bookmarks = new BookmarkService(storage, bus);
        bookmarks.start();
        Path file = dir.resolve("a.txt");
        Files.writeString(file, TEXT);
        doc = documents.open(file, null);
        bookmarks.attach(doc);
    }

    @AfterEach
    void tearDown() {
        storage.stop();
    }

    private int lineStart(int line) {
        return doc.content().getDefaultRootElement().getElement(line).getStartOffset();
    }

    @Test
    void togglesBookmark() {
        assertTrue(bookmarks.toggle(doc, 2));
        assertTrue(bookmarks.has(doc, 2));

        assertFalse(bookmarks.toggle(doc, 2));
        assertFalse(bookmarks.has(doc, 2));
    }

    @Test
    void nextAndPreviousWrapAround() {
        bookmarks.toggle(doc, 1);
        bookmarks.toggle(doc, 4);

        assertEquals(4, bookmarks.next(doc, 1));
        assertEquals(1, bookmarks.next(doc, 4));
        assertEquals(1, bookmarks.previous(doc, 4));
        assertEquals(4, bookmarks.previous(doc, 0));

        bookmarks.clear(doc);
        assertNull(bookmarks.next(doc, 0));
    }

    @Test
    void bookmarkMovesDownWhenLinesInsertedAbove() throws BadLocationException {
        bookmarks.toggle(doc, 3);

        doc.content().insertString(lineStart(1), "new a\nnew b\n", null);

        assertEquals(List.of(5), bookmarks.lines(doc));
    }

    @Test
    void bookmarkMovesWhenEnterPressedAtLineStart() throws BadLocationException {
        bookmarks.toggle(doc, 3);

        doc.content().insertString(lineStart(3), "\n", null);

        assertEquals(List.of(4), bookmarks.lines(doc));
    }

    @Test
    void bookmarkStaysWhenEnterPressedInsideLine() throws BadLocationException {
        bookmarks.toggle(doc, 3);

        doc.content().insertString(lineStart(3) + 2, "\n", null);

        assertEquals(List.of(3), bookmarks.lines(doc));
    }

    @Test
    void typingInLineDoesNotMoveBookmarks() throws BadLocationException {
        bookmarks.toggle(doc, 3);

        doc.content().insertString(lineStart(3), "abc", null);

        assertEquals(List.of(3), bookmarks.lines(doc));
    }

    @Test
    void bookmarkMovesUpWhenLinesRemovedAbove() throws BadLocationException {
        bookmarks.toggle(doc, 4);

        doc.content().remove(lineStart(1), lineStart(3) - lineStart(1));

        assertEquals(List.of(2), bookmarks.lines(doc));
    }

    @Test
    void bookmarksInRemovedBlockMerge() throws BadLocationException {
        bookmarks.toggle(doc, 2);
        bookmarks.toggle(doc, 3);
        bookmarks.toggle(doc, 5);

        doc.content().remove(lineStart(2), lineStart(4) - lineStart(2));

        assertEquals(List.of(2, 3), bookmarks.lines(doc));
    }

    @Test
    void bookmarksArePersistedOnSaveAndRestoredOnOpen() throws BadLocationException, IOException {
        bookmarks.toggle(doc, 1);
        doc.content().insertString(0, "header\n", null);
        documents.save(doc);
        documents.close(doc);

        Document reopened = documents.open(doc.path(), null);
        bookmarks.attach(reopened);

        assertEquals(List.of(2), bookmarks.lines(reopened));
    }

    @Test
    void toggleOnUnmodifiedDocumentIsSavedImmediately() throws IOException {
        bookmarks.toggle(doc, 5);
        documents.close(doc);

        Document reopened = documents.open(doc.path(), null);
        bookmarks.attach(reopened);

        assertEquals(List.of(5), bookmarks.lines(reopened));
    }

    @Test
    void goesToLineAndPage() {
        navigation.setLinesPerPage(2);

        assertEquals(lineStart(3), navigation.offsetOfLine(doc, 4));
        assertEquals(3, navigation.pageCount(doc));
        assertEquals(lineStart(4), navigation.offsetOfPage(doc, 3));
        assertEquals(2, navigation.pageOfLine(3));
    }

    @Test
    void rejectsLineAndPageOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> navigation.offsetOfLine(doc, 0));
        assertThrows(IllegalArgumentException.class, () -> navigation.offsetOfLine(doc, 7));
        assertThrows(IllegalArgumentException.class, () -> navigation.offsetOfPage(doc, 2));
        assertThrows(IllegalArgumentException.class, () -> navigation.setLinesPerPage(0));
    }
}
