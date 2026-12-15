package dev.cjber.zombiegolems.registry;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.entity.ZombieGolemEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
  public static final EntityType<ZombieGolemEntity> ZOMBIE_GOLEM =
      Registry.register(
          Registries.ENTITY_TYPE,
          ZombieGolems.id("zombie_golem"),
          EntityType.Builder.create(ZombieGolemEntity::new, SpawnGroup.MONSTER)
              .dimensions(1.4F, 2.7F)
              .maxTrackingRange(10)
              .build("zombie_golem"));

  private ModEntities() {}

  public static void register() {
    FabricDefaultAttributeRegistry.register(
        ZOMBIE_GOLEM, ZombieGolemEntity.createZombieGolemAttributes());
  }
}
