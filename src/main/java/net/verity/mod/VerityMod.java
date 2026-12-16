package net.verity.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.UUID;
import java.util.function.Function;

public class VerityMod implements ModInitializer {
    public static final String MOD_ID = "verity";

    public static final Block[] EMOJI_BLOCKS = new Block[10];
    /** Tipos de Verity (bloques de textura): ver assets/verity/textures/block/verity_*.png */
    public static final String[] VERITY_TYPES = {"mality", "freakity", "verity", "malice", "stupidity", "calamity", "manipulity", "nullity", "upside_down_verity", "kirkity", "acclivity", "smoji_stupidity", "homosexuality", "chillity", "powerity", "moggity", "obesity", "larpity", "cruelty", "curiosity", "lovity", "falsity", "fraguity", "prietity"};
    public static final Block[] TYPE_BLOCKS = new Block[VERITY_TYPES.length];
    public static BlockEntityType<VerityTypeBlockEntity> TYPE_BLOCK_ENTITY;
    public static Block EMOJI_BLOCK;
    public static Block PHOTO_BLOCK;
    public static BlockEntityType<PhotoBlockEntity> PHOTO_BLOCK_ENTITY;

    @Override
    public void onInitialize() {
        // Bloques emoji antiguos (1.0.x): se mantienen registrados para no romper mundos, pero ya no salen en la pestana
        for (int i = 0; i < 10; i++) {
            EMOJI_BLOCKS[i] = registerBlock("emoji_" + i, "stone", Block::new);
        }

        for (int i = 0; i < VERITY_TYPES.length; i++) {
            TYPE_BLOCKS[i] = registerBlock("verity_" + VERITY_TYPES[i], "white_concrete", VerityTypeBlock::new);
        }

        TYPE_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("verity_type"),
            FabricBlockEntityTypeBuilder.<VerityTypeBlockEntity>create(VerityTypeBlockEntity::new, TYPE_BLOCKS).build());

        // Bloque emoji (elige cualquier emoji con clic derecho) y bloque de fotos (URL o emoji)
        EMOJI_BLOCK = registerBlock("emoji_block", "white_concrete", props -> new PhotoBlock(props, true));
        PHOTO_BLOCK = registerBlock("photo_block", "white_concrete", props -> new PhotoBlock(props, false));
        PHOTO_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("photo_block"),
            FabricBlockEntityTypeBuilder.<PhotoBlockEntity>create(PhotoBlockEntity::new, EMOJI_BLOCK, PHOTO_BLOCK).build());

        // Item group
        CreativeModeTab group = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(EMOJI_BLOCK))
            .title(Component.translatable("itemGroup.verity"))
            .displayItems((ctx, entries) -> {
                entries.accept(EMOJI_BLOCK.asItem());
                entries.accept(PHOTO_BLOCK.asItem());
                for (Block b : TYPE_BLOCKS) entries.accept(b.asItem());
            })
            .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), group);

        // Networking: el cliente elige imagen/emoji para un bloque ya colocado
        PayloadTypeRegistry.serverboundPlay().register(PhotoPayload.ID, PhotoPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PhotoPayload.ID, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            BlockPos pos = payload.pos();
            String source = payload.url();
            ctx.server().execute(() -> {
                if (!UrlUtil.isValidSource(source)) {
                    player.sendSystemMessage(Component.translatable("message.verity.invalid_url"));
                    return;
                }
                // Solo se puede editar un bloque de imagen que ya existe y que esta cerca
                if (player.blockPosition().distSqr(pos) > 100) return;
                if (!(player.level().getBlockState(pos).getBlock() instanceof PhotoBlock)) return;
                if (player.level().getBlockEntity(pos) instanceof PhotoBlockEntity photo) {
                    photo.setUrl(source);
                }
            });
        });

        // Sync de quien esta transformado (y con que skin), para que los clientes lo dibujen
        PayloadTypeRegistry.clientboundPlay().register(VeritySyncPayload.ID, VeritySyncPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> {
            VerityState state = VerityState.get(server);
            for (UUID uuid : state.transformedPlayers()) {
                VeritySyncPayload payload = new VeritySyncPayload(uuid, true, state.skin(uuid));
                sender.sendPacket(payload);          // al que entra
                syncVerity(server, uuid, true, state.skin(uuid)); // y a los que ya estaban (idempotente)
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            VerityCommands.register(dispatcher);
        });
    }

    public static void syncVerity(MinecraftServer server, UUID uuid, boolean on, String skin) {
        VeritySyncPayload payload = new VeritySyncPayload(uuid, on, skin);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(p, VeritySyncPayload.ID)) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Block registerBlock(String name, String copyFrom, Function<BlockBehaviour.Properties, Block> factory) {
        Block base = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(copyFrom));
        Block block = factory.apply(BlockBehaviour.Properties.ofFullCopy(base)
            .setId(ResourceKey.create(Registries.BLOCK, id(name))));
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        Registry.register(BuiltInRegistries.ITEM, id(name), new BlockItem(block, new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id(name)))
            .useBlockDescriptionPrefix()));
        return block;
    }
}
