package ua.kpi.textedit.document;

import ua.kpi.textedit.encoding.DetectionResult;
import ua.kpi.textedit.encoding.EncodingService;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

public class SmallFileLoader extends FileLoader {

    private byte[] data;

    public SmallFileLoader(EncodingService encodings) {
        super(encodings);
    }

    @Override
    protected byte[] readSample(Path path) throws IOException {
        data = Files.readAllBytes(path);
        return data;
    }

    @Override
    protected String readText(Path path, DetectionResult detection) throws IOException {
        int offset = detection.bomLength();
        ByteBuffer bytes = ByteBuffer.wrap(data, offset, data.length - offset);
        return decoder(detection.charset()).decode(bytes).toString();
    }
}
