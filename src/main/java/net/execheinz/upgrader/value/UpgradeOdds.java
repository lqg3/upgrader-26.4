package net.execheinz.upgrader.value;

import net.execheinz.upgrader.UpgraderConfig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class UpgradeOdds {
   public static double chance(Level level, ItemStack input, Item target, int targetCount) {
      if (!input.isEmpty() && target != null && targetCount > 0) {
         double in = ItemValues.stackValue(level, input);
         double out = ItemValues.unitValue(level, target) * targetCount;
         return chance(in, out);
      } else {
         return 0.0;
      }
   }

   public static double chance(double inputValue, double targetValue) {
      if (!(inputValue <= 0.0) && !(targetValue <= 0.0)) {
         double raw = UpgraderConfig.houseEdge * inputValue / targetValue;
         return Math.max(UpgraderConfig.minChance, Math.min(UpgraderConfig.maxChance, raw));
      } else {
         return 0.0;
      }
   }

   private UpgradeOdds() {
   }
}
