package net.execheinz.upgrader.network;

import net.execheinz.upgrader.menu.UpgraderMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record ServerboundStartUpgradePacket() {
   public void encode(FriendlyByteBuf buf) {
   }

   public static ServerboundStartUpgradePacket decode(FriendlyByteBuf buf) {
      return new ServerboundStartUpgradePacket();
   }

   public void handle(ServerPlayer player) {
      if (player != null) {
         if (player.containerMenu instanceof UpgraderMenu menu) {
            menu.startUpgrade(player);
         }
      }
   }
}
