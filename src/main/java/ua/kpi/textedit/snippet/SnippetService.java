package ua.kpi.textedit.snippet;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.storage.StorageException;
import ua.kpi.textedit.storage.StorageService;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class SnippetService implements IService {

    public static final String NAME = "snippet";

    private static final Pattern ABBREVIATION = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*");

    private final SnippetRepository repository;
    private final SnippetExpander expander = new SnippetExpander();
    private List<Snippet> cache = List.of();

    public SnippetService(StorageService storage) {
        this.repository = new SnippetRepository(storage);
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
        reload();
    }

    @Override
    public void stop() {
        cache = List.of();
    }

    public List<Snippet> list() {
        return cache;
    }

    public Optional<Snippet> find(String abbreviation) {
        return cache.stream().filter(s -> s.abbreviation().equals(abbreviation)).findFirst();
    }

    public Snippet save(Snippet snippet) {
        String abbreviation = snippet.abbreviation() == null ? "" : snippet.abbreviation().trim();
        if (!ABBREVIATION.matcher(abbreviation).matches()) {
            throw new IllegalArgumentException("Скорочення має складатися з літер, цифр і _ та починатися з літери");
        }
        if (snippet.template() == null || snippet.template().isEmpty()) {
            throw new IllegalArgumentException("Шаблон не може бути порожнім");
        }
        Optional<Snippet> existing = find(abbreviation);
        if (existing.isPresent() && existing.get().id() != snippet.id()) {
            throw new IllegalArgumentException("Сніпет «" + abbreviation + "» вже існує");
        }
        try {
            Snippet saved = repository.save(new Snippet(snippet.id(), abbreviation, snippet.template(),
                    snippet.description() == null ? "" : snippet.description().trim(), snippet.language()));
            reload();
            return saved;
        } catch (SQLException e) {
            throw new StorageException("Не вдалося зберегти сніпет", e);
        }
    }

    public void delete(Snippet snippet) {
        try {
            repository.delete(snippet.id());
            reload();
        } catch (SQLException e) {
            throw new StorageException("Не вдалося видалити сніпет", e);
        }
    }

    public SnippetExpander.Expansion expand(Snippet snippet, String indent, String fileName) {
        return expander.expand(snippet.template(), indent, fileName);
    }

    private void reload() {
        try {
            cache = List.copyOf(repository.findAll());
        } catch (SQLException e) {
            throw new StorageException("Не вдалося завантажити сніпети", e);
        }
    }
}
