package ua.kpi.textedit.encoding;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EncodingCorpusTest {

    private static final Path CORPUS = Path.of("test-data", "encodings");

    @Test
    void detectsAtLeastNinetyPercentOfCorpus() throws IOException {
        EncodingService service = new EncodingService();
        List<Path> files;
        try (Stream<Path> list = Files.list(CORPUS)) {
            files = list.filter(p -> p.toString().endsWith(".txt")).sorted().toList();
        }
        assertEquals(30, files.size());

        List<String> rows = new ArrayList<>();
        rows.add("| Файл | Очікуване кодування | Визначене | Детектор | Результат |");
        rows.add("|---|---|---|---|---|");
        int correct = 0;
        for (Path file : files) {
            String[] parts = file.getFileName().toString().split("\\.");
            String label = parts[1];
            Charset expected = Charset.forName(label.equals("utf-8-bom") ? "UTF-8" : label);
            boolean expectedBom = label.equals("utf-8-bom") || label.equals("utf-16le");
            DetectionResult result = service.detect(Files.readAllBytes(file));
            boolean ok = result.charset().equals(expected) && result.hasBom() == expectedBom;
            if (ok) {
                correct++;
            }
            rows.add("| " + file.getFileName() + " | " + expected.name() + (expectedBom ? " + BOM" : "")
                    + " | " + result.charset().name() + (result.hasBom() ? " + BOM" : "")
                    + " | " + result.detector() + " | " + (ok ? "так" : "НІ") + " |");
        }
        double accuracy = 100.0 * correct / files.size();
        rows.add("");
        rows.add("Правильно визначено: " + correct + " з " + files.size() + " (" + String.format("%.1f", accuracy) + " %)");

        Path report = Path.of("target", "nfr", "encoding-detection.md");
        Files.createDirectories(report.getParent());
        Files.write(report, rows);
        rows.forEach(System.out::println);

        assertTrue(accuracy >= 90.0, "Точність " + accuracy + " % нижча за 90 %");
    }
}
