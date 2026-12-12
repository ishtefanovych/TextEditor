package ua.kpi.textedit.document;

import ua.kpi.textedit.encoding.DetectionResult;
import ua.kpi.textedit.encoding.EncodingService;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

public abstract class FileLoader {

    public static final long MAX_SIZE = 200L * 1024 * 1024;

    private final EncodingService encodings;

    protected FileLoader(EncodingService encodings) {
        this.encodings = encodings;
    }

    public final LoadedFile load(Path path, Charset forcedCharset) throws IOException {
        checkFile(path);
        byte[] sample = readSample(path);
        DetectionResult detection = forcedCharset == null
                ? encodings.detect(sample)
                : encodings.forced(forcedCharset, sample);
        String raw = readText(path, detection);
        LineEnding lineEnding = LineEnding.detect(raw);
        String text = LineEnding.normalize(raw);
        return new LoadedFile(path, text, detection.charset(), detection.hasBom(), lineEnding,
                text.indexOf('�') >= 0, detection.detector());
    }

    protected void checkFile(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new NoSuchFileException(path.toString(), null, "Файл не знайдено");
        }
        if (!Files.isReadable(path)) {
            throw new IOException("Немає доступу до файлу " + path);
        }
        if (Files.size(path) > MAX_SIZE) {
            throw new IOException("Файл завеликий (понад " + MAX_SIZE / 1024 / 1024 + " МБ)");
        }
    }

    protected abstract byte[] readSample(Path path) throws IOException;

    protected abstract String readText(Path path, DetectionResult detection) throws IOException;

    protected static CharsetDecoder decoder(Charset charset) {
        return charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
    }
}
