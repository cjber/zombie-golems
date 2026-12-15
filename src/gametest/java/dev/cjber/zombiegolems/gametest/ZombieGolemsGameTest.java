package dev.cjber.zombiegolems.gametest;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import dev.cjber.zombiegolems.entity.ZombieGolemEntity;
import dev.cjber.zombiegolems.logic.GolemSpawnMath;
import dev.cjber.zombiegolems.logic.SpawnSuppression;
import dev.cjber.zombiegolems.registry.ModEntities;
import dev.cjber.zombiegolems.registry.ModItems;
import dev.cjber.zombiegolems.server.GolemSpawner;
import dev.cjber.zombiegolems.server.InfectedCoreSuppression;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;

public class ZombieGolemsGameTest implements FabricGameTest {
  private static void buildFloor(TestContext context) {
    for (int x = 0; x < 8; x++) {
      for (int z = 0; z < 8; z++) {
        context.setBlockState(x, 0, z, Blocks.STONE);
      }
    }
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
  public void groupOfZombieVillagersRaisesAZombieGolem(TestContext context) {
    buildFloor(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    for (ZombieGolemEntity existing :
        world.getEntitiesByType(ModEntities.ZOMBIE_GOLEM, golem -> true)) {
      existing.discard();
    }
    ZombieVillagerEntity first = context.spawnMob(EntityType.ZOMBIE_VILLAGER, 3, 1, 3);
    context.spawnMob(EntityType.ZOMBIE_VILLAGER, 2, 1, 3);
    context.spawnMob(EntityType.ZOMBIE_VILLAGER, 4, 1, 3);
    context.spawnMob(EntityType.ZOMBIE_VILLAGER, 3, 1, 2);
    context.spawnMob(EntityType.ZOMBIE_VILLAGER, 3, 1, 4);
    ZombieGolemsConfig config = ZombieGolems.config();
    int villagers = GolemSpawner.countNearbyVillagers(world, first, config.villagerScanRadius);
    if (villagers != 5) {
      throw new AssertionError("expected 5 nearby zombie villagers, got " + villagers);
    }
    double chance =
        GolemSpawnMath.spawnChance(
            villagers,
            config.baseSpawnChance,
            config.perExtraVillagerChance,
            config.maxSpawnChance);
    if (!(chance > config.baseSpawnChance)) {
      throw new AssertionError("a group should raise the spawn chance, got " + chance);
    }
    if (!GolemSpawner.trySpawn(world, first, config, 0.0)) {
      throw new AssertionError("zombie golem did not spawn beside the group");
    }
    int golems = GolemSpawner.countNearbyGolems(world, first, config.golemCheckRadius);
    if (golems != 1) {
      throw new AssertionError("expected 1 zombie golem nearby, got " + golems);
    }
    if (GolemSpawner.trySpawn(world, first, config, 1.0)) {
      throw new AssertionError("a roll above the spawn chance should not spawn a golem");
    }
    ZombieGolemEntity golem =
        world
            .getEntitiesByType(
                ModEntities.ZOMBIE_GOLEM,
                candidate -> candidate.isAlive() && candidate.squaredDistanceTo(first) <= 64.0)
            .stream()
            .findFirst()
            .orElseThrow(() -> new AssertionError("spawned zombie golem is missing"));
    if (!(golem instanceof Monster)) {
      throw new AssertionError("zombie golem should be a hostile monster");
    }
    if (golem.getMaxHealth() != 100.0F) {
      throw new AssertionError("unexpected zombie golem max health " + golem.getMaxHealth());
    }
    if (!Registries.ENTITY_TYPE.getId(ModEntities.ZOMBIE_GOLEM).getPath().equals("zombie_golem")) {
      throw new AssertionError("zombie golem entity id is wrong");
    }
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
  public void zombieGolemDropsAnInfectedCore(TestContext context) {
    buildFloor(context);
    ServerWorld world = context.getWorld();
    for (ItemEntity existing :
        world.getEntitiesByType(
            EntityType.ITEM, item -> item.getStack().isOf(ModItems.INFECTED_CORE))) {
      existing.discard();
    }
    ZombieGolemEntity golem = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 3, 1, 3);
    BlockPos deathPos = golem.getBlockPos();
    golem.kill();
    int cores = 0;
    for (ItemEntity item :
        world.getEntitiesByType(
            EntityType.ITEM, entity -> entity.getStack().isOf(ModItems.INFECTED_CORE))) {
      if (item.getBlockPos().getSquaredDistance(deathPos) <= 16.0) {
        cores += item.getStack().getCount();
      }
    }
    if (cores != 1) {
      throw new AssertionError("expected 1 infected core drop, got " + cores);
    }
    context.complete();
  }

  @SuppressWarnings("removal")
  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
  public void infectedCoreInInventoryCutsHostileSpawns(TestContext context) {
    buildFloor(context);
    ServerWorld world = context.getWorld();
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
    BlockPos target = player.getBlockPos();
    player.getInventory().clear();
    if (InfectedCoreSuppression.hasInfectedCore(player)) {
      throw new AssertionError("a new player should not carry an infected core");
    }
    if (InfectedCoreSuppression.suppressionChance(world, target, 32.0, 0.75) != 0.0) {
      throw new AssertionError("spawns should not be suppressed without a core");
    }
    player.giveItemStack(new ItemStack(ModItems.INFECTED_CORE));
    if (!InfectedCoreSuppression.hasInfectedCore(player)) {
      throw new AssertionError("player should carry the infected core");
    }
    double suppression = InfectedCoreSuppression.suppressionChance(world, target, 32.0, 0.75);
    if (Math.abs(suppression - 0.75) > 1.0e-9) {
      throw new AssertionError("expected 0.75 spawn suppression, got " + suppression);
    }
    if (!SpawnSuppression.cancelsSpawn(0.5, suppression)) {
      throw new AssertionError("a roll under the suppression chance should be cancelled");
    }
    if (SpawnSuppression.cancelsSpawn(0.8, suppression)) {
      throw new AssertionError("a roll above the suppression chance should be allowed");
    }
    context.complete();
  }
}
