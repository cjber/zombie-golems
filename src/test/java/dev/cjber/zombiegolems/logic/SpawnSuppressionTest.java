package dev.cjber.zombiegolems.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpawnSuppressionTest {
  @Test
  void cancelsRollsBelowSuppressionChance() {
    assertTrue(SpawnSuppression.cancelsSpawn(0.0, 0.75));
    assertTrue(SpawnSuppression.cancelsSpawn(0.74, 0.75));
    assertFalse(SpawnSuppression.cancelsSpawn(0.75, 0.75));
    assertFalse(SpawnSuppression.cancelsSpawn(0.9, 0.75));
  }

  @Test
  void fullSuppressionCancelsEveryRoll() {
    assertTrue(SpawnSuppression.cancelsSpawn(0.0, 1.0));
    assertTrue(SpawnSuppression.cancelsSpawn(0.999, 1.0));
    assertFalse(SpawnSuppression.cancelsSpawn(1.0, 1.0));
  }

  @Test
  void unusedChanceNeverCancels() {
    assertFalse(SpawnSuppression.cancelsSpawn(0.0, 0.0));
    assertFalse(SpawnSuppression.cancelsSpawn(-0.1, 0.75));
  }
}
