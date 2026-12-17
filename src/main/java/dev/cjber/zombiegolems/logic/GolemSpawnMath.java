package dev.cjber.zombiegolems.logic;

public final class GolemSpawnMath {
  private GolemSpawnMath() {}

  public static double spawnChance(
      int nearbyVillagers, double baseChance, double perExtraVillagerChance, double maxChance) {
    if (nearbyVillagers <= 0) {
      return 0.0;
    }
    double chance = baseChance + perExtraVillagerChance * (nearbyVillagers - 1);
    return Math.max(0.0, Math.min(maxChance, chance));
  }

  public static boolean rollsSpawn(double roll, double chance) {
    return roll >= 0.0 && roll < chance;
  }

  /** Vanilla zombie rule: villagers killed on Normal turn half the time, on Hard always. */
  public static double villagerInfectionChance(int difficultyId) {
    return switch (difficultyId) {
      case 2 -> 0.5;
      case 3 -> 1.0;
      default -> 0.0;
    };
  }

  public static boolean underCap(int nearbyGolems, int maxGolemsNearby) {
    return nearbyGolems < maxGolemsNearby;
  }
}
