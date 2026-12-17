package dev.cjber.zombiegolems.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ZombieGolemsConfigTest {
  private static final double EPSILON = 1.0e-9;

  @Test
  void defaultsSurviveSanitize() {
    ZombieGolemsConfig config = new ZombieGolemsConfig();
    config.sanitize();
    assertEquals(100, config.spawnIntervalTicks);
    assertEquals(16.0, config.villagerScanRadius, EPSILON);
    assertEquals(0.01, config.baseSpawnChance, EPSILON);
    assertEquals(0.01, config.perExtraVillagerChance, EPSILON);
    assertEquals(0.10, config.maxSpawnChance, EPSILON);
    assertEquals(2, config.maxGolemsNearby);
    assertEquals(32.0, config.golemCheckRadius, EPSILON);
    assertEquals(100.0, config.golemMaxHealth, EPSILON);
    assertEquals(15.0, config.golemAttackDamage, EPSILON);
    assertEquals(0.25, config.golemMovementSpeed, EPSILON);
    assertEquals(32.0, config.coreRadius, EPSILON);
    assertEquals(0.75, config.coreSpawnReduction, EPSILON);
    assertEquals(3600, config.cureTicks);
    assertEquals(0.5, config.ironGolemInfectionChance, EPSILON);
    assertTrue(config.golemsInfectVillagers);
  }

  @Test
  void outOfRangeValuesAreClamped() {
    ZombieGolemsConfig config = new ZombieGolemsConfig();
    config.spawnIntervalTicks = 0;
    config.villagerScanRadius = 500.0;
    config.baseSpawnChance = -1.0;
    config.perExtraVillagerChance = 4.0;
    config.maxSpawnChance = 1.5;
    config.maxGolemsNearby = -5;
    config.golemCheckRadius = 0.0;
    config.golemMaxHealth = 0.0;
    config.golemAttackDamage = -10.0;
    config.golemMovementSpeed = 99.0;
    config.coreRadius = 999.0;
    config.coreSpawnReduction = -0.5;
    config.cureTicks = 0;
    config.ironGolemInfectionChance = 3.0;
    config.sanitize();
    assertEquals(1, config.cureTicks);
    assertEquals(1.0, config.ironGolemInfectionChance, EPSILON);
    assertEquals(1, config.spawnIntervalTicks);
    assertEquals(64.0, config.villagerScanRadius, EPSILON);
    assertEquals(0.0, config.baseSpawnChance, EPSILON);
    assertEquals(1.0, config.perExtraVillagerChance, EPSILON);
    assertEquals(1.0, config.maxSpawnChance, EPSILON);
    assertEquals(0, config.maxGolemsNearby);
    assertEquals(1.0, config.golemCheckRadius, EPSILON);
    assertEquals(1.0, config.golemMaxHealth, EPSILON);
    assertEquals(0.0, config.golemAttackDamage, EPSILON);
    assertEquals(2.0, config.golemMovementSpeed, EPSILON);
    assertEquals(128.0, config.coreRadius, EPSILON);
    assertEquals(0.0, config.coreSpawnReduction, EPSILON);
  }

  @Test
  void nonFiniteValuesFallBackToDefaults() {
    ZombieGolemsConfig config = new ZombieGolemsConfig();
    config.villagerScanRadius = Double.NaN;
    config.baseSpawnChance = Double.POSITIVE_INFINITY;
    config.golemCheckRadius = Double.NEGATIVE_INFINITY;
    config.golemMaxHealth = Double.NaN;
    config.golemAttackDamage = Double.POSITIVE_INFINITY;
    config.golemMovementSpeed = Double.NaN;
    config.coreRadius = Double.NaN;
    config.coreSpawnReduction = Double.NaN;
    config.ironGolemInfectionChance = Double.NaN;
    config.sanitize();
    assertEquals(0.5, config.ironGolemInfectionChance, EPSILON);
    assertEquals(16.0, config.villagerScanRadius, EPSILON);
    assertEquals(0.01, config.baseSpawnChance, EPSILON);
    assertEquals(32.0, config.golemCheckRadius, EPSILON);
    assertEquals(100.0, config.golemMaxHealth, EPSILON);
    assertEquals(15.0, config.golemAttackDamage, EPSILON);
    assertEquals(0.25, config.golemMovementSpeed, EPSILON);
    assertEquals(32.0, config.coreRadius, EPSILON);
    assertEquals(0.75, config.coreSpawnReduction, EPSILON);
  }
}
