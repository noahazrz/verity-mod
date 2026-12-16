package net.verity.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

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
            EMOJI_BLOCKS[i] = registerBlock("emoji_" + i,
                new Block(AbstractBlock.Settings.copy(Blocks.STONE)));
        }

        // Photo block
        PHOTO_BLOCK = registerBlock("photo_block",
            new Block(AbstractBlock.Settings.copy(Blocks.WHITE_CONCRETE)));

        PHOTO_ITEM = new Item(new Item.Settings());
        Registry.register(Registries.ITEM, id("photo_item"), PHOTO_ITEM);

        // Item group
        ItemGroup group = FabricItemGroup.builder()
            .icon(() -> new ItemStack(EMOJI_BLOCKS[0]))
            .displayName(Text.translatable("itemGroup.verity"))
            .entries((ctx, entries) -> {
                for (Block b : EMOJI_BLOCKS) entries.add(b.asItem());
                entries.add(PHOTO_BLOCK.asItem());
                entries.add(PHOTO_ITEM);
            })
            .build();
        Registry.register(Registries.ITEM_GROUP, id("main"), group);

        // Networking: photo URL -> block at position
        ServerPlayNetworking.registerGlobalReceiver(PhotoPayload.ID, (payload, ctx) -> {
            ServerPlayerEntity player = ctx.player();
            BlockPos pos = payload.pos();
            String url = payload.url();
            ctx.server().execute(() -> {
                var world = player.getWorld();
                world.setBlockState(pos, PHOTO_BLOCK.getDefaultState());
                player.sendMessage(Text.literal("Photo block placed with URL: " + url), false);
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            VerityCommands.register(dispatcher);
        });
    }

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    private Block registerBlock(String name, Block block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }
}
