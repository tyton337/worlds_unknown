package com.tyton.worlds_unknown;

import com.tyton.worlds_unknown.border.SafeBorder;
import com.tyton.worlds_unknown.command.ReseedCommand;
import com.tyton.worlds_unknown.config.WorldsUnknownConfig;
import com.tyton.worlds_unknown.reseed.AutoReseed;
import com.tyton.worlds_unknown.reseed.PetRescue;
import com.tyton.worlds_unknown.reseed.PlayerRelocator;
import com.tyton.worlds_unknown.reseed.Reseed;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WorldsUnknown implements ModInitializer {
  public static final String MOD_ID = "worlds_unknown";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  @Override
  public void onInitialize() {
    WorldsUnknownConfig.loadAndSave();
    ServerLifecycleEvents.SERVER_STARTING.register(Reseed::onStarting);
    ServerPlayConnectionEvents.JOIN.register(PlayerRelocator::onJoin);
    CommandRegistrationCallback.EVENT.register(ReseedCommand::register);
    ServerLifecycleEvents.SERVER_STARTED.register(PetRescue::spawnPending);
    ServerTickEvents.END_SERVER_TICK.register(AutoReseed::onTick);
    ServerTickEvents.END_SERVER_TICK.register(SafeBorder::onTick);
  }
}