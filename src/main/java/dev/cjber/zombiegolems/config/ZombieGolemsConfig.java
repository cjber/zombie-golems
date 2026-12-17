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
  public double golemMaxHealth = 100.0;
  public double golemAttackDamage = 15.0;
  public double golemMovementSpeed = 0.25;
  public double coreRadius = 32.0;
  public double coreSpawnReduction = 0.75;
  public int cureTicks = 3600;
  public double ironGolemInfectionChance = 0.5;
  public boolean golemsInfectVillagers = true;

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
      config.sanitize();
      save(path, config);
      return config;
    } catch (IOException | JsonParseException e) {
      ZombieGolems.LOGGER.warn("Could not read {}, using defaults without overwriting", path, e);
      return new ZombieGolemsConfig();
    }
  }

  public void sanitize() {
    spawnIntervalTicks = clamp(spawnIntervalTicks, 1, 72000);
    villagerScanRadius = bounded(villagerScanRadius, 16.0, 1.0, 64.0);
    baseSpawnChance = bounded(baseSpawnChance, 0.01, 0.0, 1.0);
    perExtraVillagerChance = bounded(perExtraVillagerChance, 0.01, 0.0, 1.0);
    maxSpawnChance = bounded(maxSpawnChance, 0.10, 0.0, 1.0);
    maxGolemsNearby = clamp(maxGolemsNearby, 0, 64);
    golemCheckRadius = bounded(golemCheckRadius, 32.0, 1.0, 128.0);
    golemMaxHealth = bounded(golemMaxHealth, 100.0, 1.0, 2048.0);
    golemAttackDamage = bounded(golemAttackDamage, 15.0, 0.0, 1024.0);
    golemMovementSpeed = bounded(golemMovementSpeed, 0.25, 0.01, 2.0);
    coreRadius = bounded(coreRadius, 32.0, 1.0, 128.0);
    coreSpawnReduction = bounded(coreSpawnReduction, 0.75, 0.0, 1.0);
    cureTicks = clamp(cureTicks, 1, 72000);
    ironGolemInfectionChance = bounded(ironGolemInfectionChance, 0.5, 0.0, 1.0);
  }

  private static int clamp(int value, int min, int max) {
    return Math.max(min, Math.min(max, value));
  }

  private static double bounded(double value, double fallback, double min, double max) {
    if (!Double.isFinite(value)) {
      return fallback;
    }
    return Math.max(min, Math.min(max, value));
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
