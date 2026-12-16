package net.verity.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.verity.mod.VerityMod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Lista de todos los emojis (Noto, Apache 2.0) con sus nombres en ingles y espanol, para buscarlos. */
public final class EmojiIndex {
    private static final Logger LOGGER = LoggerFactory.getLogger("verity");

    public record Entry(String code, String nameEn, String nameEs, String search) {
        public Identifier texture() {
            return EmojiIndex.texture(code);
        }

        /** Version pequena (32 px) para el menu: reducir 128 -> 16 sin suavizado queda ruidoso. */
        public Identifier icon() {
            return VerityMod.id("textures/emoji_icon/" + code + ".png");
        }

        public String displayName() {
            return nameEs.isEmpty() || nameEs.equalsIgnoreCase(nameEn) ? nameEn : nameEn + " / " + nameEs;
        }
    }

    private static volatile List<Entry> all;

    private EmojiIndex() {}

    public static Identifier texture(String code) {
        return VerityMod.id("textures/emoji/" + code + ".png");
    }

    public static List<Entry> all() {
        List<Entry> loaded = all;
        if (loaded == null) {
            loaded = load();
            all = loaded;
        }
        return loaded;
    }

    private static List<Entry> load() {
        List<Entry> out = new ArrayList<>(4000);
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(VerityMod.id("emoji_index.tsv"));
        if (resource.isEmpty()) {
            LOGGER.warn("[verity] falta emoji_index.tsv");
            return out;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.get().open(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\t", -1);
                if (parts.length < 4) continue;
                out.add(new Entry(parts[0], parts[1], parts[2], parts[3]));
            }
        } catch (Exception e) {
            LOGGER.warn("[verity] no se pudo leer la lista de emojis: {}", e.toString());
        }
        return out;
    }

    /** Quita mayusculas y acentos para comparar. */
    public static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    /** Emojis cuyo nombre o palabras clave contienen todas las palabras de la busqueda (los que empiezan por ella, primero). */
    public static List<Entry> search(String query) {
        List<Entry> source = all();
        String q = normalize(query).trim();
        if (q.isEmpty()) return source;
        String[] words = q.split("\\s+");
        List<Entry> first = new ArrayList<>();
        List<Entry> rest = new ArrayList<>();
        for (Entry entry : source) {
            boolean match = true;
            for (String word : words) {
                if (!entry.search().contains(word)) {
                    match = false;
                    break;
                }
            }
            if (!match) continue;
            if (normalize(entry.nameEn()).startsWith(q) || normalize(entry.nameEs()).startsWith(q)) first.add(entry);
            else rest.add(entry);
        }
        first.addAll(rest);
        return first;
    }
}
