package ua.kpi.textedit.ui;

import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.document.DocumentService;
import ua.kpi.textedit.document.LoadedFile;
import ua.kpi.textedit.document.UnmappableTextException;
import ua.kpi.textedit.settings.SettingsService;
import ua.kpi.textedit.storage.StorageException;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Cursor;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

public class FileActions {

    private final MainWindow window;
    private final DocumentService documents;
    private final SettingsService settings;

    public FileActions(MainWindow window, DocumentService documents, SettingsService settings) {
        this.window = window;
        this.documents = documents;
        this.settings = settings;
    }

    private JFileChooser chooser() {
        String last = settings.getString(SettingsService.LAST_DIRECTORY, null);
        JFileChooser chooser = new JFileChooser(last != null ? new File(last) : null);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("Java (*.java)", "java"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter(
                "Текстові файли (*.txt, *.md, *.log, *.csv, *.xml, *.json)", "txt", "md", "log", "csv", "xml", "json"));
        chooser.setFileFilter(chooser.getAcceptAllFileFilter());
        return chooser;
    }

    private void rememberDirectory(JFileChooser chooser) {
        try {
            settings.set(SettingsService.LAST_DIRECTORY, chooser.getCurrentDirectory().getAbsolutePath());
        } catch (StorageException ignored) {
        }
    }

    public void newDocument() {
        window.addTab(documents.create());
    }

    public void open() {
        JFileChooser chooser = chooser();
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(window) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        rememberDirectory(chooser);
        List<Path> paths = new ArrayList<>();
        for (File file : chooser.getSelectedFiles()) {
            paths.add(file.toPath());
        }
        openAll(paths, paths.size() - 1);
    }

    public void openPath(Path path) {
        Optional<Document> existing = documents.findByPath(path);
        if (existing.isPresent()) {
            window.selectTab(existing.get());
            return;
        }
        window.statusBar().setMessage("Відкриття " + path.getFileName() + "...");
        window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Document, Void>() {
            @Override
            protected Document doInBackground() throws IOException {
                return documents.open(path, null);
            }

            @Override
            protected void done() {
                window.setCursor(Cursor.getDefaultCursor());
                try {
                    Document document = get();
                    window.addTab(document);
                    if (document.hasDecodingErrors()) {
                        window.statusBar().setMessage("Увага: частину символів не вдалося прочитати в кодуванні "
                                + document.charset().name());
                    }
                } catch (InterruptedException | ExecutionException e) {
                    window.statusBar().setMessage(" ");
                    window.showError("Не вдалося відкрити файл " + path.getFileName(), cause(e));
                }
            }
        }.execute();
    }

    public void openAll(List<Path> paths, int activeIndex) {
        if (paths.size() == 1) {
            openPath(paths.get(0));
            return;
        }
        window.statusBar().setMessage("Відкриття файлів: " + paths.size() + "...");
        window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        List<String> failed = new ArrayList<>();
        new SwingWorker<List<Document>, Void>() {
            @Override
            protected List<Document> doInBackground() {
                List<Document> opened = new ArrayList<>();
                for (Path path : paths) {
                    try {
                        Optional<Document> existing = documents.findByPath(path);
                        opened.add(existing.isPresent() ? existing.get() : documents.open(path, null));
                    } catch (IOException e) {
                        failed.add(path.getFileName() + " (" + e.getMessage() + ")");
                        opened.add(null);
                    }
                }
                return opened;
            }

            @Override
            protected void done() {
                window.setCursor(Cursor.getDefaultCursor());
                try {
                    List<Document> opened = get();
                    Document active = null;
                    for (int i = 0; i < opened.size(); i++) {
                        Document document = opened.get(i);
                        if (document == null) {
                            continue;
                        }
                        if (window.hasTab(document)) {
                            window.selectTab(document);
                        } else {
                            window.addTab(document);
                        }
                        if (i == activeIndex) {
                            active = document;
                        }
                    }
                    if (active != null) {
                        window.selectTab(active);
                    }
                    if (window.editorTabs().isEmpty()) {
                        newDocument();
                    }
                    window.statusBar().setMessage("Відкрито файлів: " + (opened.size() - failed.size()));
                    if (!failed.isEmpty()) {
                        JOptionPane.showMessageDialog(window, "Не вдалося відкрити:\n" + String.join("\n", failed),
                                "Відкриття файлів", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (InterruptedException | ExecutionException e) {
                    window.showError("Не вдалося відкрити файли", cause(e));
                }
            }
        }.execute();
    }

    public boolean save(EditorTab tab) {
        if (tab == null) {
            return false;
        }
        Document document = tab.document();
        if (document.path() == null) {
            return saveAs(tab);
        }
        return saveTo(tab, document.path());
    }

    public boolean saveAs(EditorTab tab) {
        if (tab == null) {
            return false;
        }
        Document document = tab.document();
        JFileChooser chooser = chooser();
        chooser.setSelectedFile(document.path() != null ? document.path().toFile() : new File(document.title() + ".txt"));
        if (chooser.showSaveDialog(window) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        rememberDirectory(chooser);
        Path target = chooser.getSelectedFile().toPath();
        if (Files.exists(target) && !target.toAbsolutePath().equals(document.path())) {
            int answer = JOptionPane.showConfirmDialog(window,
                    "Файл «" + target.getFileName() + "» вже існує. Замінити його?",
                    "Зберегти як", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return false;
            }
        }
        return saveTo(tab, target);
    }

    private boolean saveTo(EditorTab tab, Path target) {
        Document document = tab.document();
        try {
            documents.saveAs(document, target);
            window.statusBar().setMessage("Збережено: " + target.getFileName());
            return true;
        } catch (UnmappableTextException e) {
            int answer = JOptionPane.showConfirmDialog(window,
                    e.getMessage() + " (рядок " + tab.lineOfOffset(e.offset()) + ").\nЗберегти файл у UTF-8?",
                    "Збереження", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return false;
            }
            convertTo(tab, StandardCharsets.UTF_8);
            return saveTo(tab, target);
        } catch (IOException e) {
            window.showError("Не вдалося зберегти файл " + target.getFileName(), e);
            return false;
        }
    }

    public boolean close(EditorTab tab) {
        if (tab == null || !confirmClose(tab)) {
            return false;
        }
        documents.close(tab.document());
        window.removeTab(tab);
        return true;
    }

    public boolean closeAll() {
        for (EditorTab tab : window.editorTabs()) {
            if (!close(tab)) {
                return false;
            }
        }
        return true;
    }

    private boolean confirmClose(EditorTab tab) {
        if (!tab.document().isModified()) {
            return true;
        }
        window.selectTab(tab.document());
        Object[] options = {"Зберегти", "Не зберігати", "Скасувати"};
        int answer = JOptionPane.showOptionDialog(window,
                "Зберегти зміни у «" + tab.document().title() + "»?",
                "TextEdit", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);
        if (answer == 0) {
            return save(tab);
        }
        return answer == 1;
    }

    public void reopenIn(EditorTab tab, Charset charset) {
        if (tab == null || tab.document().path() == null) {
            return;
        }
        Document document = tab.document();
        if (document.isModified()) {
            int answer = JOptionPane.showConfirmDialog(window,
                    "Незбережені зміни буде втрачено. Продовжити?",
                    "Перевідкрити", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        new SwingWorker<LoadedFile, Void>() {
            @Override
            protected LoadedFile doInBackground() throws IOException {
                return documents.read(document.path(), charset);
            }

            @Override
            protected void done() {
                try {
                    documents.reload(document, get());
                    tab.textArea().setCaretPosition(0);
                    window.statusBar().setMessage("Перевідкрито в кодуванні " + charset.name());
                } catch (InterruptedException | ExecutionException e) {
                    window.showError("Не вдалося перевідкрити файл", cause(e));
                }
            }
        }.execute();
    }

    public void convertTo(EditorTab tab, Charset charset) {
        if (tab == null) {
            return;
        }
        try {
            documents.changeEncoding(tab.document(), charset);
        } catch (UnmappableTextException e) {
            JOptionPane.showMessageDialog(window,
                    e.getMessage() + " (рядок " + tab.lineOfOffset(e.offset()) + ").",
                    "Кодування", JOptionPane.WARNING_MESSAGE);
        }
    }

    public void setBom(EditorTab tab, boolean bom) {
        if (tab != null) {
            documents.setBom(tab.document(), bom);
        }
    }

    private static Throwable cause(Exception e) {
        return e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
    }
}
