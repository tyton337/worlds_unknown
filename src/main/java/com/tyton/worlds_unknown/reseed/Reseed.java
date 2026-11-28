package com.tyton.worlds_unknown.reseed;

import com.tyton.worlds_unknown.WorldsUnknown;
import com.tyton.worlds_unknown.config.WorldsUnknownConfig;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Reseed {
    public static Long seed;
    public static String epoch;

    private static final Pattern MCA = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final Set<String> FOLDERS = Set.of("region", "entities", "poi");

    public static Path root(MinecraftServer s) {
        return s.getSavePath(WorldSavePath.ROOT);
    }

    public static void onStarting(MinecraftServer server) {
        seed = null;
        epoch = null;
        Path root = root(server);
        Path active = root.resolve("reseed_seed.txt");
        Path pending = root.resolve("reseed_pending.txt");
        Path epochFile = root.resolve("reseed_epoch.txt");
        try {
            if (Files.exists(pending)) {
                String[] p = Files.readString(pending).trim().split(" ");
                purge(root, Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                Files.writeString(epochFile, Long.toString(System.currentTimeMillis()));
                Files.writeString(active, p[0]);
                Files.delete(pending);
            }
            if (Files.exists(active)) seed = Long.parseLong(Files.readString(active).trim());
            if (Files.exists(epochFile)) epoch = Files.readString(epochFile).trim();
        } catch (IOException | RuntimeException e) {
            throw new RuntimeException("Reseed failed, refusing to start with a half-reset world", e);
        }
    }

    public static void schedulePending(MinecraftServer server, long seed) throws IOException {
        BlockPos sp = server.getOverworld().getSpawnPos();
        Path root = root(server);
        Files.writeString(root.resolve("reseed_pending.txt"), seed + " " + sp.getX() + " " + sp.getZ());
        Files.writeString(root.resolve("reseed_timer.txt"), Long.toString(System.currentTimeMillis()));
    }

    private static void purge(Path rootRaw, int cx, int cz) throws IOException {
        WorldsUnknownConfig config = WorldsUnknownConfig.load();
        Set<String> enabled = new LinkedHashSet<>(config.resetDimensions);
        Path root = rootRaw.toAbsolutePath().normalize();

        WorldsUnknown.LOGGER.info(
            "Applying pending reseed. Center {}, {}; radius {}; End island radius {}; resetDimensions {}",
            cx, cz, config.radius, config.endCentralIslandRadius, enabled);

        List<Path> dirs;
        try (var walk = Files.walk(root)) {
            dirs = walk.filter(Files::isDirectory)
                       .filter(d -> FOLDERS.contains(d.getFileName().toString())).toList();
        }

        Set<String> matched = new LinkedHashSet<>();
        Set<String> skipped = new LinkedHashSet<>();
        for (Path dir : dirs) {
            String dim = dimensionId(root, dir.toAbsolutePath().normalize());
            if (dim == null) continue;
            if (!enabled.contains(dim)) { skipped.add(dim); continue; }

            matched.add(dim);
            String folder = dir.getFileName().toString();
            Path petsRoot = (folder.equals("entities") && config.rescuePets) ? root : null;
            int cleared = switch (dim) {
                case "minecraft:the_end" ->
                    purgeFolder(dir, 0, 0, config.endCentralIslandRadius, petsRoot);
                case "minecraft:the_nether" ->
                    purgeFolder(dir, cx / 8.0, cz / 8.0, config.radius / 8.0, petsRoot);
                default ->
                    purgeFolder(dir, cx, cz, config.radius, petsRoot);
            };
            WorldsUnknown.LOGGER.info("Reset {} [{}]: cleared {} chunk(s)", dim, folder, cleared);
        }

        for (String dim : enabled) {
            if (!matched.contains(dim))
                WorldsUnknown.LOGGER.warn(
                    "'{}' is in resetDimensions but no region, entities or poi folder was found for it. "
                    + "Check the id, or ignore this if nobody has visited it yet.", dim);
        }
        if (!skipped.isEmpty())
            WorldsUnknown.LOGGER.info("Left untouched (not in resetDimensions): {}", skipped);
        WorldsUnknown.LOGGER.info("Reseed purge finished. Reset: {}", matched);
    }

    private static String dimensionId(Path root, Path dir) {
        Path parent = dir.getParent();
        if (parent.equals(root)) return "minecraft:overworld";

        Path rel = root.relativize(parent);
        int n = rel.getNameCount();
        String first = rel.getName(0).toString();
        if (n == 1 && first.equals("DIM-1")) return "minecraft:the_nether";
        if (n == 1 && first.equals("DIM1"))  return "minecraft:the_end";
        if (first.equals("dimensions") && n >= 3) {
            String path = rel.subpath(2, n).toString().replace('\\', '/');
            return rel.getName(1) + ":" + path;
        }
        return null;
    }

    private static int purgeFolder(Path dir, double cx, double cz, double r, Path petsRoot) throws IOException {
        int cleared = 0;
        try (var files = Files.list(dir)) {
            for (Path f : files.toList()) {
                Matcher m = MCA.matcher(f.getFileName().toString());
                if (!m.matches()) continue;
                int rx = Integer.parseInt(m.group(1)), rz = Integer.parseInt(m.group(2));
                boolean empty = true;

                try (RandomAccessFile raf = new RandomAccessFile(f.toFile(), "rw")) {
                    if (raf.length() < 8192) continue;
                    byte[] h = new byte[8192];
                    raf.readFully(h);
                    boolean changed = false;
                    List<NbtCompound> pets = new ArrayList<>();
                    for (int i = 0; i < 1024; i++) {
                        int o = i * 4;
                        if ((h[o] | h[o + 1] | h[o + 2] | h[o + 3]) == 0) continue;
                        int chx = rx * 32 + (i & 31), chz = rz * 32 + (i >> 5);
                        double dx = chx * 16 + 8 - cx, dz = chz * 16 + 8 - cz;
                        if (Math.hypot(dx, dz) > r) {
                            if (petsRoot != null) PetRescue.collect(raf, h, i, pets);
                            for (int b = 0; b < 4; b++) { h[o + b] = 0; h[4096 + o + b] = 0; }
                            changed = true;
                            cleared++;
                        } else empty = false;
                    }

                    if (petsRoot != null) PetRescue.save(petsRoot, pets);
                    if (changed) { raf.seek(0); raf.write(h); }
                }
                if (empty) Files.delete(f);
            }
        }
        return cleared;
    }
}
