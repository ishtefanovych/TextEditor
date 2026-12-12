package ua.kpi.textedit.document;

import ua.kpi.textedit.encoding.DetectionResult;
import ua.kpi.textedit.encoding.EncodingService;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

public class LargeFileLoader extends FileLoader {

    private static final int SAMPLE_SIZE = 64 * 1024;
    private static final int BUFFER_SIZE = 64 * 1024;

    public LargeFileLoader(EncodingService encodings) {
        super(encodings);
    }

    @Override
    protected byte[] readSample(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return in.readNBytes(SAMPLE_SIZE);
        }
    }

    @Override
    protected String readText(Path path, DetectionResult detection) throws IOException {
        StringBuilder text = new StringBuilder((int) Files.size(path));
        try (InputStream in = Files.newInputStream(path)) {
            in.skipNBytes(detection.bomLength());
            Reader reader = new InputStreamReader(in, decoder(detection.charset()));
            char[] buffer = new char[BUFFER_SIZE];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                text.append(buffer, 0, read);
            }
        }
        return text.toString();
    }
}
