package ua.kpi.textedit.document;

import ua.kpi.textedit.encoding.BomDetector;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class FileSaver {

    public void save(Document document, Path target) throws IOException {
        String text = document.text();
        Charset charset = document.charset();
        int bad = firstUnmappable(text, charset);
        if (bad >= 0) {
            throw new UnmappableTextException(charset, bad);
        }
        byte[] bom = document.hasBom() ? BomDetector.bomFor(charset) : new byte[0];
        byte[] body = document.lineEnding().apply(text).getBytes(charset);
        writeAtomically(target, bom, body);
    }

    public static int firstUnmappable(String text, Charset charset) {
        CharsetEncoder encoder = charset.newEncoder();
        if (encoder.canEncode(text)) {
            return -1;
        }
        int i = 0;
        while (i < text.length()) {
            int length = Character.charCount(text.codePointAt(i));
            if (!encoder.canEncode(text.substring(i, i + length))) {
                return i;
            }
            i += length;
        }
        return -1;
    }

    private void writeAtomically(Path target, byte[] bom, byte[] body) throws IOException {
        Path dir = target.toAbsolutePath().getParent();
        Path temp = Files.createTempFile(dir, ".textedit-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(temp)) {
                out.write(bom);
                out.write(body);
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
