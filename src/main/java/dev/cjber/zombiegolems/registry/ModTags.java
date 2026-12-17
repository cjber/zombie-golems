package dev.cjber.zombiegolems.registry;

import dev.cjber.zombiegolems.ZombieGolems;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

/** Tags a data pack can edit so other mods' mobs and items opt in or out. */
public final class ModTags {
  /** Mobs that can raise a Zombie Golem when they gather in a group. */
  public static final TagKey<EntityType<?>> GOLEM_RAISERS = entity("golem_raisers");

  /** Mobs whose kills turn an infectable golem into a Zombie Golem. */
  public static final TagKey<EntityType<?>> GOLEM_INFECTORS = entity("golem_infectors");

  /** Golems that become a Zombie Golem when an infector kills them. */
  public static final TagKey<EntityType<?>> INFECTABLE_GOLEMS = entity("infectable_golems");

  /** Items that cure a weakened Zombie Golem. */
  public static final TagKey<Item> GOLEM_CURES =
      TagKey.of(RegistryKeys.ITEM, ZombieGolems.id("golem_cures"));

  private ModTags() {}

  private static TagKey<EntityType<?>> entity(String path) {
    return TagKey.of(RegistryKeys.ENTITY_TYPE, ZombieGolems.id(path));
  }
}
