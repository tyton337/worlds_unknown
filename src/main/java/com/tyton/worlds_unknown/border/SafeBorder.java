package com.tyton.worlds_unknown.border;

import com.tyton.worlds_unknown.WorldsUnknown;
import com.tyton.worlds_unknown.config.WorldsUnknownConfig;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.joml.Vector3f;


public final class SafeBorder {
  public static final String SHOW_TAG = "worlds_unknown_show_border";
  private static final int DRAW_INTERVAL_TICKS = 20;
  private static final int CONFIG_RELOAD_TICKS = 200;
  private static final int VIEW_CHUNKS = 3;
  private static final double MAX_DISTANCE = 40;
  private static final DustParticleEffect PARTICLE = new DustParticleEffect(new Vector3f(0.7f, 0.2f, 1.0f), 2.0f);
  private static WorldsUnknownConfig config;
  private static int ticks;
  private static int configTicks;
  private static boolean configBroken;

  private SafeBorder() {
  }

  public static void onTick(MinecraftServer server) {
    if (config == null || ++configTicks >= CONFIG_RELOAD_TICKS) {
      configTicks = 0;
      try {
        config = WorldsUnknownConfig.load();
        configBroken = false;
      } catch (RuntimeException e) {
        if (config == null) config = new WorldsUnknownConfig();
        if (!configBroken) WorldsUnknown.LOGGER.warn("Could not reload config, keeping the previous settings", e);
        configBroken = true;
      }
    }
    if (++ticks < DRAW_INTERVAL_TICKS) {
      return;
    }
    ticks = 0;

    for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
      if (config.showSafeBorder || player.getCommandTags().contains(SHOW_TAG)) {
        draw(server, player);
      }
    }
  }

  public static boolean enabledForAll() {
    return config != null && config.showSafeBorder;
  }

  private static void draw(MinecraftServer server, ServerPlayerEntity player) {
    ServerWorld world = player.getServerWorld();
    String dim = world.getRegistryKey().getValue().toString();
    if (!config.resetDimensions.contains(dim)) {
      return;
    }

    BlockPos spawn = server.getOverworld().getSpawnPos();
    double cx, cz, r;
    switch (dim) {
      case "minecraft:the_end" -> {
        cx = 0;
        cz = 0;
        r = config.endCentralIslandRadius;
      }
      case "minecraft:the_nether" -> {
        cx = spawn.getX() / 8.0;
        cz = spawn.getZ() / 8.0;
        r = config.radius / 8.0;
      }
      default -> {
        cx = spawn.getX();
        cz = spawn.getZ();
        r = config.radius;
      }
    }

    int pcx = player.getBlockX() >> 4, pcz = player.getBlockZ() >> 4;
    for (int x = pcx - VIEW_CHUNKS; x <= pcx + VIEW_CHUNKS; x++) {
      for (int z = pcz - VIEW_CHUNKS; z <= pcz + VIEW_CHUNKS; z++) {
        boolean kept = kept(x, z, cx, cz, r);
        if (kept != kept(x + 1, z, cx, cz, r)) drawEdge(world, player, (x + 1) * 16, z * 16, true);
        if (kept != kept(x, z + 1, cx, cz, r)) drawEdge(world, player, x * 16, (z + 1) * 16, false);
      }
    }
  }

  private static boolean kept(int chx, int chz, double cx, double cz, double r) {
    return Math.hypot(chx * 16 + 8 - cx, chz * 16 + 8 - cz) <= r;
  }

  private static void drawEdge(ServerWorld world, ServerPlayerEntity player, int startX, int startZ, boolean alongZ) {
    double baseY = Math.floor(player.getY());
    for (int i = 0; i < 16; i += 3) {
      double x = alongZ ? startX : startX + i;
      double z = alongZ ? startZ + i : startZ;
      double dx = x - player.getX(), dz = z - player.getZ();
      if (dx * dx + dz * dz > MAX_DISTANCE * MAX_DISTANCE) continue;
      for (int y = 0; y < 3; y++) {
        world.spawnParticles(player, PARTICLE, true, x, baseY + y + 0.5, z, 1, 0, 0, 0, 0);
      }
    }
  }
}
