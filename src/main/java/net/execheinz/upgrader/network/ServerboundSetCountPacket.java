package net.execheinz.upgrader.network;

import net.execheinz.upgrader.menu.UpgraderMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record ServerboundSetCountPacket(int count) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.count);
   }

   public static ServerboundSetCountPacket decode(FriendlyByteBuf buf) {
      return new ServerboundSetCountPacket(buf.readVarInt());
   }

   public void handle(ServerPlayer player) {
      if (player != null && player.containerMenu instanceof UpgraderMenu menu) {
         menu.setCount(player, this.count);
      }
   }
}
