package ua.kpi.textedit.snippet;

import ua.kpi.textedit.storage.StorageService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SnippetRepository {

    private final StorageService storage;

    public SnippetRepository(StorageService storage) {
        this.storage = storage;
    }

    public List<Snippet> findAll() throws SQLException {
        List<Snippet> snippets = new ArrayList<>();
        try (Statement st = connection().createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, abbreviation, template, description, language FROM Snippets ORDER BY abbreviation")) {
            while (rs.next()) {
                snippets.add(new Snippet(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getString(5)));
            }
        }
        return snippets;
    }

    public Snippet save(Snippet snippet) throws SQLException {
        if (snippet.id() > 0) {
            try (PreparedStatement st = connection().prepareStatement(
                    "UPDATE Snippets SET abbreviation = ?, template = ?, description = ?, language = ? WHERE id = ?")) {
                fill(st, snippet);
                st.setLong(5, snippet.id());
                st.executeUpdate();
            }
            return snippet;
        }
        try (PreparedStatement st = connection().prepareStatement(
                "INSERT INTO Snippets(abbreviation, template, description, language) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            fill(st, snippet);
            st.executeUpdate();
            try (ResultSet keys = st.getGeneratedKeys()) {
                keys.next();
                return new Snippet(keys.getLong(1), snippet.abbreviation(), snippet.template(),
                        snippet.description(), snippet.language());
            }
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement st = connection().prepareStatement("DELETE FROM Snippets WHERE id = ?")) {
            st.setLong(1, id);
            st.executeUpdate();
        }
    }

    private void fill(PreparedStatement st, Snippet snippet) throws SQLException {
        st.setString(1, snippet.abbreviation());
        st.setString(2, snippet.template());
        st.setString(3, snippet.description());
        st.setString(4, snippet.language());
    }

    private Connection connection() {
        return storage.db().connection();
    }
}
