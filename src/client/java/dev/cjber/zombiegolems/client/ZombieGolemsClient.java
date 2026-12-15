package dev.cjber.zombiegolems.client;

import dev.cjber.zombiegolems.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class ZombieGolemsClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    EntityRendererRegistry.register(ModEntities.ZOMBIE_GOLEM, ZombieGolemRenderer::new);
  }
}
