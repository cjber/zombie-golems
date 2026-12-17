package dev.cjber.zombiegolems.mixin;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import dev.cjber.zombiegolems.logic.SpawnSuppression;
import dev.cjber.zombiegolems.server.InfectedCoreSuppression;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cancels natural monster spawns near players carrying an Infected Core. Fabric API has no event
 * that can veto a spawn at the point where vanilla has already chosen the position, so this hooks
 * the narrow {@code SpawnHelper.canSpawn} check instead.
 */
@Mixin(SpawnHelper.class)
public abstract class SpawnHelperMixin {
  @Inject(method = "canSpawn", at = @At("RETURN"), cancellable = true)
  private static void zombiegolems$suppressHostileSpawns(
      ServerWorld world,
      SpawnGroup group,
      StructureAccessor structureAccessor,
      ChunkGenerator chunkGenerator,
      SpawnSettings.SpawnEntry spawnEntry,
      BlockPos.Mutable pos,
      double squaredDistance,
      CallbackInfoReturnable<Boolean> cir) {
    if (!cir.getReturnValue() || group != SpawnGroup.MONSTER) {
      return;
    }
    ZombieGolemsConfig config = ZombieGolems.config();
    double suppression =
        InfectedCoreSuppression.suppressionChance(
            world, pos, config.coreRadius, config.coreSpawnReduction);
    if (SpawnSuppression.cancelsSpawn(world.random.nextDouble(), suppression)) {
      cir.setReturnValue(false);
    }
  }
}
