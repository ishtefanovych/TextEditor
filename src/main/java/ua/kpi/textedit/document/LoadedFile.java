package ua.kpi.textedit.document;

import java.nio.charset.Charset;
import java.nio.file.Path;

public record LoadedFile(
        Path path,
        String text,
        Charset charset,
        boolean bom,
        LineEnding lineEnding,
        boolean hasDecodingErrors,
        String detector) {
}
