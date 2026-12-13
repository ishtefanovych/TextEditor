package ua.kpi.textedit.highlight;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class StyleFactory {

    private static final Map<String, TokenStyle> CACHE = new ConcurrentHashMap<>();
    private static final Map<TokenType, TokenStyle> THEME = new EnumMap<>(TokenType.class);

    static {
        THEME.put(TokenType.KEYWORD, get(new Color(0x0033B3), true, false));
        THEME.put(TokenType.LITERAL, get(new Color(0x0033B3), true, false));
        THEME.put(TokenType.TYPE, get(new Color(0x20807D), false, false));
        THEME.put(TokenType.STRING, get(new Color(0x067D17), false, false));
        THEME.put(TokenType.NUMBER, get(new Color(0x1750EB), false, false));
        THEME.put(TokenType.COMMENT, get(new Color(0x8C8C8C), false, true));
        THEME.put(TokenType.ANNOTATION, get(new Color(0x9E880D), false, false));
    }

    private StyleFactory() {
    }

    public static TokenStyle get(Color color, boolean bold, boolean italic) {
        String key = color.getRGB() + ":" + bold + ":" + italic;
        return CACHE.computeIfAbsent(key, k -> new TokenStyle(color, bold, italic));
    }

    public static TokenStyle forType(TokenType type) {
        return THEME.get(type);
    }

    public static int createdCount() {
        return CACHE.size();
    }
}
