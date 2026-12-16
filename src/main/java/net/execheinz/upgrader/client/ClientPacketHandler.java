package net.execheinz.upgrader.client;

import net.execheinz.upgrader.Ids;
import net.execheinz.upgrader.client.config.UpgraderConfigScreen;
import net.execheinz.upgrader.menu.UpgraderMenu;
import net.execheinz.upgrader.network.ClientboundCatalogPacket;
import net.execheinz.upgrader.network.ClientboundConfigPacket;
import net.execheinz.upgrader.network.ClientboundUpgradeResultPacket;
import net.execheinz.upgrader.network.ClientboundUpgraderSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.Item;

public final class ClientPacketHandler {
   public static void handleCatalog(ClientboundCatalogPacket packet) {
      ClientCatalog.accept(packet);
   }

   public static void handleSync(ClientboundUpgraderSyncPacket packet) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null && minecraft.player.containerMenu instanceof UpgraderMenu menu) {
         menu.setTargetClient(resolve(packet.targetId()));
      }

      if (currentScreen() instanceof UpgraderScreen screen) {
         screen.onSync(packet);
      }
   }

   public static void handleResult(ClientboundUpgradeResultPacket packet) {
      if (currentScreen() instanceof UpgraderScreen screen) {
         screen.onResult(packet);
      }
   }

   public static void handleConfig(ClientboundConfigPacket packet) {
      if (currentScreen() instanceof UpgraderConfigScreen screen) {
         screen.onServerConfig(packet);
      }
   }

   private static Screen currentScreen() {
      return Minecraft.getInstance().gui.screen();
   }

   private static Item resolve(String id) {
      return Ids.item(id);
   }

   private ClientPacketHandler() {
   }
}
