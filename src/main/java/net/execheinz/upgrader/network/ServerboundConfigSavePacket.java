package net.execheinz.upgrader.network;

import net.execheinz.upgrader.ConfigSnapshot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record ServerboundConfigSavePacket(ConfigSnapshot config) {
   private static final Logger LOGGER = LoggerFactory.getLogger("upgrader");
   public static final int MAX_SIZE = 30000;

   public void encode(FriendlyByteBuf buf) {
      this.config.write(buf);
   }

   public static ServerboundConfigSavePacket decode(FriendlyByteBuf buf) {
      return new ServerboundConfigSavePacket(ConfigSnapshot.read(buf));
   }

   public void handle(ServerPlayer player) {
      if (player != null) {
         if (!ServerboundConfigRequestPacket.canEdit(player)) {
            player.sendSystemMessage(Component.translatable("config.upgrader.server.denied"));
         } else {
            this.config.sanitize();
            this.config.save();
            LOGGER.info("{} changed the Upgrader settings from the in-game config screen", player.getName().getString());
            player.sendSystemMessage(Component.translatable("config.upgrader.server.saved"));
         }
      }
   }
}
