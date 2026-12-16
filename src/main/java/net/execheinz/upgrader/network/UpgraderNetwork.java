package net.execheinz.upgrader.network;

import net.minecraft.server.level.ServerPlayer;

public final class UpgraderNetwork {
   private static UpgraderNetwork.Sender sender = new UpgraderNetwork.Sender() {
      @Override
      public void toClient(ServerPlayer player, Object message) {
      }

      @Override
      public void toServer(Object message) {
      }
   };

   public static void bind(UpgraderNetwork.Sender platform) {
      sender = platform;
   }

   public static void toClient(ServerPlayer player, Object message) {
      sender.toClient(player, message);
   }

   public static void toServer(Object message) {
      sender.toServer(message);
   }

   private UpgraderNetwork() {
   }

   public interface Sender {
      void toClient(ServerPlayer var1, Object var2);

      void toServer(Object var1);
   }
}
