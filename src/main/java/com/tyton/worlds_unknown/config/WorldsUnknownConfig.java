package com.tyton.worlds_unknown.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class WorldsUnknownConfig {
  public int radius = 1024;
  public int autoReseedIntervalMinutes = 10080;
  public boolean autoReseedEnabled = false;
  public boolean rescuePets = true;
  public int endCentralIslandRadius = 256;
  public boolean showSafeBorder = true;
  public List<String> resetDimensions = new ArrayList<>(List.of("minecraft:overworld"));

  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  public static WorldsUnknownConfig load() {
    Path file = file();
    try {
      WorldsUnknownConfig c = null;
      if (Files.exists(file)) c = GSON.fromJson(Files.readString(file), WorldsUnknownConfig.class);
      if (c == null) c = new WorldsUnknownConfig();
      if (c.resetDimensions == null) c.resetDimensions = new ArrayList<>();
      c.radius = Math.max(64, c.radius);
      c.endCentralIslandRadius = Math.max(64, c.endCentralIslandRadius);
      c.autoReseedIntervalMinutes = Math.max(1, c.autoReseedIntervalMinutes);
      return c;
    } catch (IOException | JsonParseException e) {
      throw new RuntimeException("Could not read " + file, e);
    }
  }

  public static WorldsUnknownConfig loadAndSave() {
    WorldsUnknownConfig c = load();
    Path file = file();
    try {
      Files.createDirectories(file.getParent());
      Files.writeString(file, GSON.toJson(c));
    } catch (IOException e) {
      throw new RuntimeException("Could not write " + file, e);
    }
    return c;
  }

  private static Path file() {
    return FabricLoader.getInstance().getConfigDir().resolve("Worlds Unknown").resolve("worlds_unknown.json");
  }
}
