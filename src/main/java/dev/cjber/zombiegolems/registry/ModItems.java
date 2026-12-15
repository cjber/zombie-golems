package dev.cjber.zombiegolems.registry;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.item.InfectedCoreItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
  public static final Item INFECTED_CORE =
      Registry.register(
          Registries.ITEM,
          ZombieGolems.id("infected_core"),
          new InfectedCoreItem(new Item.Settings().maxCount(16)));

  public static final Item ZOMBIE_GOLEM_SPAWN_EGG =
      Registry.register(
          Registries.ITEM,
          ZombieGolems.id("zombie_golem_spawn_egg"),
          new SpawnEggItem(ModEntities.ZOMBIE_GOLEM, 0x4F7A3A, 0x1B2E1A, new Item.Settings()));

  private ModItems() {}

  public static void register() {
    ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS)
        .register(entries -> entries.add(INFECTED_CORE));
    ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
        .register(entries -> entries.add(ZOMBIE_GOLEM_SPAWN_EGG));
  }
}
