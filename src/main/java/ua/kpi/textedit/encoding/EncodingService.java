package ua.kpi.textedit.encoding;

import ua.kpi.textedit.core.IService;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

public class EncodingService implements IService {

    public static final String NAME = "encoding";
    public static final Charset FALLBACK = Charset.forName("windows-1252");

    private static final List<Charset> SUPPORTED = List.of(
            StandardCharsets.UTF_8,
            StandardCharsets.UTF_16LE,
            StandardCharsets.UTF_16BE,
            Charset.forName("windows-1251"),
            Charset.forName("KOI8-U"),
            Charset.forName("KOI8-R"),
            Charset.forName("IBM866"),
            Charset.forName("ISO-8859-5"),
            Charset.forName("windows-1252"),
            Charset.forName("ISO-8859-1"),
            Charset.forName("windows-1250"),
            Charset.forName("ISO-8859-2"));

    private final BomDetector bomDetector = new BomDetector();
    private final List<EncodingDetector> detectors = List.of(
            bomDetector,
            new Utf16Detector(),
            new Utf8Detector(),
            new CyrillicDetector());

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
    }

    public DetectionResult detect(byte[] sample) {
        for (EncodingDetector detector : detectors) {
            Optional<DetectionResult> result = detector.detect(sample);
            if (result.isPresent()) {
                return result.get();
            }
        }
        return new DetectionResult(FALLBACK, 0, "Fallback");
    }

    public DetectionResult forced(Charset charset, byte[] sample) {
        int bomLength = bomDetector.detect(sample)
                .filter(r -> r.charset().equals(charset))
                .map(DetectionResult::bomLength)
                .orElse(0);
        return new DetectionResult(charset, bomLength, "Manual");
    }

    public List<Charset> supported() {
        return SUPPORTED;
    }
}
