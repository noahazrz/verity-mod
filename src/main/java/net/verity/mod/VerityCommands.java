package net.verity.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class VerityCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("verity")
            .then(Commands.literal("transform")
                .executes(ctx -> transform(ctx.getSource(), ctx.getSource().getPlayerOrException(), true))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> transform(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), false))))
            .then(Commands.literal("photo")
                .then(Commands.argument("url", StringArgumentType.greedyString())
                    .executes(ctx -> skin(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "url").trim()))))
            .then(Commands.literal("type")
                .then(Commands.argument("name", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        for (String type : VerityMod.VERITY_TYPES) builder.suggest(type);
                        return builder.buildFuture();
                    })
                    .executes(ctx -> type(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "name").toLowerCase()))))
            .then(Commands.literal("skin")
                .then(Commands.literal("reset")
                    .executes(ctx -> skin(ctx.getSource(), ctx.getSource().getPlayerOrException(), "")))
                .then(Commands.argument("url", StringArgumentType.greedyString())
                    .executes(ctx -> skin(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "url").trim()))))
        );
    }

    private static int transform(CommandSourceStack source, ServerPlayer target, boolean self) {
        MinecraftServer server = source.getServer();
        VerityState state = VerityState.get(server);
        UUID id = target.getUUID();
        boolean on = state.toggle(id);
        VerityMod.syncVerity(server, id, on, state.skin(id));
        if (!on) target.sendSystemMessage(Component.literal("Verity off."));
        else target.sendSystemMessage(Component.literal(self ? "You are now Verity!" : "You were turned into Verity!"));
        return 1;
    }

    private static int photo(ServerPlayer p, String url) {
        if (!UrlUtil.isValid(url)) {
            p.sendSystemMessage(Component.literal("Invalid URL: it must be http(s) and at most " + UrlUtil.MAX_LENGTH + " characters."));
            return 0;
        }
        BlockPos pos = p.blockPosition().below();
        PhotoBlock.place(p.level(), pos, url);
        p.sendSystemMessage(Component.literal("Photo block at " + pos + " -> " + url));
        return 1;
    }

    /** Se transforma en uno de los tipos de Verity (la esfera con la textura de ese tipo). */
    private static int type(CommandSourceStack source, ServerPlayer p, String name) {
        if (!java.util.Arrays.asList(VerityMod.VERITY_TYPES).contains(name)) {
            p.sendSystemMessage(Component.literal("Unknown type. Options: " + String.join(", ", VerityMod.VERITY_TYPES)));
            return 0;
        }
        MinecraftServer server = source.getServer();
        VerityState state = VerityState.get(server);
        UUID id = p.getUUID();
        // "verity" es el original: la skin de serie
        String skinValue = name.equals("verity") ? "" : "type:" + name;
        state.setSkin(id, skinValue);
        if (!state.isTransformed(id)) state.toggle(id);
        VerityMod.syncVerity(server, id, true, skinValue);
        p.sendSystemMessage(Component.literal("You are now " + name + "!"));
        return 1;
    }

    private static int skin(CommandSourceStack source, ServerPlayer p, String url) {
        if (!url.isEmpty() && !UrlUtil.isValid(url)) {
            p.sendSystemMessage(Component.literal("Invalid URL: it must be http(s) and at most " + UrlUtil.MAX_LENGTH + " characters."));
            return 0;
        }
        MinecraftServer server = source.getServer();
        VerityState state = VerityState.get(server);
        UUID id = p.getUUID();
        state.setSkin(id, url);
        // La skin solo se ve si estas transformado: lo activamos al poner una skin
        boolean wasOff = !state.isTransformed(id);
        if (wasOff && !url.isEmpty()) state.toggle(id);
        VerityMod.syncVerity(server, id, state.isTransformed(id), url);
        p.sendSystemMessage(Component.literal(url.isEmpty() ? "Skin reset." : "Skin set: " + url
            + (wasOff ? " (you are now Verity)" : "")));
        return 1;
    }
}
