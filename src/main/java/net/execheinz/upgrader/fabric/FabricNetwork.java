package net.execheinz.upgrader.fabric;

import net.execheinz.upgrader.network.ClientboundCatalogPacket;
import net.execheinz.upgrader.network.ClientboundConfigPacket;
import net.execheinz.upgrader.network.ClientboundUpgradeResultPacket;
import net.execheinz.upgrader.network.ClientboundUpgraderSyncPacket;
import net.execheinz.upgrader.network.ServerboundConfigRequestPacket;
import net.execheinz.upgrader.network.ServerboundConfigSavePacket;
import net.execheinz.upgrader.network.ServerboundSetCountPacket;
import net.execheinz.upgrader.network.ServerboundSetTargetPacket;
import net.execheinz.upgrader.network.ServerboundStartUpgradePacket;
import net.execheinz.upgrader.network.UpgraderNetwork;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class FabricNetwork {
   private static FabricNetwork.ClientDispatch clientDispatch = message -> {};

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("upgrader", path);
   }

   public static void registerCommon() {
      PayloadTypeRegistry.serverboundPlay().register(FabricNetwork.SetTarget.TYPE, FabricNetwork.SetTarget.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FabricNetwork.SetCount.TYPE, FabricNetwork.SetCount.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FabricNetwork.StartUpgrade.TYPE, FabricNetwork.StartUpgrade.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FabricNetwork.Sync.TYPE, FabricNetwork.Sync.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FabricNetwork.Result.TYPE, FabricNetwork.Result.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FabricNetwork.Catalog.TYPE, FabricNetwork.Catalog.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FabricNetwork.ConfigRequest.TYPE, FabricNetwork.ConfigRequest.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FabricNetwork.ConfigSave.TYPE, FabricNetwork.ConfigSave.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FabricNetwork.Config.TYPE, FabricNetwork.Config.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         FabricNetwork.SetTarget.TYPE, (payload, context) -> context.server().execute(() -> payload.inner().handle(context.player()))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FabricNetwork.SetCount.TYPE, (payload, context) -> context.server().execute(() -> payload.inner().handle(context.player()))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FabricNetwork.StartUpgrade.TYPE, (payload, context) -> context.server().execute(() -> payload.inner().handle(context.player()))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FabricNetwork.ConfigRequest.TYPE, (payload, context) -> context.server().execute(() -> payload.inner().handle(context.player()))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FabricNetwork.ConfigSave.TYPE, (payload, context) -> context.server().execute(() -> payload.inner().handle(context.player()))
      );
      UpgraderNetwork.bind(new UpgraderNetwork.Sender() {
         @Override
         public void toClient(ServerPlayer player, Object message) {
            if (message instanceof ClientboundUpgraderSyncPacket packet) {
               ServerPlayNetworking.send(player, new FabricNetwork.Sync(packet));
            } else if (message instanceof ClientboundUpgradeResultPacket packet) {
               ServerPlayNetworking.send(player, new FabricNetwork.Result(packet));
            } else if (message instanceof ClientboundCatalogPacket packet) {
               ServerPlayNetworking.send(player, new FabricNetwork.Catalog(packet));
            } else if (message instanceof ClientboundConfigPacket packet) {
               ServerPlayNetworking.send(player, new FabricNetwork.Config(packet));
            }
         }

         @Override
         public void toServer(Object message) {
            FabricNetwork.clientDispatch.send(message);
         }
      });
   }

   public static void bindClientDispatch(FabricNetwork.ClientDispatch dispatch) {
      clientDispatch = dispatch;
   }

   private FabricNetwork() {
   }

   public record Catalog(ClientboundCatalogPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.Catalog> TYPE = new Type(FabricNetwork.id("catalog"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.Catalog> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.Catalog(ClientboundCatalogPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public interface ClientDispatch {
      void send(Object var1);
   }

   public record Config(ClientboundConfigPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.Config> TYPE = new Type(FabricNetwork.id("config"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.Config> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.Config(ClientboundConfigPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record ConfigRequest(ServerboundConfigRequestPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.ConfigRequest> TYPE = new Type(FabricNetwork.id("config_request"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.ConfigRequest> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.ConfigRequest(ServerboundConfigRequestPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record ConfigSave(ServerboundConfigSavePacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.ConfigSave> TYPE = new Type(FabricNetwork.id("config_save"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.ConfigSave> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.ConfigSave(ServerboundConfigSavePacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Result(ClientboundUpgradeResultPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.Result> TYPE = new Type(FabricNetwork.id("result"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.Result> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.Result(ClientboundUpgradeResultPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record SetCount(ServerboundSetCountPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.SetCount> TYPE = new Type(FabricNetwork.id("set_count"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.SetCount> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.SetCount(ServerboundSetCountPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record SetTarget(ServerboundSetTargetPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.SetTarget> TYPE = new Type(FabricNetwork.id("set_target"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.SetTarget> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.SetTarget(ServerboundSetTargetPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record StartUpgrade(ServerboundStartUpgradePacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.StartUpgrade> TYPE = new Type(FabricNetwork.id("start_upgrade"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.StartUpgrade> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.StartUpgrade(ServerboundStartUpgradePacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Sync(ClientboundUpgraderSyncPacket inner) implements CustomPacketPayload {
      public static final Type<FabricNetwork.Sync> TYPE = new Type(FabricNetwork.id("sync"));
      public static final StreamCodec<RegistryFriendlyByteBuf, FabricNetwork.Sync> CODEC = StreamCodec.of(
         (buf, msg) -> msg.inner().encode(buf), buf -> new FabricNetwork.Sync(ClientboundUpgraderSyncPacket.decode(buf))
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
