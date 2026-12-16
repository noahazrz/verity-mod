package net.verity.mod;

import java.net.URI;
import java.net.URISyntaxException;

/** Validacion basica de las URLs de imagen (skin / foto). */
public final class UrlUtil {
    public static final int MAX_LENGTH = 512;

    private UrlUtil() {}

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
}
