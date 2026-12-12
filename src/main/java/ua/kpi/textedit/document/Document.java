package ua.kpi.textedit.document;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;
import java.nio.charset.Charset;
import java.nio.file.Path;

public class Document {

    private final PlainDocument content = new PlainDocument();
    private final int number;
    private Path path;
    private Charset charset;
    private boolean bom;
    private LineEnding lineEnding;
    private boolean modified;
    private boolean hasDecodingErrors;
    private String detector = "";
    private boolean loading;

    Document(int number, Charset charset, LineEnding lineEnding) {
        this.number = number;
        this.charset = charset;
        this.lineEnding = lineEnding;
        content.putProperty(PlainDocument.tabSizeAttribute, 4);
        content.addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                modified = true;
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                modified = true;
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
    }

    void apply(LoadedFile file) {
        path = file.path();
        charset = file.charset();
        bom = file.bom();
        lineEnding = file.lineEnding();
        hasDecodingErrors = file.hasDecodingErrors();
        detector = file.detector();
        loading = true;
        try {
            setText(file.text());
        } finally {
            loading = false;
        }
        modified = false;
    }

    public boolean isLoading() {
        return loading;
    }

    private void setText(String text) {
        try {
            content.replace(0, content.getLength(), text, null);
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }

    public String text() {
        try {
            return content.getText(0, content.getLength());
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }

    public String title() {
        return path != null ? path.getFileName().toString() : "Без назви " + number;
    }

    public PlainDocument content() {
        return content;
    }

    public Path path() {
        return path;
    }

    void setPath(Path path) {
        this.path = path;
    }

    public Charset charset() {
        return charset;
    }

    void setCharset(Charset charset) {
        this.charset = charset;
    }

    public boolean hasBom() {
        return bom;
    }

    void setBom(boolean bom) {
        this.bom = bom;
    }

    public LineEnding lineEnding() {
        return lineEnding;
    }

    public boolean isModified() {
        return modified;
    }

    public void setModified(boolean modified) {
        this.modified = modified;
    }

    public boolean hasDecodingErrors() {
        return hasDecodingErrors;
    }

    public String detector() {
        return detector;
    }
}
