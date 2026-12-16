package net.execheinz.upgrader.network;

import net.minecraft.network.FriendlyByteBuf;

public record ClientboundUpgraderSyncPacket(String targetId, int targetCount, long inputValue, long targetValue, float chance, int cooldownSeconds) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.targetId, 256);
      buf.writeVarInt(this.targetCount);
      buf.writeVarLong(this.inputValue);
      buf.writeVarLong(this.targetValue);
      buf.writeFloat(this.chance);
      buf.writeVarInt(this.cooldownSeconds);
   }

   public static ClientboundUpgraderSyncPacket decode(FriendlyByteBuf buf) {
      return new ClientboundUpgraderSyncPacket(buf.readUtf(256), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readFloat(), buf.readVarInt());
   }
}
