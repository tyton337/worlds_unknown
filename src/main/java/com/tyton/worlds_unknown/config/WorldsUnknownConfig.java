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
    /** Blocks kept around world spawn (overworld scale). Nether is scaled by 1/8 automatically. */
    public int radius = 1024;

    /** Blocks kept around 0,0 in the End. Only used if the End is listed below. */
    public int endCentralIslandRadius = 256;

    /** Dimensions whose chunks are deleted outside the radius. Unlisted dimensions are untouched. */
    public List<String> resetDimensions = new ArrayList<>(List.of("minecraft:overworld"));

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static WorldsUnknownConfig load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("reseed.json");
        try {
            WorldsUnknownConfig c = null;
            if (Files.exists(file)) c = GSON.fromJson(Files.readString(file), WorldsUnknownConfig.class);
            boolean existed = c != null;
            if (c == null) c = new WorldsUnknownConfig();
            if (c.resetDimensions == null) c.resetDimensions = new ArrayList<>();
            c.radius = Math.max(64, c.radius);
            c.endCentralIslandRadius = Math.max(64, c.endCentralIslandRadius);
            if (!existed) Files.writeString(file, GSON.toJson(c));
            return c;
        } catch (IOException | JsonParseException e) {
            throw new RuntimeException("Could not read reseed.json", e);
        }
    }
}
