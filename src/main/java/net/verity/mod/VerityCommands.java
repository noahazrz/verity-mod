package net.verity.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;

import java.util.UUID;

public class VerityCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("verity")
            .then(Commands.literal("transform")
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    UUID id = p.getUUID();
                    boolean on = !VerityMod.VERITY_PLAYERS.getOrDefault(id, false);
                    VerityMod.VERITY_PLAYERS.put(id, on);
                    VerityMod.syncVerity(ctx.getSource().getServer(), id, on);
                    p.sendSystemMessage(Component.literal(on ? "You are now Verity!" : "Verity off."));
                    return 1;
                }))
            .then(Commands.literal("transform")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        UUID id = target.getUUID();
                        boolean on = !VerityMod.VERITY_PLAYERS.getOrDefault(id, false);
                        VerityMod.VERITY_PLAYERS.put(id, on);
                        VerityMod.syncVerity(ctx.getSource().getServer(), id, on);
                        target.sendSystemMessage(Component.literal(on ? "You were turned into Verity!" : "Verity off."));
                        return 1;
                    })))
            .then(Commands.literal("photo")
                .then(Commands.argument("url", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        String url = StringArgumentType.getString(ctx, "url");
                        BlockPos pos = p.blockPosition().below();
                        p.level().setBlockAndUpdate(pos, VerityMod.PHOTO_BLOCK.defaultBlockState());
                        p.sendSystemMessage(Component.literal("Photo block at " + pos + " -> " + url));
                        return 1;
                    })))
            .then(Commands.literal("skin")
                .then(Commands.argument("url", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        String url = StringArgumentType.getString(ctx, "url");
                        VerityMod.PLAYER_SKINS.put(p.getUUID(), url);
                        p.sendSystemMessage(Component.literal("Skin set: " + url));
                        return 1;
                    })))
        );
    }
}
