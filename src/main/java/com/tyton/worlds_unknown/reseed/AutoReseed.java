package com.tyton.worlds_unknown.reseed;

import com.tyton.worlds_unknown.Messages;
import com.tyton.worlds_unknown.WorldsUnknown;
import com.tyton.worlds_unknown.config.WorldsUnknownConfig;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

public final class AutoReseed {
  private static final Logger LOGGER = WorldsUnknown.LOGGER;
  private static final int CHECK_INTERVAL_TICKS = 1200;
  private static int ticks;

  private AutoReseed() {
  }

  public static void onTick(MinecraftServer server) {
    if (++ticks < CHECK_INTERVAL_TICKS) return;
    ticks = 0;
    check(server);
  }

  private static void check(MinecraftServer server) {
    WorldsUnknownConfig config;
    try {
      config = WorldsUnknownConfig.load();
    } catch (RuntimeException e) {
      LOGGER.warn("Auto reseed check skipped: could not read config", e);
      return;
    }
    LOGGER.info("Auto reseed check: enabled={}, interval={} min, pending={}",
        config.autoReseedEnabled, config.autoReseedIntervalMinutes,
        Files.exists(Reseed.root(server).resolve("reseed_pending.txt")));
    if (!config.autoReseedEnabled) return;

    Path root = Reseed.root(server);
    Path timer = root.resolve("reseed_timer.txt");
    try {
      if (Files.exists(root.resolve("reseed_pending.txt"))) return;

      long now = System.currentTimeMillis();
      long last = readTimer(timer);
      if (last < 0) {
        Files.writeString(timer, Long.toString(now));
        LOGGER.info("Auto reseed timer started: next reseed in {} minute(s)", config.autoReseedIntervalMinutes);
        return;
      }
      if (now - last < config.autoReseedIntervalMinutes * 60_000L) return;

      long seed = new Random().nextLong();
      Reseed.schedulePending(server, seed);
      LOGGER.info("Auto reseed scheduled with seed {}. It will be applied on the next restart.", seed);
      server.getPlayerManager().broadcast(
          Messages.get("worlds_unknown.auto_reseed.scheduled"), false);
    } catch (IOException e) {
      LOGGER.error("Auto reseed failed to schedule", e);
    }
  }

  private static long readTimer(Path timer) {
    try {
      return Files.exists(timer) ? Long.parseLong(Files.readString(timer).trim()) : -1;
    } catch (IOException | NumberFormatException e) {
      return -1;
    }
  }
}