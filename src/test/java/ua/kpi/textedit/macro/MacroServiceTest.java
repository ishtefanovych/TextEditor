package ua.kpi.textedit.macro;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.storage.StorageService;

import javax.swing.text.BadLocationException;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MacroServiceTest {

    @TempDir
    Path dir;

    private StorageService storage;
    private EditService edits;
    private MacroService macros;
    private Document doc;

    private final Macro commentLine = new Macro(0, "comment", List.of(
            MacroStep.of(MacroAction.LINE_START),
            MacroStep.text("// "),
            MacroStep.of(MacroAction.MOVE_DOWN)));

    @BeforeEach
    void setUp() throws BadLocationException {
        EventBus bus = new EventBus();
        storage = new StorageService(dir.resolve("test.db"));
        storage.start();
        edits = new EditService(bus);
        edits.start();
        macros = new MacroService(storage, edits, bus);
        doc = new DocumentService(new EncodingService(), bus).create();
        edits.attach(doc);
        doc.content().insertString(0, "int a = 1;\nint b = 2;\nint c = 3;\nint d = 4;", null);
        edits.history(doc).clear();
    }

    @AfterEach
    void tearDown() {
        storage.stop();
    }

    @Test
    void playsMacroSeveralTimes() {
        MacroCommand command = macros.play(doc, 3, commentLine, 3);

        assertEquals("// int a = 1;\n// int b = 2;\n// int c = 3;\nint d = 4;", doc.text());
        assertEquals(45, command.caretAfterExecute());
    }

    @Test
    void wholePlaybackIsUndoneAtOnce() {
        macros.play(doc, 0, commentLine, 4);

        assertEquals(1, edits.history(doc).size());
        edits.undo(doc);
        assertEquals("int a = 1;\nint b = 2;\nint c = 3;\nint d = 4;", doc.text());

        edits.redo(doc);
        assertTrue(doc.text().startsWith("// int a"));
        assertTrue(doc.text().endsWith("// int d = 4;"));
    }

    @Test
    void movesOnlyMacroDoesNotGoToHistory() {
        Macro moves = new Macro(0, "moves", List.of(MacroStep.of(MacroAction.LINE_END)));

        MacroCommand command = macros.play(doc, 0, moves, 1);

        assertEquals(10, command.caretAfterExecute());
        assertFalse(edits.history(doc).canUndo());
    }

    @Test
    void deleteAndWordMovesStayInsideText() {
        Macro macro = new Macro(0, "m", List.of(
                MacroStep.of(MacroAction.DOC_END),
                MacroStep.of(MacroAction.DELETE_FORWARD, 5),
                MacroStep.of(MacroAction.WORD_LEFT, 4),
                MacroStep.of(MacroAction.DELETE_BACKWARD, 100)));

        macros.play(doc, 0, macro, 1);

        assertEquals("d = 4;", doc.text());
    }

    @Test
    void upKeepsColumnWhenPossible() {
        Macro macro = new Macro(0, "m", List.of(
                MacroStep.of(MacroAction.MOVE_UP, 2),
                MacroStep.text("X")));

        macros.play(doc, 27, macro, 1);

        assertEquals("int aX = 1;", doc.text().substring(0, 11));
    }

    @Test
    void recordingMergesSimilarSteps() {
        macros.startRecording();
        macros.record(MacroStep.text("a"));
        macros.record(MacroStep.text("b"));
        macros.record(MacroStep.of(MacroAction.MOVE_DOWN));
        macros.record(MacroStep.of(MacroAction.MOVE_DOWN));
        macros.record(MacroStep.of(MacroAction.LINE_START));
        Macro macro = macros.stopRecording();

        assertEquals(List.of(MacroStep.text("ab"), MacroStep.of(MacroAction.MOVE_DOWN, 2),
                MacroStep.of(MacroAction.LINE_START)), macro.steps());
        assertSame(macro, macros.last());
    }

    @Test
    void stepsAreIgnoredWhenNotRecording() {
        macros.record(MacroStep.text("a"));
        macros.startRecording();

        assertNull(macros.stopRecording());
    }

    @Test
    void savesAndLoadsMacro() {
        macros.save("comment", commentLine.steps());

        List<Macro> loaded = macros.list();

        assertEquals(1, loaded.size());
        assertEquals("comment", loaded.get(0).name());
        assertEquals(commentLine.steps(), loaded.get(0).steps());
    }

    @Test
    void savingWithSameNameReplacesMacro() throws SQLException {
        macros.save("m", commentLine.steps());
        macros.save("m", List.of(MacroStep.text("x")));

        List<Macro> loaded = macros.list();

        assertEquals(1, loaded.size());
        assertEquals(List.of(MacroStep.text("x")), loaded.get(0).steps());
        assertEquals(1, countSteps());
    }

    @Test
    void deleteRemovesStepsToo() throws SQLException {
        Macro saved = macros.save("comment", commentLine.steps());

        macros.delete(saved);

        assertTrue(macros.list().isEmpty());
        assertEquals(0, countSteps());
        assertFalse(macros.exists("comment"));
    }

    @Test
    void rejectsWrongRepeatCount() {
        assertThrows(IllegalArgumentException.class, () -> macros.play(doc, 0, commentLine, 0));
        assertThrows(IllegalArgumentException.class, () -> macros.play(doc, 0, commentLine, MacroService.MAX_TIMES + 1));
    }

    private int countSteps() throws SQLException {
        try (Statement st = storage.db().connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM MacroSteps")) {
            return rs.getInt(1);
        }
    }
}
