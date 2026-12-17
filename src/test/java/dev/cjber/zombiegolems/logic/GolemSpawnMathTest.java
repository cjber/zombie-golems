package dev.cjber.zombiegolems.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GolemSpawnMathTest {
  private static final double BASE = 0.01;
  private static final double PER_EXTRA = 0.01;
  private static final double MAX = 0.10;

  @Test
  void noNearbyVillagersNeverSpawns() {
    assertEquals(0.0, GolemSpawnMath.spawnChance(0, BASE, PER_EXTRA, MAX));
    assertEquals(0.0, GolemSpawnMath.spawnChance(-3, BASE, PER_EXTRA, MAX));
  }

  @Test
  void chanceRisesWithEachNearbyVillager() {
    assertEquals(0.01, GolemSpawnMath.spawnChance(1, BASE, PER_EXTRA, MAX), 1.0e-9);
    assertEquals(0.02, GolemSpawnMath.spawnChance(2, BASE, PER_EXTRA, MAX), 1.0e-9);
    assertEquals(0.05, GolemSpawnMath.spawnChance(5, BASE, PER_EXTRA, MAX), 1.0e-9);
  }

  @Test
  void chanceIsCapped() {
    assertEquals(MAX, GolemSpawnMath.spawnChance(50, BASE, PER_EXTRA, MAX), 1.0e-9);
  }

  @Test
  void rollBelowChanceSpawns() {
    assertTrue(GolemSpawnMath.rollsSpawn(0.0, 0.05));
    assertTrue(GolemSpawnMath.rollsSpawn(0.049, 0.05));
    assertFalse(GolemSpawnMath.rollsSpawn(0.05, 0.05));
    assertFalse(GolemSpawnMath.rollsSpawn(0.9, 0.05));
    assertFalse(GolemSpawnMath.rollsSpawn(-0.1, 0.05));
  }

  @Test
  void capCountsExistingGolems() {
    assertTrue(GolemSpawnMath.underCap(0, 2));
    assertTrue(GolemSpawnMath.underCap(1, 2));
    assertFalse(GolemSpawnMath.underCap(2, 2));
    assertFalse(GolemSpawnMath.underCap(3, 2));
    assertFalse(GolemSpawnMath.underCap(0, 0));
  }

  @Test
  void villagerInfectionFollowsTheVanillaZombieRule() {
    assertEquals(0.0, GolemSpawnMath.villagerInfectionChance(0), 0.0);
    assertEquals(0.0, GolemSpawnMath.villagerInfectionChance(1), 0.0);
    assertEquals(0.5, GolemSpawnMath.villagerInfectionChance(2), 0.0);
    assertEquals(1.0, GolemSpawnMath.villagerInfectionChance(3), 0.0);
  }
}
