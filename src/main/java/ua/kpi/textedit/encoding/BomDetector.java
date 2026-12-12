package ua.kpi.textedit.encoding;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class BomDetector implements EncodingDetector {

    private static final byte[] UTF8 = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final byte[] UTF16LE = {(byte) 0xFF, (byte) 0xFE};
    private static final byte[] UTF16BE = {(byte) 0xFE, (byte) 0xFF};

    @Override
    public Optional<DetectionResult> detect(byte[] sample) {
        if (startsWith(sample, UTF8)) {
            return result(StandardCharsets.UTF_8, UTF8.length);
        }
        if (startsWith(sample, UTF16LE)) {
            return result(StandardCharsets.UTF_16LE, UTF16LE.length);
        }
        if (startsWith(sample, UTF16BE)) {
            return result(StandardCharsets.UTF_16BE, UTF16BE.length);
        }
        return Optional.empty();
    }

    public static byte[] bomFor(Charset charset) {
        if (charset.equals(StandardCharsets.UTF_8)) {
            return UTF8.clone();
        }
        if (charset.equals(StandardCharsets.UTF_16LE)) {
            return UTF16LE.clone();
        }
        if (charset.equals(StandardCharsets.UTF_16BE)) {
            return UTF16BE.clone();
        }
        return new byte[0];
    }

    public static boolean supportsBom(Charset charset) {
        return bomFor(charset).length > 0;
    }

    private Optional<DetectionResult> result(Charset charset, int length) {
        return Optional.of(new DetectionResult(charset, length, "BOM"));
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
