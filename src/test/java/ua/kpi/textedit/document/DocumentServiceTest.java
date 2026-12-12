package ua.kpi.textedit.document;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.encoding.EncodingService;

import javax.swing.text.BadLocationException;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentServiceTest {

    private static final String TEXT = "Перший рядок тексту українською мовою\nДругий рядок: кодування має зберегтися\n";
    private static final Charset CP1251 = Charset.forName("windows-1251");

    @TempDir
    Path dir;

    private DocumentService service;
    private final List<Object> events = new ArrayList<>();

    @BeforeEach
    void setUp() {
        EventBus bus = new EventBus();
        bus.subscribe(DocumentEvents.Opened.class, events::add);
        bus.subscribe(DocumentEvents.Saved.class, events::add);
        service = new DocumentService(new EncodingService(), bus);
    }

    private Path write(String name, byte[] data) throws IOException {
        Path file = dir.resolve(name);
        Files.write(file, data);
        return file;
    }

    @Test
    void opensFileAndDetectsEncoding() throws IOException {
        Path file = write("a.txt", TEXT.getBytes(CP1251));

        Document doc = service.open(file, null);

        assertEquals(CP1251, doc.charset());
        assertEquals(TEXT, doc.text());
        assertFalse(doc.isModified());
        assertEquals(1, events.size());
    }

    @Test
    void savesInOriginalEncodingAndLineEndings() throws IOException {
        byte[] original = TEXT.replace("\n", "\r\n").getBytes(CP1251);
        Path file = write("a.txt", original);
        Document doc = service.open(file, null);

        service.save(doc);

        assertArrayEquals(original, Files.readAllBytes(file));
        assertEquals(LineEnding.CRLF, doc.lineEnding());
    }

    @Test
    void keepsBomOnSave() throws IOException {
        byte[] body = TEXT.getBytes(StandardCharsets.UTF_8);
        byte[] withBom = new byte[body.length + 3];
        withBom[0] = (byte) 0xEF;
        withBom[1] = (byte) 0xBB;
        withBom[2] = (byte) 0xBF;
        System.arraycopy(body, 0, withBom, 3, body.length);
        Path file = write("bom.txt", withBom);
        Document doc = service.open(file, null);

        service.save(doc);

        assertTrue(doc.hasBom());
        assertEquals(TEXT, doc.text());
        assertArrayEquals(withBom, Files.readAllBytes(file));
    }

    @Test
    void editMarksDocumentModifiedAndSaveClearsIt() throws IOException, BadLocationException {
        Path file = write("a.txt", TEXT.getBytes(StandardCharsets.UTF_8));
        Document doc = service.open(file, null);

        doc.content().insertString(0, "Новий ", null);
        assertTrue(doc.isModified());

        service.save(doc);
        assertFalse(doc.isModified());
        assertEquals("Новий " + TEXT, Files.readString(file));
    }

    @Test
    void reopensInChosenEncoding() throws IOException {
        Path file = write("a.txt", TEXT.getBytes(CP1251));
        Document doc = service.open(file, StandardCharsets.UTF_8);
        assertTrue(doc.hasDecodingErrors());

        service.reload(doc, service.read(file, CP1251));

        assertEquals(TEXT, doc.text());
        assertFalse(doc.hasDecodingErrors());
    }

    @Test
    void refusesEncodingWithoutRequiredCharacters() throws BadLocationException {
        Document doc = service.create();
        doc.content().replace(0, 0, "Привіт €", null);

        assertThrows(UnmappableTextException.class, () -> service.changeEncoding(doc, Charset.forName("KOI8-U")));
        assertEquals(StandardCharsets.UTF_8, doc.charset());
    }

    @Test
    void changesEncodingAndSavesInIt() throws IOException, BadLocationException {
        Document doc = service.create();
        doc.content().insertString(0, TEXT, null);
        service.changeEncoding(doc, CP1251);
        Path file = dir.resolve("new.txt");

        service.saveAs(doc, file);

        assertEquals(LineEnding.systemDefault().apply(TEXT), new String(Files.readAllBytes(file), CP1251));
        assertEquals("new.txt", doc.title());
    }

    @Test
    void saveDoesNotTouchFileWhenTextIsUnmappable() throws IOException, BadLocationException {
        byte[] original = TEXT.getBytes(CP1251);
        Path file = write("a.txt", original);
        Document doc = service.open(file, null);
        doc.content().insertString(0, "😀", null);

        assertThrows(UnmappableTextException.class, () -> service.save(doc));
        assertArrayEquals(original, Files.readAllBytes(file));
    }

    @Test
    void largeAndSmallLoadersGiveSameResult() throws IOException {
        StringBuilder big = new StringBuilder();
        while (big.length() < DocumentService.LARGE_FILE_SIZE + 1000) {
            big.append(TEXT);
        }
        Path file = write("big.txt", big.toString().getBytes(CP1251));
        EncodingService encodings = new EncodingService();

        LoadedFile large = new LargeFileLoader(encodings).load(file, null);
        LoadedFile small = new SmallFileLoader(encodings).load(file, null);

        assertEquals(CP1251, large.charset());
        assertEquals(small.text(), large.text());
    }

    @Test
    void findsOpenDocumentByPath() throws IOException {
        Path file = write("a.txt", TEXT.getBytes(StandardCharsets.UTF_8));
        Document doc = service.open(file, null);

        assertSame(doc, service.findByPath(dir.resolve("./a.txt")).orElseThrow());
    }

    @Test
    void failsOnMissingFile() {
        assertThrows(NoSuchFileException.class, () -> service.open(dir.resolve("missing.txt"), null));
    }

    @Test
    void detectsLineEndings() {
        assertEquals(LineEnding.CRLF, LineEnding.detect("a\r\nb\r\nc\n"));
        assertEquals(LineEnding.LF, LineEnding.detect("a\nb\n"));
        assertEquals(LineEnding.CR, LineEnding.detect("a\rb\r"));
        assertEquals("a\nb\nc", LineEnding.normalize("a\r\nb\rc"));
        assertEquals(Arrays.asList("a", "b"), Arrays.asList(LineEnding.LF.apply("a\nb").split("\n")));
    }
}
