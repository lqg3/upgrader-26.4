package net.execheinz.upgrader;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab.Builder;

public final class UpgraderCreativeTab {
   public static Builder configure(Builder builder) {
      return builder.title(Component.translatable("itemGroup.upgrader.main")).icon(() -> UpgraderRegistry.upgraderItem.getDefaultInstance());
   }

   private UpgraderCreativeTab() {
   }
}
