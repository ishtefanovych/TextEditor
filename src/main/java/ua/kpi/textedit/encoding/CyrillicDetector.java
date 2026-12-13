package ua.kpi.textedit.encoding;

import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CyrillicDetector implements EncodingDetector {

    private static final List<Charset> CANDIDATES = List.of(
            Charset.forName("windows-1251"),
            Charset.forName("KOI8-U"),
            Charset.forName("IBM866"),
            Charset.forName("ISO-8859-5"));

    private static final double MIN_SCORE = 2.0;

    private static final Map<Character, Double> WEIGHTS = new HashMap<>();

    static {
        String letters = "оанеиітрвслкудмпязьгбчцйхжшюїщєфґыэёъ";
        double[] weights = {9.3, 8.0, 6.5, 6.2, 5.8, 5.1, 5.4, 4.6, 4.5, 4.4, 4.2, 3.5, 3.1, 3.0, 3.0,
                2.8, 2.1, 2.0, 1.7, 1.6, 1.6, 1.3, 1.0, 1.0, 1.0, 0.8, 0.8, 0.6, 0.6, 0.4, 0.4, 0.3, 0.1,
                1.9, 0.3, 0.1, 0.1};
        for (int i = 0; i < letters.length(); i++) {
            WEIGHTS.put(letters.charAt(i), weights[i]);
        }
    }

    @Override
    public Optional<DetectionResult> detect(byte[] sample) {
        if (Utf8Detector.isAscii(sample) || groupedHighBytes(sample) < 0.5) {
            return Optional.empty();
        }
        Charset best = null;
        double bestScore = MIN_SCORE;
        for (Charset charset : CANDIDATES) {
            double score = score(sample, charset);
            if (score > bestScore) {
                bestScore = score;
                best = charset;
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        return Optional.of(new DetectionResult(best, 0, "Cyrillic"));
    }

    private double groupedHighBytes(byte[] sample) {
        int high = 0;
        int grouped = 0;
        for (int i = 0; i < sample.length; i++) {
            if (sample[i] >= 0) {
                continue;
            }
            high++;
            boolean left = i > 0 && sample[i - 1] < 0;
            boolean right = i + 1 < sample.length && sample[i + 1] < 0;
            if (left || right) {
                grouped++;
            }
        }
        return (double) grouped / high;
    }

    double score(byte[] sample, Charset charset) {
        String text = new String(sample, charset);
        double total = 0;
        int count = 0;
        for (int i = 0; i < sample.length && i < text.length(); i++) {
            if (sample[i] >= 0) {
                continue;
            }
            total += weight(text.charAt(i));
            count++;
        }
        return count == 0 ? 0 : total / count;
    }

    private double weight(char c) {
        Double weight = WEIGHTS.get(c);
        if (weight != null) {
            return weight;
        }
        if (Character.isUpperCase(c) && Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CYRILLIC) {
            return 0.5;
        }
        if (c == '�' || Character.isISOControl(c) || (c >= '─' && c <= '▟')) {
            return -5;
        }
        return 0;
    }
}
