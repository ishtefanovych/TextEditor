package ua.kpi.textedit.highlight;

import java.awt.Color;

public final class TokenStyle {

    private final Color color;
    private final boolean bold;
    private final boolean italic;

    TokenStyle(Color color, boolean bold, boolean italic) {
        this.color = color;
        this.bold = bold;
        this.italic = italic;
    }

    public Color color() {
        return color;
    }

    public boolean bold() {
        return bold;
    }

    public boolean italic() {
        return italic;
    }
}
