package net.execheinz.upgrader.network;

import java.util.Map;
import net.execheinz.upgrader.ConfigSnapshot;
import net.execheinz.upgrader.value.ItemValues;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public record ServerboundConfigRequestPacket() {
   public void encode(FriendlyByteBuf buf) {
   }

   public static ServerboundConfigRequestPacket decode(FriendlyByteBuf buf) {
      return new ServerboundConfigRequestPacket();
   }

   public void handle(ServerPlayer player) {
      if (player != null) {
         Map<String, Double> prices = ItemValues.basePrices(player.level());
         UpgraderNetwork.toClient(player, new ClientboundConfigPacket(canEdit(player), ConfigSnapshot.current(), prices));
      }
   }

   static boolean canEdit(ServerPlayer player) {
      return !ConfigSnapshot.canSave() ? false : player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
   }
}
