package ua.kpi.textedit.document;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.core.event.EventBus;
import ua.kpi.textedit.encoding.BomDetector;
import ua.kpi.textedit.encoding.EncodingService;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class DocumentService implements IService {

    public static final String NAME = "document";
    public static final long LARGE_FILE_SIZE = 4L * 1024 * 1024;

    private final EncodingService encodings;
    private final EventBus bus;
    private final FileSaver saver = new FileSaver();
    private final List<Document> documents = new CopyOnWriteArrayList<>();
    private final AtomicInteger untitledCounter = new AtomicInteger();

    public DocumentService(EncodingService encodings, EventBus bus) {
        this.encodings = encodings;
        this.bus = bus;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
        documents.clear();
    }

    public Document create() {
        Document document = new Document(untitledCounter.incrementAndGet(), StandardCharsets.UTF_8,
                LineEnding.systemDefault());
        documents.add(document);
        return document;
    }

    public LoadedFile read(Path path, Charset forcedCharset) throws IOException {
        FileLoader loader = Files.size(path) > LARGE_FILE_SIZE
                ? new LargeFileLoader(encodings)
                : new SmallFileLoader(encodings);
        return loader.load(path, forcedCharset);
    }

    public Document open(Path path, Charset forcedCharset) throws IOException {
        long start = System.nanoTime();
        LoadedFile file = read(path.toAbsolutePath().normalize(), forcedCharset);
        Document document = new Document(0, file.charset(), file.lineEnding());
        document.apply(file);
        documents.add(document);
        long millis = (System.nanoTime() - start) / 1_000_000;
        bus.publish(new DocumentEvents.Opened(document, millis));
        return document;
    }

    public void reload(Document document, LoadedFile file) {
        document.apply(file);
        bus.publish(new DocumentEvents.EncodingChanged(document));
    }

    public void changeEncoding(Document document, Charset charset) throws UnmappableTextException {
        int bad = FileSaver.firstUnmappable(document.text(), charset);
        if (bad >= 0) {
            throw new UnmappableTextException(charset, bad);
        }
        document.setCharset(charset);
        if (!BomDetector.supportsBom(charset)) {
            document.setBom(false);
        }
        document.setModified(true);
        bus.publish(new DocumentEvents.EncodingChanged(document));
    }

    public void setBom(Document document, boolean bom) {
        if (bom && !BomDetector.supportsBom(document.charset())) {
            return;
        }
        if (document.hasBom() != bom) {
            document.setBom(bom);
            document.setModified(true);
            bus.publish(new DocumentEvents.EncodingChanged(document));
        }
    }

    public void save(Document document) throws IOException {
        if (document.path() == null) {
            throw new IllegalStateException("Документ ще не має шляху");
        }
        saveAs(document, document.path());
    }

    public void saveAs(Document document, Path path) throws IOException {
        Path target = path.toAbsolutePath().normalize();
        saver.save(document, target);
        document.setPath(target);
        document.setModified(false);
        bus.publish(new DocumentEvents.Saved(document));
    }

    public void close(Document document) {
        documents.remove(document);
        bus.publish(new DocumentEvents.Closed(document));
    }

    public Optional<Document> findByPath(Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        return documents.stream()
                .filter(d -> normalized.equals(d.path()))
                .findFirst();
    }

    public List<Document> documents() {
        return List.copyOf(documents);
    }
}
