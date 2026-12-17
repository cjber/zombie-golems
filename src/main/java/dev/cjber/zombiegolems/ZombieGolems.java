package dev.cjber.zombiegolems;

import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import dev.cjber.zombiegolems.registry.ModEntities;
import dev.cjber.zombiegolems.registry.ModItems;
import dev.cjber.zombiegolems.server.GolemSpawner;
import dev.cjber.zombiegolems.server.Infection;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ZombieGolems implements ModInitializer {
  public static final String MOD_ID = "zombiegolems";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
  private static ZombieGolemsConfig config = new ZombieGolemsConfig();

  public static Identifier id(String path) {
    return Identifier.of(MOD_ID, path);
  }

  public static ZombieGolemsConfig config() {
    return config;
  }

  @Override
  public void onInitialize() {
    config = ZombieGolemsConfig.load();
    ModEntities.register();
    ModItems.register();
    GolemSpawner.register(config);
    Infection.register(config);
  }
}
