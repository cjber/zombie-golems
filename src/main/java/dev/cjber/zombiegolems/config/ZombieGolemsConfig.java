package dev.cjber.zombiegolems.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.cjber.zombiegolems.ZombieGolems;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class ZombieGolemsConfig {
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  public int spawnIntervalTicks = 100;
  public double villagerScanRadius = 16.0;
  public double baseSpawnChance = 0.01;
  public double perExtraVillagerChance = 0.01;
  public double maxSpawnChance = 0.10;
  public int maxGolemsNearby = 2;
  public double golemCheckRadius = 32.0;
  public double coreRadius = 32.0;
  public double coreSpawnReduction = 0.75;

  public static ZombieGolemsConfig load() {
    Path path = FabricLoader.getInstance().getConfigDir().resolve("zombiegolems.json");
    if (!Files.exists(path)) {
      ZombieGolemsConfig config = new ZombieGolemsConfig();
      save(path, config);
      return config;
    }
    try (Reader reader = Files.newBufferedReader(path)) {
      ZombieGolemsConfig loaded = GSON.fromJson(reader, ZombieGolemsConfig.class);
      ZombieGolemsConfig config = loaded != null ? loaded : new ZombieGolemsConfig();
      config.clamp();
      save(path, config);
      return config;
    } catch (IOException | JsonParseException e) {
      ZombieGolems.LOGGER.warn("Could not read {}, using defaults without overwriting", path, e);
      return new ZombieGolemsConfig();
    }
  }

  private void clamp() {
    spawnIntervalTicks = clamp(spawnIntervalTicks, 1, 72000);
    villagerScanRadius = positive(villagerScanRadius, 16.0, 1.0, 64.0);
    baseSpawnChance = probability(baseSpawnChance, 0.01, 1.0);
    perExtraVillagerChance = probability(perExtraVillagerChance, 0.01, 1.0);
    maxSpawnChance = probability(maxSpawnChance, 0.10, 1.0);
    maxGolemsNearby = clamp(maxGolemsNearby, 1, 64);
    golemCheckRadius = positive(golemCheckRadius, 32.0, 1.0, 128.0);
    coreRadius = positive(coreRadius, 32.0, 1.0, 128.0);
    coreSpawnReduction = probability(coreSpawnReduction, 0.75, 1.0);
  }

  private static int clamp(int value, int min, int max) {
    return Math.max(min, Math.min(max, value));
  }

  private static double positive(double value, double fallback, double min, double max) {
    if (!Double.isFinite(value)) {
      return fallback;
    }
    return Math.max(min, Math.min(max, value));
  }

  private static double probability(double value, double fallback, double max) {
    if (!Double.isFinite(value)) {
      return fallback;
    }
    return Math.max(0.0, Math.min(max, value));
  }

  private static void save(Path path, ZombieGolemsConfig config) {
    try {
      if (path.getParent() != null) {
        Files.createDirectories(path.getParent());
      }
      try (Writer writer = Files.newBufferedWriter(path)) {
        GSON.toJson(config, writer);
      }
    } catch (IOException e) {
      ZombieGolems.LOGGER.warn("Could not write {}", path, e);
    }
  }
}
