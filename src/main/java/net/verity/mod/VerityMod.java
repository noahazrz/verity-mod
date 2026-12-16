package net.verity.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VerityMod implements ModInitializer {
    public static final String MOD_ID = "verity";
    public static final Map<UUID, Boolean> VERITY_PLAYERS = new HashMap<>();
    public static final Map<UUID, String> PLAYER_SKINS = new HashMap<>();

    public static final Block[] EMOJI_BLOCKS = new Block[10];
    public static Block PHOTO_BLOCK;
    public static Item PHOTO_ITEM;

    @Override
    public void onInitialize() {
        // Emoji blocks
        for (int i = 0; i < 10; i++) {
            EMOJI_BLOCKS[i] = registerBlock("emoji_" + i, "stone");
        }

        // Photo block
        PHOTO_BLOCK = registerBlock("photo_block", "white_concrete");

        PHOTO_ITEM = new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id("photo_item"))));
        Registry.register(BuiltInRegistries.ITEM, id("photo_item"), PHOTO_ITEM);

        // Item group
        CreativeModeTab group = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(EMOJI_BLOCKS[0]))
            .title(Component.translatable("itemGroup.verity"))
            .displayItems((ctx, entries) -> {
                for (Block b : EMOJI_BLOCKS) entries.accept(b.asItem());
                entries.accept(PHOTO_BLOCK.asItem());
                entries.accept(PHOTO_ITEM);
            })
            .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), group);

        // Networking: photo URL -> block at position
        PayloadTypeRegistry.serverboundPlay().register(PhotoPayload.ID, PhotoPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PhotoPayload.ID, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            BlockPos pos = payload.pos();
            String url = payload.url();
            ctx.server().execute(() -> {
                var world = player.level();
                world.setBlockAndUpdate(pos, PHOTO_BLOCK.defaultBlockState());
                player.sendSystemMessage(Component.literal("Photo block placed with URL: " + url));
            });
        });

        // Sync de quien esta transformado, para que los clientes lo dibujen
        PayloadTypeRegistry.clientboundPlay().register(VeritySyncPayload.ID, VeritySyncPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((listener, sender, server) ->
            VERITY_PLAYERS.forEach((uuid, on) -> {
                if (on) sender.sendPacket(new VeritySyncPayload(uuid, true));
            }));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            VerityCommands.register(dispatcher);
        });
    }

    public static void syncVerity(MinecraftServer server, UUID uuid, boolean on) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(p, VeritySyncPayload.ID)) {
                ServerPlayNetworking.send(p, new VeritySyncPayload(uuid, on));
            }
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private Block registerBlock(String name, String copyFrom) {
        Block base = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(copyFrom));
        Block block = new Block(BlockBehaviour.Properties.ofFullCopy(base)
            .setId(ResourceKey.create(Registries.BLOCK, id(name))));
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        Registry.register(BuiltInRegistries.ITEM, id(name), new BlockItem(block, new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id(name)))
            .useBlockDescriptionPrefix()));
        return block;
    }
}
