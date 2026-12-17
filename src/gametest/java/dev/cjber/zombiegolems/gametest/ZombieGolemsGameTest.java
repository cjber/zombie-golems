package dev.cjber.zombiegolems.gametest;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import dev.cjber.zombiegolems.entity.ZombieGolemEntity;
import dev.cjber.zombiegolems.logic.GolemSpawnMath;
import dev.cjber.zombiegolems.logic.SpawnSuppression;
import dev.cjber.zombiegolems.registry.ModEntities;
import dev.cjber.zombiegolems.registry.ModItems;
import dev.cjber.zombiegolems.registry.ModTags;
import dev.cjber.zombiegolems.server.GolemSpawner;
import dev.cjber.zombiegolems.server.InfectedCoreSuppression;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;

public class ZombieGolemsGameTest implements FabricGameTest {
  private static void buildFloor(TestContext context) {
    for (int x = 0; x < 8; x++) {
      for (int z = 0; z < 8; z++) {
        context.setBlockState(x, 0, z, Blocks.STONE);
      }
    }
  }

  private static void clearTestEntities(TestContext context) {
    context.killAllEntities(ZombieGolemEntity.class);
    context.killAllEntities(IronGolemEntity.class);
    context.killAllEntities(ZombieVillagerEntity.class);
    context.killAllEntities(VillagerEntity.class);
    context.killAllEntities(ItemEntity.class);
  }

  private static int countNearbyDrops(ServerWorld world, BlockPos deathPos, Item item) {
    int count = 0;
    for (ItemEntity entity :
        world.getEntitiesByType(EntityType.ITEM, itemEntity -> itemEntity.getStack().isOf(item))) {
      if (entity.getBlockPos().getSquaredDistance(deathPos) <= 16.0) {
        count += entity.getStack().getCount();
      }
    }
    return count;
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_group")
  public void groupOfZombieVillagersRaisesAZombieGolem(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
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
    if (Math.abs(golem.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) - 15.0) > 1.0e-9) {
      throw new AssertionError(
          "unexpected zombie golem attack damage "
              + golem.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE));
    }
    if (Math.abs(golem.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE) - 1.0)
        > 1.0e-9) {
      throw new AssertionError("zombie golem should have iron golem knockback resistance");
    }
    if (!Registries.ENTITY_TYPE.getId(ModEntities.ZOMBIE_GOLEM).getPath().equals("zombie_golem")) {
      throw new AssertionError("zombie golem entity id is wrong");
    }
    clearTestEntities(context);
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_cap")
  public void zombieGolemStopsAtTheNearbyCap(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    ZombieVillagerEntity villager = context.spawnMob(EntityType.ZOMBIE_VILLAGER, 3, 1, 3);
    ZombieGolemsConfig config = ZombieGolems.config();
    context.spawnMob(ModEntities.ZOMBIE_GOLEM, 2, 1, 2);
    context.spawnMob(ModEntities.ZOMBIE_GOLEM, 4, 1, 2);
    int golems = GolemSpawner.countNearbyGolems(world, villager, config.golemCheckRadius);
    if (golems < config.maxGolemsNearby) {
      throw new AssertionError("expected the golem cap to be reached, got " + golems);
    }
    if (GolemSpawner.trySpawn(world, villager, config, 0.0)) {
      throw new AssertionError("a zombie golem rose past the nearby cap");
    }
    clearTestEntities(context);
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_peaceful")
  public void peacefulDifficultyStopsGolemRising(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    ZombieVillagerEntity villager = context.spawnMob(EntityType.ZOMBIE_VILLAGER, 3, 1, 3);
    world.getServer().setDifficulty(Difficulty.PEACEFUL, true);
    boolean spawned = GolemSpawner.trySpawn(world, villager, ZombieGolems.config(), 0.0);
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    if (spawned) {
      throw new AssertionError("a zombie golem rose in peaceful difficulty");
    }
    clearTestEntities(context);
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_baby")
  public void babyZombieVillagersDoNotRaiseGolems(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    ZombieVillagerEntity baby = context.spawnMob(EntityType.ZOMBIE_VILLAGER, 3, 1, 3);
    baby.setBaby(true);
    if (GolemSpawner.trySpawn(world, baby, ZombieGolems.config(), 0.0)) {
      throw new AssertionError("a baby zombie villager raised a zombie golem");
    }
    clearTestEntities(context);
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_loot")
  public void zombieGolemDropsAnInfectedCoreAndIron(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    ZombieGolemEntity golem = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 3, 1, 3);
    BlockPos deathPos = golem.getBlockPos();
    golem.kill();
    int cores = countNearbyDrops(world, deathPos, ModItems.INFECTED_CORE);
    if (cores != 1) {
      throw new AssertionError("expected 1 infected core drop, got " + cores);
    }
    int iron = countNearbyDrops(world, deathPos, Items.IRON_INGOT);
    if (iron < 2 || iron > 4) {
      throw new AssertionError("expected 2 to 4 iron ingots from a zombie golem, got " + iron);
    }
    clearTestEntities(context);
    context.complete();
  }

  @GameTest(
      templateName = EMPTY_STRUCTURE,
      tickLimit = 200,
      batchId = "zombie_golems_target_villager")
  public void zombieGolemTargetsVillagers(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    VillagerEntity villager = context.spawnMob(EntityType.VILLAGER, 5, 1, 3);
    villager.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(1000.0);
    villager.setHealth(1000.0F);
    ZombieGolemEntity golem = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 2, 1, 3);
    context.waitAndRun(
        60,
        () -> {
          if (golem.getTarget() != villager) {
            throw new AssertionError("zombie golem did not target the nearby villager");
          }
          clearTestEntities(context);
          context.complete();
        });
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200, batchId = "zombie_golems_target_iron")
  public void zombieGolemTargetsIronGolems(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    IronGolemEntity ironGolem = context.spawnMob(EntityType.IRON_GOLEM, 5, 1, 3);
    ZombieGolemEntity golem = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 2, 1, 3);
    context.waitAndRun(
        60,
        () -> {
          if (golem.getTarget() != ironGolem) {
            throw new AssertionError("zombie golem did not target the nearby iron golem");
          }
          clearTestEntities(context);
          context.complete();
        });
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_spawn_egg")
  public void spawnEggCreatesAZombieGolem(TestContext context) {
    if (!(ModItems.ZOMBIE_GOLEM_SPAWN_EGG instanceof SpawnEggItem egg)) {
      throw new AssertionError("zombie golem spawn egg is not a spawn egg item");
    }
    if (!egg.isOfSameEntityType(
        new ItemStack(ModItems.ZOMBIE_GOLEM_SPAWN_EGG), ModEntities.ZOMBIE_GOLEM)) {
      throw new AssertionError("zombie golem spawn egg points at the wrong entity");
    }
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_advancements")
  public void advancementsAreLoaded(TestContext context) {
    ServerWorld world = context.getWorld();
    if (world.getServer().getAdvancementLoader().get(Identifier.of("zombiegolems", "root"))
        == null) {
      throw new AssertionError("zombiegolems:root advancement is missing");
    }
    if (world.getServer().getAdvancementLoader().get(Identifier.of("zombiegolems", "infected_core"))
        == null) {
      throw new AssertionError("zombiegolems:infected_core advancement is missing");
    }
    context.complete();
  }

  @SuppressWarnings("removal")
  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_core")
  public void infectedCoreInInventoryCutsHostileSpawns(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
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
    if (InfectedCoreSuppression.suppressionChance(world, target.up(1000), 32.0, 0.75) != 0.0) {
      throw new AssertionError("a core should not suppress spawns outside its radius");
    }
    if (InfectedCoreSuppression.suppressionChance(world, target, 32.0, 0.0) != 0.0) {
      throw new AssertionError("zero reduction should not suppress spawns");
    }
    if (InfectedCoreSuppression.suppressionChance(world, target, 32.0, 2.0) != 1.0) {
      throw new AssertionError("suppression should never exceed full cancellation");
    }
    if (!SpawnSuppression.cancelsSpawn(0.5, suppression)) {
      throw new AssertionError("a roll under the suppression chance should be cancelled");
    }
    if (SpawnSuppression.cancelsSpawn(0.8, suppression)) {
      throw new AssertionError("a roll above the suppression chance should be allowed");
    }
    context.complete();
  }

  private static ZombieGolemEntity findZombieGolem(ServerWorld world, BlockPos near) {
    return world
        .getEntitiesByType(
            ModEntities.ZOMBIE_GOLEM,
            golem -> golem.isAlive() && golem.getBlockPos().getSquaredDistance(near) <= 36.0)
        .stream()
        .findFirst()
        .orElse(null);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_tags")
  public void tagsLetOtherModsOptIn(TestContext context) {
    if (!EntityType.ZOMBIE_VILLAGER.isIn(ModTags.GOLEM_RAISERS)) {
      throw new AssertionError("zombie villagers should be in golem_raisers");
    }
    if (EntityType.ZOMBIE.isIn(ModTags.GOLEM_RAISERS)) {
      throw new AssertionError("plain zombies should not raise golems");
    }
    for (EntityType<?> infector :
        java.util.List.of(
            EntityType.ZOMBIE,
            EntityType.HUSK,
            EntityType.DROWNED,
            EntityType.ZOMBIE_VILLAGER,
            ModEntities.ZOMBIE_GOLEM)) {
      if (!infector.isIn(ModTags.GOLEM_INFECTORS)) {
        throw new AssertionError(infector + " should be in golem_infectors");
      }
    }
    if (!EntityType.IRON_GOLEM.isIn(ModTags.INFECTABLE_GOLEMS)) {
      throw new AssertionError("iron golems should be in infectable_golems");
    }
    if (!Items.GOLDEN_APPLE.getDefaultStack().isIn(ModTags.GOLEM_CURES)
        || !Items.IRON_BLOCK.getDefaultStack().isIn(ModTags.GOLEM_CURES)
        || Items.APPLE.getDefaultStack().isIn(ModTags.GOLEM_CURES)) {
      throw new AssertionError("golem_cures should hold golden apples and iron blocks only");
    }
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_non_raiser")
  public void mobsOutsideTheRaiserTagDoNotRaiseGolems(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    ZombieEntity zombie = context.spawnMob(EntityType.ZOMBIE, 3, 1, 3);
    if (GolemSpawner.trySpawn(world, zombie, ZombieGolems.config(), 0.0)) {
      throw new AssertionError("a plain zombie raised a zombie golem");
    }
    zombie.discard();
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200, batchId = "zombie_golems_cure")
  public void weaknessAndAGoldenAppleCureAZombieGolem(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
    ZombieGolemEntity golem = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 3, 1, 3);
    BlockPos start = golem.getBlockPos();

    player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE, 2));
    player.interact(golem, Hand.MAIN_HAND);
    if (golem.isCuring()) {
      throw new AssertionError("a golden apple cured a golem that was not weakened");
    }
    golem.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 600));
    player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.APPLE));
    player.interact(golem, Hand.MAIN_HAND);
    if (golem.isCuring()) {
      throw new AssertionError("a plain apple cured a weakened golem");
    }
    ItemStack apples = new ItemStack(Items.GOLDEN_APPLE, 2);
    player.setStackInHand(Hand.MAIN_HAND, apples);
    player.interact(golem, Hand.MAIN_HAND);
    if (!golem.isCuring()) {
      throw new AssertionError("a golden apple did not start curing a weakened golem");
    }
    if (apples.getCount() != 1) {
      throw new AssertionError("curing should use one golden apple, left " + apples.getCount());
    }
    if (golem.hasStatusEffect(StatusEffects.WEAKNESS)
        || !golem.hasStatusEffect(StatusEffects.STRENGTH)) {
      throw new AssertionError("curing should swap weakness for strength like a zombie villager");
    }
    if (golem.canTarget(player)) {
      throw new AssertionError("a curing golem should stop attacking");
    }
    golem.startCuring(5);
    context.waitAndRun(
        20,
        () -> {
          if (!golem.isRemoved()) {
            throw new AssertionError("the cured zombie golem should be replaced");
          }
          if (findZombieGolem(world, start) != null) {
            throw new AssertionError("a zombie golem is still standing after the cure");
          }
          IronGolemEntity cured =
              world
                  .getEntitiesByType(
                      EntityType.IRON_GOLEM,
                      iron -> iron.getBlockPos().getSquaredDistance(start) <= 36.0)
                  .stream()
                  .findFirst()
                  .orElseThrow(() -> new AssertionError("no iron golem after the cure"));
          if (cured instanceof Monster) {
            throw new AssertionError("the cured golem should not be hostile");
          }
          clearTestEntities(context);
          context.complete();
        });
  }

  @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100, batchId = "zombie_golems_infect_iron")
  public void ironGolemKilledByAZombieBecomesAZombieGolem(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    world.getServer().setDifficulty(Difficulty.NORMAL, true);
    ZombieGolemsConfig config = ZombieGolems.config();
    double previous = config.ironGolemInfectionChance;
    try {
      config.ironGolemInfectionChance = 1.0;
      ZombieEntity zombie = context.spawnMob(EntityType.ZOMBIE, 2, 1, 2);
      IronGolemEntity iron = context.spawnMob(EntityType.IRON_GOLEM, 4, 1, 4);
      BlockPos spot = iron.getBlockPos();
      iron.damage(world.getDamageSources().mobAttack(zombie), 10000.0F);
      if (findZombieGolem(world, spot) == null) {
        throw new AssertionError("an iron golem killed by a zombie did not become a zombie golem");
      }
      if (!iron.isRemoved()) {
        throw new AssertionError("the original iron golem should be replaced");
      }
      ZombieGolemEntity infected = findZombieGolem(world, spot);
      infected.damage(world.getDamageSources().mobAttack(zombie), 10000.0F);
      if (!infected.isDead()) {
        throw new AssertionError("the zombie golem should die to the attack");
      }

      config.ironGolemInfectionChance = 0.0;
      IronGolemEntity spared = context.spawnMob(EntityType.IRON_GOLEM, 6, 1, 6);
      BlockPos sparedSpot = spared.getBlockPos();
      spared.damage(world.getDamageSources().mobAttack(zombie), 10000.0F);
      if (findZombieGolem(world, sparedSpot) != null) {
        throw new AssertionError("infection chance 0 should leave iron golems dead");
      }

      config.ironGolemInfectionChance = 1.0;
      IronGolemEntity other = context.spawnMob(EntityType.IRON_GOLEM, 6, 1, 2);
      BlockPos otherSpot = other.getBlockPos();
      other.damage(world.getDamageSources().magic(), 10000.0F);
      if (findZombieGolem(world, otherSpot) != null) {
        throw new AssertionError("an iron golem killed by something else became a zombie golem");
      }
    } finally {
      config.ironGolemInfectionChance = previous;
    }
    clearTestEntities(context);
    context.complete();
  }

  @GameTest(
      templateName = EMPTY_STRUCTURE,
      tickLimit = 100,
      batchId = "zombie_golems_infect_villager")
  public void villagerKilledByAZombieGolemBecomesAZombieVillager(TestContext context) {
    buildFloor(context);
    clearTestEntities(context);
    ServerWorld world = context.getWorld();
    ZombieGolemsConfig config = ZombieGolems.config();
    ZombieGolemEntity golem = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 2, 1, 2);
    try {
      world.getServer().setDifficulty(Difficulty.EASY, true);
      VillagerEntity easy = context.spawnMob(EntityType.VILLAGER, 4, 1, 4);
      easy.damage(world.getDamageSources().mobAttack(golem), 10000.0F);
      if (!world.getEntitiesByType(EntityType.ZOMBIE_VILLAGER, z -> z.isAlive()).isEmpty()) {
        throw new AssertionError("villagers should not be infected on Easy");
      }

      world.getServer().setDifficulty(Difficulty.HARD, true);
      VillagerEntity villager = context.spawnMob(EntityType.VILLAGER, 4, 1, 4);
      BlockPos spot = villager.getBlockPos();
      villager.damage(world.getDamageSources().mobAttack(golem), 10000.0F);
      if (world
          .getEntitiesByType(
              EntityType.ZOMBIE_VILLAGER, z -> z.getBlockPos().getSquaredDistance(spot) <= 16.0)
          .isEmpty()) {
        throw new AssertionError("a villager killed by a zombie golem on Hard did not turn");
      }
      clearTestEntities(context);

      config.golemsInfectVillagers = false;
      ZombieGolemEntity second = context.spawnMob(ModEntities.ZOMBIE_GOLEM, 2, 1, 2);
      VillagerEntity spared = context.spawnMob(EntityType.VILLAGER, 4, 1, 4);
      spared.damage(world.getDamageSources().mobAttack(second), 10000.0F);
      if (!world.getEntitiesByType(EntityType.ZOMBIE_VILLAGER, z -> z.isAlive()).isEmpty()) {
        throw new AssertionError("golemsInfectVillagers=false should leave villagers dead");
      }
    } finally {
      config.golemsInfectVillagers = true;
      world.getServer().setDifficulty(Difficulty.NORMAL, true);
    }
    clearTestEntities(context);
    context.complete();
  }
}
