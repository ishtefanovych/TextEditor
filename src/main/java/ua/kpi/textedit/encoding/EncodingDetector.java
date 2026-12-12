package ua.kpi.textedit.encoding;

import java.util.Optional;

public interface EncodingDetector {

    Optional<DetectionResult> detect(byte[] sample);
}
