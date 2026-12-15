package dev.cjber.zombiegolems.client;

import dev.cjber.zombiegolems.ZombieGolems;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.IronGolemEntityRenderer;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.util.Identifier;

public final class ZombieGolemRenderer extends IronGolemEntityRenderer {
  private static final Identifier TEXTURE =
      Identifier.of(ZombieGolems.MOD_ID, "textures/entity/zombie_golem.png");

  public ZombieGolemRenderer(EntityRendererFactory.Context context) {
    super(context);
  }

  @Override
  public Identifier getTexture(IronGolemEntity entity) {
    return TEXTURE;
  }
}
