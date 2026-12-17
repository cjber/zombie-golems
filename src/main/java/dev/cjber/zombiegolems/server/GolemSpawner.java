package dev.cjber.zombiegolems.server;

import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import dev.cjber.zombiegolems.entity.ZombieGolemEntity;
import dev.cjber.zombiegolems.logic.GolemSpawnMath;
import dev.cjber.zombiegolems.registry.ModEntities;
import dev.cjber.zombiegolems.registry.ModTags;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.TypeFilter;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;

public final class GolemSpawner {
  private static final int SPAWN_ATTEMPTS = 64;

  private GolemSpawner() {}

  public static void register(ZombieGolemsConfig config) {
    ServerTickEvents.END_WORLD_TICK.register(world -> {
      if (world.getTime() % config.spawnIntervalTicks != 0) {
        return;
      }
      runCycle(world, config, world.random::nextDouble);
    });
  }

  public static void runCycle(
      ServerWorld world, ZombieGolemsConfig config, DoubleSupplier rollSupplier) {
    if (world.getDifficulty() == Difficulty.PEACEFUL
        || world.getPlayers().isEmpty()
        || !world.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)) {
      return;
    }
    List<? extends MobEntity> villagers =
        world.getEntitiesByType(TypeFilter.instanceOf(MobEntity.class), GolemSpawner::canRaise);
    for (MobEntity villager : villagers) {
      trySpawn(world, villager, config, rollSupplier.getAsDouble());
    }
  }

  /** A living, adult mob from the golem_raisers tag that is not turning into something else. */
  public static boolean canRaise(MobEntity mob) {
    return mob.isAlive()
        && !mob.isBaby()
        && mob.getType().isIn(ModTags.GOLEM_RAISERS)
        && !(mob instanceof ZombieVillagerEntity zombieVillager && zombieVillager.isConverting());
  }

  public static boolean trySpawn(
      ServerWorld world, MobEntity villager, ZombieGolemsConfig config, double roll) {
    if (world.getDifficulty() == Difficulty.PEACEFUL || !canRaise(villager)) {
      return false;
    }
    int nearbyVillagers = countNearbyVillagers(world, villager, config.villagerScanRadius);
    double chance =
        GolemSpawnMath.spawnChance(
            nearbyVillagers,
            config.baseSpawnChance,
            config.perExtraVillagerChance,
            config.maxSpawnChance);
    if (!GolemSpawnMath.rollsSpawn(roll, chance)) {
      return false;
    }
    int nearbyGolems = countNearbyGolems(world, villager, config.golemCheckRadius);
    if (!GolemSpawnMath.underCap(nearbyGolems, config.maxGolemsNearby)) {
      return false;
    }
    ZombieGolemEntity golem = ModEntities.ZOMBIE_GOLEM.create(world);
    if (golem == null) {
      return false;
    }
    BlockPos spawnPos = findSpawnPos(world, villager, golem);
    if (spawnPos == null) {
      return false;
    }
    if (!world.spawnEntity(golem)) {
      return false;
    }
    announceRising(world, spawnPos);
    return true;
  }

  /** The sound and smoke that mark a Zombie Golem rising at a position. */
  public static void announceRising(ServerWorld world, BlockPos pos) {
    world.playSound(
        null, pos, SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED, SoundCategory.HOSTILE, 1.0F, 0.8F);
    world.spawnParticles(
        ParticleTypes.LARGE_SMOKE,
        pos.getX() + 0.5,
        pos.getY() + 1.0,
        pos.getZ() + 0.5,
        24,
        0.5,
        1.0,
        0.5,
        0.02);
  }

  public static int countNearbyVillagers(ServerWorld world, MobEntity villager, double radius) {
    double radiusSquared = radius * radius;
    return world
        .getEntitiesByClass(
            MobEntity.class,
            villager.getBoundingBox().expand(radius),
            other -> canRaise(other) && other.squaredDistanceTo(villager) <= radiusSquared)
        .size();
  }

  public static int countNearbyGolems(ServerWorld world, MobEntity villager, double radius) {
    double radiusSquared = radius * radius;
    return world
        .getEntitiesByType(
            ModEntities.ZOMBIE_GOLEM,
            golem -> golem.isAlive() && golem.squaredDistanceTo(villager) <= radiusSquared)
        .size();
  }

  private static BlockPos findSpawnPos(
      ServerWorld world, MobEntity villager, ZombieGolemEntity golem) {
    BlockPos origin = villager.getBlockPos();
    Random random = world.random;
    for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
      int dx = random.nextInt(9) - 4;
      int dz = random.nextInt(9) - 4;
      if (dx * dx + dz * dz < 4) {
        continue;
      }
      int x = origin.getX() + dx;
      int z = origin.getZ() + dz;
      for (int dy = 1; dy >= -4; dy--) {
        BlockPos pos = new BlockPos(x, origin.getY() + dy, z);
        if (!world.getBlockState(pos).isAir()
            || !world.getBlockState(pos.up()).isAir()
            || !world.getBlockState(pos.up(2)).isAir()) {
          continue;
        }
        BlockPos below = pos.down();
        BlockState belowState = world.getBlockState(below);
        if (!belowState.isSolidBlock(world, below)) {
          continue;
        }
        golem.refreshPositionAndAngles(
            pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        if (golem.canSpawn(world) && world.isSpaceEmpty(golem)) {
          return pos;
        }
      }
    }
    return null;
  }
}
