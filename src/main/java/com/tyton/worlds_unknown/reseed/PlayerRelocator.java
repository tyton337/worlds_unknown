package com.tyton.worlds_unknown.reseed;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;

public final class PlayerRelocator {
  private static final String TAG_PREFIX = "worlds_unknown_reseed_";

  private PlayerRelocator() {
  }

  public static void onJoin(ServerPlayNetworkHandler handler, PacketSender sender, MinecraftServer server) {
    if (Reseed.epoch == null) return;

    ServerPlayerEntity player = handler.getPlayer();
    String tag = TAG_PREFIX + Reseed.epoch;
    if (player.getCommandTags().contains(tag)) return;

    for (String t : new ArrayList<>(player.getCommandTags())) {
      if (t.startsWith(TAG_PREFIX)) player.removeScoreboardTag(t);
    }
    player.addCommandTag(tag);

    ServerWorld overworld = server.getOverworld();
    BlockPos spawn = overworld.getSpawnPos();
    int y = overworld.getTopY(Heightmap.Type.MOTION_BLOCKING, spawn.getX(), spawn.getZ());

    player.stopRiding();
    player.teleport(overworld, spawn.getX() + 0.5, y, spawn.getZ() + 0.5,
        player.getYaw(), player.getPitch());
    player.fallDistance = 0;
    player.sendMessage(Text.literal("The world was reseeded. You have been moved to world spawn."));
  }
}