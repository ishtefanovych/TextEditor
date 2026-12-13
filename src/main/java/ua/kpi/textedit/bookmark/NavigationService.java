package ua.kpi.textedit.bookmark;

import ua.kpi.textedit.core.IService;
import ua.kpi.textedit.document.Document;

import javax.swing.text.Element;

public class NavigationService implements IService {

    public static final String NAME = "navigation";
    public static final int DEFAULT_LINES_PER_PAGE = 50;

    private int linesPerPage = DEFAULT_LINES_PER_PAGE;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
    }

    public int lineCount(Document document) {
        return root(document).getElementCount();
    }

    public int pageCount(Document document) {
        return (lineCount(document) + linesPerPage - 1) / linesPerPage;
    }

    public int pageOfLine(int line) {
        return line / linesPerPage + 1;
    }

    public int offsetOfLine(Document document, int lineNumber) {
        int count = lineCount(document);
        if (lineNumber < 1 || lineNumber > count) {
            throw new IllegalArgumentException("Номер рядка має бути від 1 до " + count);
        }
        return root(document).getElement(lineNumber - 1).getStartOffset();
    }

    public int offsetOfPage(Document document, int pageNumber) {
        int pages = pageCount(document);
        if (pageNumber < 1 || pageNumber > pages) {
            throw new IllegalArgumentException("Номер сторінки має бути від 1 до " + pages);
        }
        return offsetOfLine(document, (pageNumber - 1) * linesPerPage + 1);
    }

    public int linesPerPage() {
        return linesPerPage;
    }

    public void setLinesPerPage(int linesPerPage) {
        if (linesPerPage < 1) {
            throw new IllegalArgumentException("Розмір сторінки має бути більше нуля");
        }
        this.linesPerPage = linesPerPage;
    }

    private Element root(Document document) {
        return document.content().getDefaultRootElement();
    }
}
