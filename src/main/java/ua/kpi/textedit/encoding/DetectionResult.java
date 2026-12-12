package ua.kpi.textedit.encoding;

import java.nio.charset.Charset;

public record DetectionResult(Charset charset, int bomLength, String detector) {

    public boolean hasBom() {
        return bomLength > 0;
    }
}
