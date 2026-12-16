package net.execheinz.upgrader.network;

import net.minecraft.network.FriendlyByteBuf;

public record ClientboundUpgradeResultPacket(boolean success, float landingAngle, int durationTicks, float chance) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.success);
      buf.writeFloat(this.landingAngle);
      buf.writeVarInt(this.durationTicks);
      buf.writeFloat(this.chance);
   }

   public static ClientboundUpgradeResultPacket decode(FriendlyByteBuf buf) {
      return new ClientboundUpgradeResultPacket(buf.readBoolean(), buf.readFloat(), buf.readVarInt(), buf.readFloat());
   }
}
