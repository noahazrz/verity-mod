package net.verity.mod;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

/** Validacion de las "fuentes" de imagen: una URL http(s) o un emoji ("emoji:1f600"). */
public final class UrlUtil {
    public static final int MAX_LENGTH = 512;
    public static final String EMOJI_PREFIX = "emoji:";
    private static final Pattern EMOJI_CODE = Pattern.compile("[0-9a-f]{3,6}(-[0-9a-f]{3,6}){0,7}");

    private UrlUtil() {}

    public static boolean isEmoji(String source) {
        return source != null && source.startsWith(EMOJI_PREFIX);
    }

    public static String emojiCode(String source) {
        return source.substring(EMOJI_PREFIX.length());
    }

    public static boolean isValidEmoji(String source) {
        return isEmoji(source) && EMOJI_CODE.matcher(emojiCode(source)).matches();
    }

    public static boolean isValid(String url) {
        if (url == null || url.isBlank() || url.length() > MAX_LENGTH) return false;
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            boolean http = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            return http && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /** Valido para un bloque de imagen: URL, emoji, o vacio (quita la imagen). */
    public static boolean isValidSource(String source) {
        return source != null && (source.isEmpty() || isValidEmoji(source) || isValid(source));
    }
}
