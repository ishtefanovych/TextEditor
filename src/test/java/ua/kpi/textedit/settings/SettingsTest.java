package ua.kpi.textedit.settings;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.editing.Indentation;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.macro.Macro;
import ua.kpi.textedit.macro.MacroAction;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.macro.MacroStep;
import ua.kpi.textedit.storage.StorageService;

import javax.swing.text.BadLocationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {

    @TempDir
    Path dir;

    private StorageService storage;
    private EventBus bus;

    @BeforeEach
    void setUp() {
        bus = new EventBus();
        storage = new StorageService(dir.resolve("test.db"));
        storage.start();
    }

    @AfterEach
    void tearDown() {
        storage.stop();
    }

    @Test
    void defaultsAreUsedWhenNothingSaved() {
        SettingsService settings = new SettingsService(storage, bus);
        settings.start();

        assertEquals(14, settings.fontSize());
        assertEquals(50, settings.pageLines());
        assertTrue(settings.highlight());
    }

    @Test
    void savedValuesSurviveRestart() {
        SettingsService settings = new SettingsService(storage, bus);
        settings.start();
        settings.set(SettingsService.FONT_SIZE, 18);
        settings.set(SettingsService.HIGHLIGHT, false);
        settings.set(SettingsService.FONT_SIZE, 20);

        SettingsService again = new SettingsService(storage, bus);
        again.start();

        assertEquals(20, again.fontSize());
        assertFalse(again.highlight());
    }

    @Test
    void wrongValuesFallBackToDefaults() {
        SettingsService settings = new SettingsService(storage, bus);
        settings.start();
        settings.set(SettingsService.FONT_SIZE, "abc");
        settings.set(SettingsService.PAGE_LINES, 5);

        assertEquals(14, settings.fontSize());
        assertEquals(50, settings.pageLines());
    }

    @Test
    void recentFilesAreOrderedAndLimited() throws IOException, InterruptedException {
        RecentFilesService recent = new RecentFilesService(storage, bus);
        recent.start();
        DocumentService documents = new DocumentService(new EncodingService(), bus);
        for (int i = 0; i < 12; i++) {
            Path file = dir.resolve("f" + i + ".txt");
            Files.writeString(file, "x");
            documents.open(file, null);
            Thread.sleep(3);
        }

        List<Path> list = recent.list();

        assertEquals(RecentFilesService.LIMIT, list.size());
        assertEquals("f11.txt", list.get(0).getFileName().toString());

        recent.remove(list.get(0));
        assertEquals("f10.txt", recent.list().get(0).getFileName().toString());

        recent.clear();
        assertTrue(recent.list().isEmpty());
    }

    @Test
    void newLineKeepsIndentAndAddsAfterBrace() {
        assertEquals("\n    ", Indentation.newLine("    int a = 1;"));
        assertEquals("\n\t\t", Indentation.newLine("\tif (x) {"));
        assertEquals("\n        ", Indentation.newLine("    if (x) {  "));
        assertEquals("\n\t", Indentation.newLine("class A {"));
        assertEquals("\n", Indentation.newLine("text"));
    }

    @Test
    void macroNewLineUsesIndent() throws BadLocationException {
        EditService edits = new EditService(bus);
        edits.start();
        MacroService macros = new MacroService(storage, edits, bus);
        Document doc = new DocumentService(new EncodingService(), bus).create();
        edits.attach(doc);
        doc.content().insertString(0, "    a", null);
        Macro macro = new Macro(0, "nl", List.of(MacroStep.of(MacroAction.NEW_LINE), MacroStep.text("b")));

        macros.play(doc, 5, macro, 1);

        assertEquals("    a\n    b", doc.text());
    }
}
