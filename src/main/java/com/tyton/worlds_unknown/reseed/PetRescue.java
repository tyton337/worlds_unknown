package com.tyton.worlds_unknown.reseed;

import com.tyton.worlds_unknown.WorldsUnknown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.slf4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

public final class PetRescue {
  private static final Logger LOGGER = WorldsUnknown.LOGGER;
  private static final String FILE = "reseed_pets.nbt";

  private PetRescue() {
  }

  static void collect(RandomAccessFile raf, byte[] header, int index, List<NbtCompound> out) {
    int o = index * 4;
    int sector = ((header[o] & 0xFF) << 16) | ((header[o + 1] & 0xFF) << 8) | (header[o + 2] & 0xFF);
    try {
      raf.seek(sector * 4096L);
      int length = raf.readInt();
      int type = raf.readUnsignedByte();
      if (length <= 1 || (type & 128) != 0) return;
      byte[] data = new byte[length - 1];
      raf.readFully(data);

      InputStream in = new ByteArrayInputStream(data);
      switch (type) {
        case 1 -> in = new GZIPInputStream(in);
        case 2 -> in = new InflaterInputStream(in);
        case 3 -> {
        }
        default -> {
          return;
        }
      }
      NbtCompound chunk;
      try (DataInputStream dis = new DataInputStream(new BufferedInputStream(in))) {
        chunk = NbtIo.read(dis);
      }
      NbtList entities = chunk.getList("Entities", NbtElement.COMPOUND_TYPE);
      for (int i = 0; i < entities.size(); i++) {
        NbtCompound e = entities.getCompound(i);
        if (e.containsUuid("Owner") && e.containsUuid("UUID")) out.add(e.copy());
      }
    } catch (IOException | RuntimeException ex) {
      LOGGER.warn("Could not read a chunk while looking for pets; any pets in it will be lost", ex);
    }
  }

  static void save(Path worldRoot, List<NbtCompound> found) throws IOException {
    if (found.isEmpty()) return;
    File file = worldRoot.resolve(FILE).toFile();

    NbtList list = new NbtList();
    Set<UUID> seen = new HashSet<>();
    if (file.exists()) {
      NbtList old = NbtIo.readCompressed(file).getList("Pets", NbtElement.COMPOUND_TYPE);
      for (int i = 0; i < old.size(); i++) {
        NbtCompound e = old.getCompound(i);
        if (e.containsUuid("UUID")) seen.add(e.getUuid("UUID"));
        list.add(e);
      }
    }
    int added = 0;
    for (NbtCompound e : found) {
      if (seen.add(e.getUuid("UUID"))) {
        list.add(e);
        added++;
      }
    }
    NbtCompound data = new NbtCompound();
    data.put("Pets", list);
    NbtIo.writeCompressed(data, file);
    if (added > 0) LOGGER.info("Rescued {} pet(s) from chunks about to be reset", added);
  }

  public static void spawnPending(MinecraftServer server) {
    Path path = Reseed.root(server).resolve(FILE);
    if (!Files.exists(path)) return;
    try {
      NbtList pets = NbtIo.readCompressed(path.toFile()).getList("Pets", NbtElement.COMPOUND_TYPE);
      ServerWorld world = server.getOverworld();
      BlockPos spawn = world.getSpawnPos();
      Random rng = new Random();
      int spawned = 0;

      for (int i = 0; i < pets.size(); i++) {
        NbtCompound nbt = pets.getCompound(i);
        if (nbt.containsUuid("UUID") && world.getEntity(nbt.getUuid("UUID")) != null) continue;
        nbt.remove("Leash");

        Entity pet = EntityType.loadEntityWithPassengers(nbt, world, e -> e);
        if (pet == null) continue;

        int bx = spawn.getX() + rng.nextInt(5) - 2;
        int bz = spawn.getZ() + rng.nextInt(5) - 2;
        int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
        pet.refreshPositionAndAngles(bx + 0.5, y, bz + 0.5, pet.getYaw(), pet.getPitch());
        pet.setVelocity(Vec3d.ZERO);
        pet.fallDistance = 0;
        world.spawnNewEntityAndPassengers(pet);
        spawned++;
      }
      Files.delete(path);
      LOGGER.info("Moved {} rescued pet(s) to world spawn", spawned);
    } catch (IOException | RuntimeException e) {
      LOGGER.error("Could not spawn rescued pets; the file {} was kept so you can retry", path, e);
    }
  }
}