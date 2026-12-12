package ua.kpi.textedit.encoding;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class Utf16Detector implements EncodingDetector {

    @Override
    public Optional<DetectionResult> detect(byte[] sample) {
        int pairs = sample.length / 2;
        if (pairs < 4) {
            return Optional.empty();
        }
        if (looksLikeHighBytes(sample, 1) && countZeros(sample, 0) < pairs * 0.05) {
            return Optional.of(new DetectionResult(StandardCharsets.UTF_16LE, 0, "UTF-16"));
        }
        if (looksLikeHighBytes(sample, 0) && countZeros(sample, 1) < pairs * 0.05) {
            return Optional.of(new DetectionResult(StandardCharsets.UTF_16BE, 0, "UTF-16"));
        }
        return Optional.empty();
    }

    private boolean looksLikeHighBytes(byte[] sample, int offset) {
        int[] counts = new int[256];
        int pairs = 0;
        for (int i = offset; i < sample.length - 1 + offset; i += 2) {
            counts[sample[i] & 0xFF]++;
            pairs++;
        }
        int mostCommon = 0;
        for (int i = 1; i < 256; i++) {
            mostCommon = Math.max(mostCommon, counts[i]);
        }
        return counts[0] > 0 && counts[0] + mostCommon >= pairs * 0.9;
    }

    private int countZeros(byte[] sample, int offset) {
        int zeros = 0;
        for (int i = offset; i < sample.length - 1 + offset; i += 2) {
            if (sample[i] == 0) {
                zeros++;
            }
        }
        return zeros;
    }
}
