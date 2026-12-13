package ua.kpi.textedit.ui;

import ua.kpi.textedit.document.Document;
import ua.kpi.textedit.editing.EditService;
import ua.kpi.textedit.macro.MacroService;
import ua.kpi.textedit.snippet.CompletionService;
import ua.kpi.textedit.snippet.Snippet;
import ua.kpi.textedit.snippet.SnippetExpander;
import ua.kpi.textedit.snippet.SnippetService;
import ua.kpi.textedit.snippet.Suggestion;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.Position;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class SnippetSupport {

    private static final int AUTO_PREFIX = 2;

    private final EditorTab tab;
    private final JTextArea area;
    private final SnippetService snippets;
    private final CompletionService completion;
    private final EditService edits;
    private final MacroService macros;
    private final Consumer<String> status;
    private final BooleanSupplier autoPopup;
    private final CompletionPopup popup = new CompletionPopup(this::acceptSuggestion);

    private final List<Position> stopStarts = new ArrayList<>();
    private final List<Integer> stopLengths = new ArrayList<>();
    private Position finalPosition;
    private int stopIndex = -1;

    public SnippetSupport(EditorTab tab, SnippetService snippets, CompletionService completion,
                          EditService edits, MacroService macros, Consumer<String> status,
                          BooleanSupplier autoPopup) {
        this.tab = tab;
        this.status = status;
        this.autoPopup = autoPopup;
        this.area = tab.textArea();
        this.snippets = snippets;
        this.completion = completion;
        this.edits = edits;
        this.macros = macros;
        installTab();
        installKeys();
        installAutoPopup();
    }

    private void installTab() {
        ActionMap map = area.getActionMap();
        Action original = map.get(DefaultEditorKit.insertTabAction);
        map.put(DefaultEditorKit.insertTabAction, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!stopStarts.isEmpty()) {
                    popup.hide();
                    nextStop();
                } else if (popup.isVisible()) {
                    acceptSuggestion();
                } else if (!expandAtCaret()) {
                    original.actionPerformed(e);
                }
            }
        });
    }

    private void installKeys() {
        area.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (popup.isVisible()) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_UP -> popup.move(-1);
                        case KeyEvent.VK_DOWN -> popup.move(1);
                        case KeyEvent.VK_PAGE_UP -> popup.move(-8);
                        case KeyEvent.VK_PAGE_DOWN -> popup.move(8);
                        case KeyEvent.VK_ENTER -> acceptSuggestion();
                        case KeyEvent.VK_ESCAPE -> popup.hide();
                        default -> {
                            return;
                        }
                    }
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE && !stopStarts.isEmpty()) {
                    endSession();
                    e.consume();
                }
            }
        });
        area.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                popup.hide();
            }
        });
        area.addCaretListener(e -> {
            if (popup.isVisible()) {
                SwingUtilities.invokeLater(() -> {
                    if (popup.isVisible() && wordStart() != popup.anchor()) {
                        popup.hide();
                    }
                });
            }
        });
    }

    private void installAutoPopup() {
        tab.document().content().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                if (e.getLength() == 1 && area.isFocusOwner() && !macros.isRecording() && autoPopup.getAsBoolean()) {
                    SwingUtilities.invokeLater(() -> refresh(true));
                }
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (popup.isVisible()) {
                    SwingUtilities.invokeLater(() -> refresh(false));
                }
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
    }

    public void showCompletion() {
        refresh(false);
        if (!popup.isVisible()) {
            status.accept("Підказок немає");
        }
    }

    private void refresh(boolean auto) {
        int caret = area.getCaretPosition();
        String prefix = prefix();
        if (prefix.isEmpty() || (auto && prefix.length() < AUTO_PREFIX && !popup.isVisible())) {
            popup.hide();
            return;
        }
        List<Suggestion> suggestions = completion.suggest(prefix, tab.document().text(), caret);
        if (suggestions.isEmpty() || (suggestions.size() == 1 && suggestions.get(0).label().equals(prefix)
                && suggestions.get(0).kind() != Suggestion.Kind.SNIPPET)) {
            popup.hide();
            return;
        }
        popup.show(area, suggestions, caret - prefix.length());
    }

    private void acceptSuggestion() {
        Suggestion suggestion = popup.selected();
        popup.hide();
        if (suggestion == null) {
            return;
        }
        int caret = area.getCaretPosition();
        int start = caret - prefix().length();
        if (suggestion.snippet() != null) {
            expand(suggestion.snippet(), start, caret);
        } else {
            edits.replace(tab.document(), start, caret, suggestion.label());
            area.setCaretPosition(start + suggestion.label().length());
        }
    }

    private boolean expandAtCaret() {
        if (area.getSelectionStart() != area.getSelectionEnd()) {
            return false;
        }
        String prefix = prefix();
        if (prefix.isEmpty()) {
            return false;
        }
        Snippet snippet = snippets.find(prefix).orElse(null);
        if (snippet == null) {
            return false;
        }
        int caret = area.getCaretPosition();
        expand(snippet, caret - prefix.length(), caret);
        return true;
    }

    private void expand(Snippet snippet, int start, int end) {
        Document document = tab.document();
        String fileName = document.path() != null ? document.path().getFileName().toString() : document.title();
        SnippetExpander.Expansion expansion = snippets.expand(snippet, currentIndent(), fileName);
        edits.replace(document, start, end, expansion.text());
        startSession(start, expansion);
        status.accept("Сніпет «" + snippet.abbreviation() + "»"
                + (expansion.stops().isEmpty() ? "" : ": Tab — наступне поле, Esc — завершити"));
    }

    private void startSession(int start, SnippetExpander.Expansion expansion) {
        endSession();
        try {
            for (SnippetExpander.Stop stop : expansion.stops()) {
                stopStarts.add(tab.document().content().createPosition(start + stop.start()));
                stopLengths.add(stop.length());
            }
            finalPosition = tab.document().content().createPosition(start + expansion.finalCaret());
        } catch (BadLocationException e) {
            endSession();
            return;
        }
        if (stopStarts.isEmpty()) {
            area.setCaretPosition(finalPosition.getOffset());
            endSession();
            return;
        }
        stopIndex = -1;
        nextStop();
    }

    private String prefix() {
        String line = lineBeforeCaret();
        return CompletionService.prefixBefore(line, line.length());
    }

    private int wordStart() {
        return area.getCaretPosition() - prefix().length();
    }

    private String lineBeforeCaret() {
        try {
            int caret = area.getCaretPosition();
            int lineStart = area.getLineStartOffset(area.getLineOfOffset(caret));
            return area.getText(lineStart, caret - lineStart);
        } catch (BadLocationException e) {
            return "";
        }
    }

    private String currentIndent() {
        String line = lineBeforeCaret();
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return line.substring(0, i);
    }

    private boolean nextStop() {
        if (stopStarts.isEmpty()) {
            return false;
        }
        stopIndex++;
        if (stopIndex < stopStarts.size()) {
            int start = stopStarts.get(stopIndex).getOffset();
            int end = Math.min(start + stopLengths.get(stopIndex), area.getDocument().getLength());
            area.select(start, end);
            return true;
        }
        area.setCaretPosition(Math.min(finalPosition.getOffset(), area.getDocument().getLength()));
        endSession();
        status.accept(" ");
        return true;
    }

    private void endSession() {
        stopStarts.clear();
        stopLengths.clear();
        finalPosition = null;
        stopIndex = -1;
    }
}
