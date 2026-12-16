package net.execheinz.upgrader.network;

import java.util.HashMap;
import java.util.Map;
import net.execheinz.upgrader.ConfigSnapshot;
import net.minecraft.network.FriendlyByteBuf;

public record ClientboundConfigPacket(boolean canEdit, ConfigSnapshot config, Map<String, Double> basePrices) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.canEdit);
      this.config.write(buf);
      ConfigSnapshot.writeMap(buf, this.basePrices);
   }

   public static ClientboundConfigPacket decode(FriendlyByteBuf buf) {
      boolean canEdit = buf.readBoolean();
      ConfigSnapshot config = ConfigSnapshot.read(buf);
      Map<String, Double> prices = new HashMap<>();
      ConfigSnapshot.readMap(buf, prices);
      return new ClientboundConfigPacket(canEdit, config, prices);
   }
}
