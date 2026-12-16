package net.execheinz.upgrader.fabric;

import net.execheinz.upgrader.ConfigSnapshot;
import net.execheinz.upgrader.Upgrader;
import net.execheinz.upgrader.UpgraderCreativeTab;
import net.execheinz.upgrader.UpgraderRegistry;
import net.execheinz.upgrader.item.UpgraderItem;
import net.execheinz.upgrader.menu.UpgraderMenu;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public class UpgraderFabric implements ModInitializer {
   public void onInitialize() {
      FabricConfig.load();
      ConfigSnapshot.bindSaver(FabricConfig::save);
      Identifier id = FabricNetwork.id("upgrader");
      UpgraderRegistry.upgraderItem = (Item)Registry.register(
         BuiltInRegistries.ITEM, id, new UpgraderItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id)))
      );
      UpgraderRegistry.menuType = (MenuType<UpgraderMenu>)Registry.register(
         BuiltInRegistries.MENU, id, new MenuType(UpgraderMenu::new, FeatureFlags.VANILLA_SET)
      );
      UpgraderRegistry.menuOpener = UpgraderFabric.ServerPlayerMenuOpener::open;
      FabricNetwork.registerCommon();
      Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, UpgraderCreativeTab.configure(FabricCreativeModeTab.builder()).build());
      CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, id))
         .register((ModifyOutput)output -> output.accept(UpgraderRegistry.upgraderItem));
      Upgrader.init();
   }

   private static final class ServerPlayerMenuOpener {
      static void open(ServerPlayer player, MenuProvider provider) {
         player.openMenu(provider);
      }
   }
}
