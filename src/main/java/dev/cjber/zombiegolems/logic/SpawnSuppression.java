package dev.cjber.zombiegolems.logic;

public final class SpawnSuppression {
  private SpawnSuppression() {}

  public static boolean cancelsSpawn(double roll, double chance) {
    return roll >= 0.0 && roll < chance;
  }
}
