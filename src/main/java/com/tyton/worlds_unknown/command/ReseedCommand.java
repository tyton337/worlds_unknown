package com.tyton.worlds_unknown.command;

import com.tyton.worlds_unknown.Messages;
import com.tyton.worlds_unknown.border.SafeBorder;
import com.tyton.worlds_unknown.config.WorldsUnknownConfig;
import com.tyton.worlds_unknown.reseed.Reseed;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Random;

public final class ReseedCommand {
  private ReseedCommand() {
  }

  public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                              CommandRegistryAccess registryAccess,
                              CommandManager.RegistrationEnvironment environment) {
    dispatcher.register(CommandManager.literal("reseed")
        .requires(s -> s.hasPermissionLevel(3))
        .then(CommandManager.literal("cancel").executes(c -> cancel(c.getSource())))
        .then(CommandManager.literal("border")
            .executes(c -> border(c.getSource(), null))
            .then(CommandManager.literal("on").executes(c -> border(c.getSource(), true)))
            .then(CommandManager.literal("off").executes(c -> border(c.getSource(), false))))
        .executes(c -> schedule(c.getSource(), new Random().nextLong()))
        .then(CommandManager.argument("seed", LongArgumentType.longArg())
            .executes(c -> schedule(c.getSource(), LongArgumentType.getLong(c, "seed")))));
  }

  private static int schedule(ServerCommandSource src, long seed) {
    MinecraftServer server = src.getServer();
    WorldsUnknownConfig config = WorldsUnknownConfig.load();
    try {
      Reseed.schedulePending(server, seed);
    } catch (IOException e) {
      src.sendError(Messages.get("worlds_unknown.command.reseed.write_failed"));
      return 0;
    }
    src.sendFeedback(() -> Messages.get("worlds_unknown.command.reseed.scheduled",
        String.valueOf(seed), String.valueOf(config.radius), String.join(", ", config.resetDimensions)), true);
    return 1;
  }

  private static int cancel(ServerCommandSource src) {
    try {
      boolean had = Files.deleteIfExists(Reseed.root(src.getServer()).resolve("reseed_pending.txt"));
      src.sendFeedback(() -> Messages.get(had
          ? "worlds_unknown.command.reseed.cancelled" : "worlds_unknown.command.reseed.nothing_pending"), false);
    } catch (IOException e) {
      src.sendError(Messages.get("worlds_unknown.command.reseed.cancel_failed"));
      return 0;
    }
    return 1;
  }

  private static int border(ServerCommandSource src, Boolean show) throws CommandSyntaxException {
    ServerPlayerEntity player = src.getPlayerOrThrow();
    if (SafeBorder.enabledForAll()) {
      src.sendFeedback(() -> Messages.get("worlds_unknown.command.border.enabled_for_all"), false);
      return 1;
    }
    boolean on = show != null ? show : !player.getCommandTags().contains(SafeBorder.SHOW_TAG);
    if (on) player.addCommandTag(SafeBorder.SHOW_TAG);
    else player.removeScoreboardTag(SafeBorder.SHOW_TAG);
    src.sendFeedback(() -> Messages.get(on
        ? "worlds_unknown.command.border.shown" : "worlds_unknown.command.border.hidden"), false);
    return 1;
  }
}
