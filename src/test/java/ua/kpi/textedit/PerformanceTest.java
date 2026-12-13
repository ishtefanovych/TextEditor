package ua.kpi.textedit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.kpi.textedit.bookmark.BookmarkService;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.editing.SearchOptions;
import ua.kpi.textedit.encoding.EncodingService;
import ua.kpi.textedit.highlight.HighlightService;
import ua.kpi.textedit.highlight.StyleFactory;
import ua.kpi.textedit.storage.StorageService;

import javax.swing.text.BadLocationException;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PerformanceTest {

    private static final String JAVA_LINE = "    public static int value = 42; // коментар \"текст\" для перевірки\n";
    private static final int VISIBLE_LINES = 60;

    @TempDir
    Path dir;

    private final List<String> rows = new ArrayList<>();
    private StorageService storage;
    private EventBus bus;
    private DocumentService documents;
    private EditService edits;
    private BookmarkService bookmarks;
    private HighlightService highlight;

    @BeforeEach
    void setUp() {
        bus = new EventBus();
        storage = new StorageService(dir.resolve("perf.db"));
        storage.start();
        documents = new DocumentService(new EncodingService(), bus);
        edits = new EditService(bus);
        edits.start();
        bookmarks = new BookmarkService(storage, bus);
        bookmarks.start();
        highlight = new HighlightService(bus);
        highlight.start();
    }

    @AfterEach
    void tearDown() {
        storage.stop();
    }

    private Path bigFile(String name, Charset charset, int megabytes) throws IOException {
        byte[] line = JAVA_LINE.getBytes(charset);
        long copies = ((long) megabytes * 1024 * 1024 + line.length - 1) / line.length;
        Path file = dir.resolve(name);
        try (var out = new java.io.BufferedOutputStream(Files.newOutputStream(file))) {
            for (long i = 0; i < copies; i++) {
                out.write(line);
            }
        }
        return file;
    }

    private Document attachAll(Document document) {
        edits.attach(document);
        bookmarks.attach(document);
        highlight.attach(document);
        return document;
    }

    private void visibleTokens(Document document, int firstLine) {
        for (int line = firstLine; line < firstLine + VISIBLE_LINES; line++) {
            highlight.tokens(document, line);
        }
    }

    private static double avg(long[] values) {
        return Arrays.stream(values).average().orElse(0) / 1_000_000.0;
    }

    private static double max(long[] values) {
        return Arrays.stream(values).max().orElse(0) / 1_000_000.0;
    }

    private static double percentile(long[] values, double p) {
        long[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted[(int) Math.min(sorted.length - 1, Math.ceil(p * sorted.length) - 1)] / 1_000_000.0;
    }

    private void row(String requirement, String measured, String limit, boolean ok) {
        rows.add("| " + requirement + " | " + measured + " | " + limit + " | " + (ok ? "виконано" : "НЕ виконано") + " |");
    }

    @Test
    void measuresNonFunctionalRequirements() throws IOException, BadLocationException {
        rows.add("Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name")
                + ", процесорів: " + Runtime.getRuntime().availableProcessors()
                + ", пам'ять JVM: " + Runtime.getRuntime().maxMemory() / 1024 / 1024 + " МБ");
        rows.add("");
        rows.add("| Вимога | Результат | Межа | Висновок |");
        rows.add("|---|---|---|---|");

        Path utf8 = bigFile("big-utf8.java", StandardCharsets.UTF_8, 10);
        Path cp1251 = bigFile("big-cp1251.txt", Charset.forName("windows-1251"), 10);
        for (Path file : List.of(utf8, cp1251)) {
            documents.close(documents.open(file, null));
            long[] times = new long[5];
            Document last = null;
            for (int i = 0; i < times.length; i++) {
                long start = System.nanoTime();
                last = documents.open(file, null);
                times[i] = System.nanoTime() - start;
                documents.close(last);
            }
            String label = String.format("Відкриття файлу %.1f МБ (%s)", Files.size(file) / 1048576.0, last.charset().name());
            row(label, String.format("сер. %.0f мс, макс. %.0f мс", avg(times), max(times)), "≤ 2000 мс", max(times) <= 2000);
        }

        Document big = attachAll(documents.open(utf8, null));
        long start = System.nanoTime();
        visibleTokens(big, 0);
        double firstScreen = (System.nanoTime() - start) / 1_000_000.0;
        row("Підсвічування першого екрана (" + VISIBLE_LINES + " рядків) файлу 10 МБ",
                String.format("%.1f мс", firstScreen), "≤ 500 мс", firstScreen <= 500);
        int lastLine = big.content().getDefaultRootElement().getElementCount() - 1;
        start = System.nanoTime();
        visibleTokens(big, lastLine - VISIBLE_LINES + 1);
        double lastScreen = (System.nanoTime() - start) / 1_000_000.0;
        row("Перехід у кінець файлу 10 МБ (" + (lastLine + 1) + " рядків) з підсвічуванням",
                String.format("%.0f мс", lastScreen), "≤ 2000 мс", lastScreen <= 2000);

        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            text.append(JAVA_LINE);
        }
        Path medium = dir.resolve("Medium.java");
        Files.writeString(medium, text);
        Document doc = attachAll(documents.open(medium, null));
        bookmarks.toggle(doc, 100);
        bookmarks.toggle(doc, 4000);
        int line = 2500;
        int offset = doc.content().getDefaultRootElement().getElement(line).getStartOffset() + 10;
        long[] keystrokes = new long[1000];
        for (int i = 0; i < keystrokes.length; i++) {
            long t = System.nanoTime();
            doc.content().replace(offset + i, 0, "x", null);
            visibleTokens(doc, line - VISIBLE_LINES / 2);
            keystrokes[i] = System.nanoTime() - t;
        }
        row("Відгук на введення символу у файлі на 5000 рядків (1000 натискань, модель + підсвічування екрана)",
                String.format("сер. %.2f мс, 99%% ≤ %.2f мс, макс. %.1f мс", avg(keystrokes), percentile(keystrokes, 0.99), max(keystrokes)),
                "≤ 100 мс", max(keystrokes) <= 100);

        start = System.nanoTime();
        while (edits.history(doc).canUndo()) {
            edits.undo(doc);
        }
        double undoAll = (System.nanoTime() - start) / 1_000_000.0;
        row("Скасування всіх введених символів (" + keystrokes.length + " натискань, "
                        + "згруповано в історії до кількох команд)",
                String.format("%.1f мс, текст відновлено: %s", undoAll, doc.text().equals(text.toString()) ? "так" : "ні"),
                "-", doc.text().equals(text.toString()));

        start = System.nanoTime();
        int replaced = edits.replaceAll(doc, "value", "amount", SearchOptions.simple());
        double replaceAll = (System.nanoTime() - start) / 1_000_000.0;
        start = System.nanoTime();
        edits.undo(doc);
        double undoReplace = (System.nanoTime() - start) / 1_000_000.0;
        row("«Замінити все»: " + replaced + " замін і скасування однією дією",
                String.format("%.0f мс + %.0f мс", replaceAll, undoReplace), "-", doc.text().equals(text.toString()));

        int stylesBefore = StyleFactory.createdCount();
        visibleTokens(big, 1000);
        visibleTokens(doc, 0);
        row("Кількість об'єктів стилів (Flyweight) на " + (lastLine + 1 + 5000) + " рядків у двох документах",
                String.valueOf(StyleFactory.createdCount()), "не залежить від обсягу тексту",
                StyleFactory.createdCount() == stylesBefore);

        Path report = Path.of("target", "nfr", "performance.md");
        Files.createDirectories(report.getParent());
        Files.write(report, rows);
        rows.forEach(System.out::println);

        assertTrue(rows.stream().noneMatch(r -> r.contains("НЕ виконано")), "Деякі вимоги не виконано");
    }
}
