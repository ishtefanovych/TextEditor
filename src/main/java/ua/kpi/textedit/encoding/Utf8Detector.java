package ua.kpi.textedit.encoding;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class Utf8Detector implements EncodingDetector {

    @Override
    public Optional<DetectionResult> detect(byte[] sample) {
        if (isAscii(sample)) {
            return result("ASCII");
        }
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        CharBuffer out = CharBuffer.allocate(sample.length);
        CoderResult result = decoder.decode(ByteBuffer.wrap(sample), out, false);
        if (result.isError()) {
            return Optional.empty();
        }
        return result("UTF-8");
    }

    private Optional<DetectionResult> result(String detector) {
        return Optional.of(new DetectionResult(StandardCharsets.UTF_8, 0, detector));
    }

    static boolean isAscii(byte[] sample) {
        for (byte b : sample) {
            if (b < 0) {
                return false;
            }
        }
        return true;
    }
}
