package dev.cjber.zombiegolems.server;

import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import dev.cjber.zombiegolems.entity.ZombieGolemEntity;
import dev.cjber.zombiegolems.logic.GolemSpawnMath;
import dev.cjber.zombiegolems.registry.ModEntities;
import dev.cjber.zombiegolems.registry.ModTags;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Difficulty;

/** Kills by infected mobs: golems become Zombie Golems and villagers become zombie villagers. */
public final class Infection {
  private Infection() {}

  public static void register(ZombieGolemsConfig config) {
    ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) ->
        afterKill(world, killer, killed, config, world.random::nextDouble));
  }

  /** Returns true when the kill produced an infected mob. */
  public static boolean afterKill(
      ServerWorld world,
      Entity killer,
      LivingEntity killed,
      ZombieGolemsConfig config,
      DoubleSupplier roll) {
    Difficulty difficulty = world.getDifficulty();
    if (difficulty == Difficulty.PEACEFUL) {
      return false;
    }
    if (killer instanceof ZombieGolemEntity
        && killed instanceof VillagerEntity villager
        && config.golemsInfectVillagers) {
      double chance = GolemSpawnMath.villagerInfectionChance(difficulty.getId());
      return GolemSpawnMath.rollsSpawn(roll.getAsDouble(), chance)
          && infectVillager(world, villager);
    }
    if (killer.getType().isIn(ModTags.GOLEM_INFECTORS)
        && killed.getType().isIn(ModTags.INFECTABLE_GOLEMS)
        && !(killed instanceof ZombieGolemEntity)) {
      return GolemSpawnMath.rollsSpawn(roll.getAsDouble(), config.ironGolemInfectionChance)
          && infectGolem(world, killed);
    }
    return false;
  }

  private static boolean infectGolem(ServerWorld world, LivingEntity golem) {
    ZombieGolemEntity infected = ModEntities.ZOMBIE_GOLEM.create(world);
    if (infected == null) {
      return false;
    }
    infected.refreshPositionAndAngles(
        golem.getX(), golem.getY(), golem.getZ(), golem.getYaw(), golem.getPitch());
    golem.discard();
    world.spawnEntity(infected);
    GolemSpawner.announceRising(world, infected.getBlockPos());
    return true;
  }

  private static boolean infectVillager(ServerWorld world, VillagerEntity villager) {
    ZombieVillagerEntity zombie = villager.convertTo(EntityType.ZOMBIE_VILLAGER, false);
    if (zombie == null) {
      return false;
    }
    zombie.initialize(
        world,
        world.getLocalDifficulty(zombie.getBlockPos()),
        SpawnReason.CONVERSION,
        new ZombieEntity.ZombieData(false, true));
    zombie.setVillagerData(villager.getVillagerData());
    zombie.setGossipData(villager.getGossip().serialize(NbtOps.INSTANCE));
    zombie.setOfferData(villager.getOffers().copy());
    zombie.setXp(villager.getExperience());
    world.syncWorldEvent(null, 1026, zombie.getBlockPos(), 0);
    return true;
  }
}
