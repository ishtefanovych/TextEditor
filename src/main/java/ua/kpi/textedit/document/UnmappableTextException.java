package ua.kpi.textedit.document;

import java.io.IOException;
import java.nio.charset.Charset;

public class UnmappableTextException extends IOException {

    private final Charset charset;
    private final int offset;

    public UnmappableTextException(Charset charset, int offset) {
        super("Текст містить символи, яких немає в кодуванні " + charset.name());
        this.charset = charset;
        this.offset = offset;
    }

    public Charset charset() {
        return charset;
    }

    public int offset() {
        return offset;
    }
}
