package ua.kpi.textedit.encoding;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class EncodingServiceTest {

    private static final String UKRAINIAN =
            "Текстовий редактор повинен розпізнавати кодування файлу, відкривати його без втрати "
                    + "символів і зберігати зміни. Користувач може змінити кодування вручну.";
    private static final String RUSSIAN =
            "Это простой текст на русском языке, который нужно правильно открыть в редакторе. "
                    + "Мы проверяем, что кодировка определяется без ошибок.";

    private final EncodingService service = new EncodingService();

    @Test
    void asciiIsUtf8() {
        DetectionResult result = service.detect("public class Main {}".getBytes(StandardCharsets.US_ASCII));

        assertEquals(StandardCharsets.UTF_8, result.charset());
        assertFalse(result.hasBom());
    }

    @Test
    void detectsUtf8WithoutBom() {
        DetectionResult result = service.detect(UKRAINIAN.getBytes(StandardCharsets.UTF_8));

        assertEquals(StandardCharsets.UTF_8, result.charset());
    }

    @Test
    void detectsUtf8WithCutLastCharacter() {
        byte[] full = UKRAINIAN.getBytes(StandardCharsets.UTF_8);
        byte[] cut = java.util.Arrays.copyOf(full, full.length - 1);

        assertEquals(StandardCharsets.UTF_8, service.detect(cut).charset());
    }

    @Test
    void detectsBom() {
        byte[] text = UKRAINIAN.getBytes(StandardCharsets.UTF_8);
        byte[] withBom = new byte[text.length + 3];
        System.arraycopy(BomDetector.bomFor(StandardCharsets.UTF_8), 0, withBom, 0, 3);
        System.arraycopy(text, 0, withBom, 3, text.length);

        DetectionResult result = service.detect(withBom);

        assertEquals(StandardCharsets.UTF_8, result.charset());
        assertEquals(3, result.bomLength());
    }

    @Test
    void detectsUtf16WithoutBom() {
        assertEquals(StandardCharsets.UTF_16LE, service.detect(UKRAINIAN.getBytes(StandardCharsets.UTF_16LE)).charset());
        assertEquals(StandardCharsets.UTF_16BE, service.detect("Hello, world!".getBytes(StandardCharsets.UTF_16BE)).charset());
    }

    @ParameterizedTest
    @ValueSource(strings = {"windows-1251", "KOI8-U", "IBM866", "ISO-8859-5"})
    void detectsUkrainianInCyrillicEncodings(String name) {
        Charset charset = Charset.forName(name);

        assertEquals(charset, service.detect(UKRAINIAN.getBytes(charset)).charset());
    }

    @ParameterizedTest
    @ValueSource(strings = {"windows-1251", "IBM866", "ISO-8859-5"})
    void detectsRussianInCyrillicEncodings(String name) {
        Charset charset = Charset.forName(name);

        assertEquals(charset, service.detect(RUSSIAN.getBytes(charset)).charset());
    }

    @Test
    void westernTextFallsBack() {
        byte[] text = "The café on the corner serves a naïve but charming crème brûlée every Friday.".getBytes(Charset.forName("windows-1252"));

        assertEquals(EncodingService.FALLBACK, service.detect(text).charset());
    }

    @Test
    void forcedEncodingKeepsMatchingBom() {
        byte[] withBom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 'a'};

        assertEquals(3, service.forced(StandardCharsets.UTF_8, withBom).bomLength());
        assertEquals(0, service.forced(Charset.forName("windows-1251"), withBom).bomLength());
    }
}
