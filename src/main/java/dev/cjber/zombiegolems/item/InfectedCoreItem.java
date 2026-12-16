package dev.cjber.zombiegolems.item;

import dev.cjber.zombiegolems.ZombieGolems;
import dev.cjber.zombiegolems.config.ZombieGolemsConfig;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class InfectedCoreItem extends Item {
  public InfectedCoreItem(Settings settings) {
    super(settings);
  }

  @Override
  public void appendTooltip(
      ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
    ZombieGolemsConfig config = ZombieGolems.config();
    tooltip.add(
        Text.translatable(
                "item.zombiegolems.infected_core.tooltip",
                Math.round(config.coreRadius),
                Math.round(config.coreSpawnReduction * 100.0))
            .formatted(Formatting.GRAY));
  }
}
