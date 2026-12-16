package net.execheinz.upgrader.fabric;

import net.execheinz.upgrader.client.ClientPacketHandler;
import net.execheinz.upgrader.network.ServerboundConfigRequestPacket;
import net.execheinz.upgrader.network.ServerboundConfigSavePacket;
import net.execheinz.upgrader.network.ServerboundSetCountPacket;
import net.execheinz.upgrader.network.ServerboundSetTargetPacket;
import net.execheinz.upgrader.network.ServerboundStartUpgradePacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class FabricClientNetwork {
   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(
         FabricNetwork.Sync.TYPE, (payload, context) -> context.client().execute(() -> ClientPacketHandler.handleSync(payload.inner()))
      );
      ClientPlayNetworking.registerGlobalReceiver(
         FabricNetwork.Result.TYPE, (payload, context) -> context.client().execute(() -> ClientPacketHandler.handleResult(payload.inner()))
      );
      ClientPlayNetworking.registerGlobalReceiver(
         FabricNetwork.Catalog.TYPE, (payload, context) -> context.client().execute(() -> ClientPacketHandler.handleCatalog(payload.inner()))
      );
      ClientPlayNetworking.registerGlobalReceiver(
         FabricNetwork.Config.TYPE, (payload, context) -> context.client().execute(() -> ClientPacketHandler.handleConfig(payload.inner()))
      );
      FabricNetwork.bindClientDispatch(message -> {
         if (message instanceof ServerboundSetTargetPacket packet) {
            ClientPlayNetworking.send(new FabricNetwork.SetTarget(packet));
         } else if (message instanceof ServerboundSetCountPacket packet) {
            ClientPlayNetworking.send(new FabricNetwork.SetCount(packet));
         } else if (message instanceof ServerboundStartUpgradePacket packet) {
            ClientPlayNetworking.send(new FabricNetwork.StartUpgrade(packet));
         } else if (message instanceof ServerboundConfigRequestPacket packet) {
            if (ClientPlayNetworking.canSend(FabricNetwork.ConfigRequest.TYPE)) {
               ClientPlayNetworking.send(new FabricNetwork.ConfigRequest(packet));
            }
         } else if (message instanceof ServerboundConfigSavePacket packet) {
            ClientPlayNetworking.send(new FabricNetwork.ConfigSave(packet));
         }
      });
   }

   private FabricClientNetwork() {
   }
}
