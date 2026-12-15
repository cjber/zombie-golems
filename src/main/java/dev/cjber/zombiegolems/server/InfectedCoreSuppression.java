package dev.cjber.zombiegolems.server;

import dev.cjber.zombiegolems.logic.SpawnSuppression;
import dev.cjber.zombiegolems.registry.ModItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class InfectedCoreSuppression {
  private InfectedCoreSuppression() {}

  public static boolean hasInfectedCore(PlayerEntity player) {
    return player.getInventory().contains(stack -> stack.isOf(ModItems.INFECTED_CORE));
  }

  public static double suppressionChance(
      ServerWorld world, BlockPos pos, double radius, double reduction) {
    if (reduction <= 0.0) {
      return 0.0;
    }
    double radiusSquared = radius * radius;
    double x = pos.getX() + 0.5;
    double y = pos.getY() + 0.5;
    double z = pos.getZ() + 0.5;
    for (ServerPlayerEntity player : world.getPlayers()) {
      if (!player.isAlive() || player.isSpectator()) {
        continue;
      }
      if (player.squaredDistanceTo(x, y, z) > radiusSquared) {
        continue;
      }
      if (hasInfectedCore(player)) {
        return Math.min(1.0, reduction);
      }
    }
    return 0.0;
  }

  public static boolean shouldCancel(
      ServerWorld world, BlockPos pos, double roll, double radius, double reduction) {
    return SpawnSuppression.cancelsSpawn(roll, suppressionChance(world, pos, radius, reduction));
  }
}
