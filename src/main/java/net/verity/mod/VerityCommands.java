package net.verity.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

public class VerityCommands {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("verity")
            .then(CommandManager.literal("transform")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    UUID id = p.getUuid();
                    boolean on = !VerityMod.VERITY_PLAYERS.getOrDefault(id, false);
                    VerityMod.VERITY_PLAYERS.put(id, on);
                    p.sendMessage(Text.literal(on ? "You are now Verity!" : "Verity off."), false);
                    return 1;
                }))
            .then(CommandManager.literal("transform")
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .executes(ctx -> {
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                        UUID id = target.getUuid();
                        boolean on = !VerityMod.VERITY_PLAYERS.getOrDefault(id, false);
                        VerityMod.VERITY_PLAYERS.put(id, on);
                        target.sendMessage(Text.literal(on ? "You were turned into Verity!" : "Verity off."), false);
                        return 1;
                    })))
            .then(CommandManager.literal("photo")
                .then(CommandManager.argument("url", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        String url = StringArgumentType.getString(ctx, "url");
                        BlockPos pos = p.getBlockPos().down();
                        p.getWorld().setBlockState(pos, VerityMod.PHOTO_BLOCK.getDefaultState());
                        p.sendMessage(Text.literal("Photo block at " + pos + " -> " + url), false);
                        return 1;
                    })))
            .then(CommandManager.literal("skin")
                .then(CommandManager.argument("url", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        String url = StringArgumentType.getString(ctx, "url");
                        VerityMod.PLAYER_SKINS.put(p.getUuid(), url);
                        p.sendMessage(Text.literal("Skin set: " + url), false);
                        return 1;
                    })))
        );
    }
}
