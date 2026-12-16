package net.execheinz.upgrader.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record ClientboundCatalogPacket(List<String> itemIds, List<Long> values) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.itemIds.size());

      for (int i = 0; i < this.itemIds.size(); i++) {
         buf.writeUtf(this.itemIds.get(i), 256);
         buf.writeVarLong(this.values.get(i));
      }
   }

   public static ClientboundCatalogPacket decode(FriendlyByteBuf buf) {
      int size = buf.readVarInt();
      List<String> ids = new ArrayList<>(size);
      List<Long> values = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         ids.add(buf.readUtf(256));
         values.add(buf.readVarLong());
      }

      return new ClientboundCatalogPacket(ids, values);
   }
}
