package net.execheinz.upgrader;

import net.execheinz.upgrader.menu.UpgraderMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

public final class UpgraderRegistry {
   public static Item upgraderItem;
   public static MenuType<UpgraderMenu> menuType;
   public static UpgraderRegistry.MenuOpener menuOpener = (player, provider) -> {};

   private UpgraderRegistry() {
   }

   public interface MenuOpener {
      void open(ServerPlayer var1, MenuProvider var2);
   }
}
