package com.tyton.worlds_unknown;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.tyton.worlds_unknown.config.WorldsUnknownConfig;
import com.tyton.worlds_unknown.reseed.Reseed;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Random;

public class ReseedMod implements ModInitializer {
  @Override
  public void onInitialize() {
    ServerLifecycleEvents.SERVER_STARTING.register(Reseed::onStarting);

    CommandRegistrationCallback.EVENT.register((d, reg, env) ->
        d.register(CommandManager.literal("reseed")
            .requires(s -> s.hasPermissionLevel(3))
            .then(CommandManager.literal("cancel").executes(c -> cancel(c.getSource())))
            .executes(c -> schedule(c.getSource(), new Random().nextLong()))
            .then(CommandManager.argument("seed", LongArgumentType.longArg())
                .executes(c -> schedule(c.getSource(), LongArgumentType.getLong(c, "seed"))))));
  }

  private static int schedule(ServerCommandSource src, long seed) {
    MinecraftServer server = src.getServer();
    BlockPos sp = server.getOverworld().getSpawnPos();
    WorldsUnknownConfig config = WorldsUnknownConfig.load();
    try {
      Files.writeString(Reseed.root(server).resolve("reseed_pending.txt"),
          seed + " " + sp.getX() + " " + sp.getZ());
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
}
