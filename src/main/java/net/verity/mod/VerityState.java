package net.verity.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Estado persistente de Verity: quien esta transformado y que skin usa cada jugador.
 * Se guarda en el mundo, asi que sobrevive a reinicios del servidor.
 */
public class VerityState extends SavedData {
    private static final Codec<VerityState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.listOf().optionalFieldOf("transformed", List.of()).forGetter(VerityState::transformedAsStrings),
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("skins", Map.of()).forGetter(VerityState::skinsAsStrings)
    ).apply(instance, VerityState::new));

    private static final SavedDataType<VerityState> TYPE = new SavedDataType<>(
        VerityMod.id("state"),
        VerityState::new,
        CODEC,
        null
    );

    private final Set<UUID> transformed = new HashSet<>();
    private final Map<UUID, String> skins = new HashMap<>();

    public VerityState() {
    }

    public VerityState(List<String> transformed, Map<String, String> skins) {
        for (String s : transformed) {
            try {
                this.transformed.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {
                // entrada corrupta: se descarta
            }
        }
        skins.forEach((key, url) -> {
            try {
                this.skins.put(UUID.fromString(key), url);
            } catch (IllegalArgumentException ignored) {
                // entrada corrupta: se descarta
            }
        });
    }

    public static VerityState get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean isTransformed(UUID player) {
        return transformed.contains(player);
    }

    /** Invierte el estado y devuelve el nuevo. */
    public boolean toggle(UUID player) {
        boolean on = !transformed.contains(player);
        if (on) transformed.add(player);
        else transformed.remove(player);
        setDirty();
        return on;
    }

    /** URL de la skin del jugador, o cadena vacia si usa la de serie. */
    public String skin(UUID player) {
        return skins.getOrDefault(player, "");
    }

    public void setSkin(UUID player, String url) {
        if (url == null || url.isBlank()) skins.remove(player);
        else skins.put(player, url);
        setDirty();
    }

    public Set<UUID> transformedPlayers() {
        return Set.copyOf(transformed);
    }

    private List<String> transformedAsStrings() {
        return transformed.stream().map(UUID::toString).toList();
    }

    private Map<String, String> skinsAsStrings() {
        Map<String, String> out = new HashMap<>();
        skins.forEach((uuid, url) -> out.put(uuid.toString(), url));
        return out;
    }
}
