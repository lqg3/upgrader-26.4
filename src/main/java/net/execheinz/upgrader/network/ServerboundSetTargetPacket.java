package net.execheinz.upgrader.network;

import net.execheinz.upgrader.Ids;
import net.execheinz.upgrader.menu.UpgraderMenu;
import net.execheinz.upgrader.value.ItemValues;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

public record ServerboundSetTargetPacket(String itemId) {
   public static ServerboundSetTargetPacket of(Item item) {
      return new ServerboundSetTargetPacket(Ids.of(item));
   }

   public static ServerboundSetTargetPacket clear() {
      return new ServerboundSetTargetPacket("");
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.itemId, 256);
   }

   public static ServerboundSetTargetPacket decode(FriendlyByteBuf buf) {
      return new ServerboundSetTargetPacket(buf.readUtf(256));
   }

   public void handle(ServerPlayer player) {
      if (player != null && player.containerMenu instanceof UpgraderMenu menu) {
         Item var4 = null;
         if (!this.itemId.isEmpty()) {
            var4 = Ids.item(this.itemId);
            if (var4 == null || ItemValues.isBlacklisted(var4)) {
               return;
            }
         }

         menu.setTarget(player, var4);
      }
   }
}
