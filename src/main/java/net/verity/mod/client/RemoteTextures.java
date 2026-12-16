package net.verity.mod.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Descarga imagenes de una URL (en segundo plano) y las registra como texturas del cliente.
 * Acepta PNG, JPEG, GIF y BMP: se convierten a PNG antes de pasarlas a Minecraft.
 */
public final class RemoteTextures {
    private static final Logger LOGGER = LoggerFactory.getLogger("verity");

    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final int MAX_SIDE = 1024;
    private static final int MAX_REDIRECTS = 3;

    private static final HttpClient HTTP = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER) // las redirecciones se siguen a mano para validarlas
        .connectTimeout(Duration.ofSeconds(8))
        .build();

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "verity-download");
        thread.setDaemon(true);
        return thread;
    });

    private static final Map<String, Identifier> READY = new ConcurrentHashMap<>();
    /** URLs ya pedidas (descargando, listas o fallidas): una URL se intenta una sola vez por sesion. */
    private static final Set<String> REQUESTED = ConcurrentHashMap.newKeySet();

    private RemoteTextures() {}

    /** La textura de la URL si ya esta lista; si no, empieza a descargarla y devuelve null. */
    public static Identifier get(String url) {
        if (url == null || url.isBlank()) return null;
        Identifier ready = READY.get(url);
        if (ready != null) return ready;
        if (REQUESTED.add(url)) {
            POOL.execute(() -> download(url));
        }
        return null;
    }

    private static void download(String url) {
        try {
            byte[] data = fetch(URI.create(url), 0);
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
            if (source == null) throw new IllegalStateException("formato de imagen no soportado");
            NativeImage image = toNativeImage(source);

            Identifier id = Identifier.fromNamespaceAndPath("verity", "remote/" + sha1(url));
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(() -> {
                minecraft.getTextureManager().register(id, new DynamicTexture(id::toString, image));
                READY.put(url, id);
            });
        } catch (Exception e) {
            LOGGER.warn("[verity] no se pudo cargar la imagen {}: {}", url, e.toString());
        }
    }

    private static byte[] fetch(URI uri, int hops) throws Exception {
        checkSafe(uri);
        HttpRequest request = HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(15))
            .header("User-Agent", "VerityMod")
            .GET()
            .build();
        HttpResponse<InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
        int code = response.statusCode();

        if (code >= 300 && code < 400) {
            response.body().close();
            if (hops >= MAX_REDIRECTS) throw new IllegalStateException("demasiadas redirecciones");
            String location = response.headers().firstValue("Location")
                .orElseThrow(() -> new IllegalStateException("redireccion sin cabecera Location"));
            return fetch(uri.resolve(location), hops + 1);
        }

        try (InputStream in = response.body()) {
            if (code != 200) throw new IllegalStateException("HTTP " + code);
            byte[] data = in.readNBytes(MAX_BYTES + 1);
            if (data.length > MAX_BYTES) throw new IllegalStateException("imagen demasiado grande");
            return data;
        }
    }

    /** Solo http(s) y nunca hacia la red local: el servidor no debe poder hacer que tu cliente toque tu LAN. */
    private static void checkSafe(URI uri) throws Exception {
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalStateException("solo se permite http/https");
        }
        String host = uri.getHost();
        if (host == null) throw new IllegalStateException("URL sin host");
        for (InetAddress address : InetAddress.getAllByName(host)) {
            byte[] raw = address.getAddress();
            boolean uniqueLocalV6 = raw.length == 16 && (raw[0] & 0xFE) == 0xFC;
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress() || uniqueLocalV6) {
                throw new IllegalStateException("direccion local o privada bloqueada");
            }
        }
    }

    private static NativeImage toNativeImage(BufferedImage source) throws Exception {
        int width = source.getWidth();
        int height = source.getHeight();
        float scale = Math.min(1.0F, (float) MAX_SIDE / Math.max(width, height));
        int targetWidth = Math.max(1, Math.round(width * scale));
        int targetHeight = Math.max(1, Math.round(height * scale));

        BufferedImage argb = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = argb.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        graphics.dispose();

        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(argb, "png", png);
        return NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
    }

    private static String sha1(String text) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
