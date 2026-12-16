package net.execheinz.upgrader;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;

public final class ConfigSnapshot {
   public static final double HOUSE_EDGE_MIN = 0.01;
   public static final double HOUSE_EDGE_MAX = 1.0;
   public static final double MIN_CHANCE_MIN = 0.0;
   public static final double MIN_CHANCE_MAX = 1.0;
   public static final double MAX_CHANCE_MIN = 0.01;
   public static final double MAX_CHANCE_MAX = 1.0;
   public static final int SPIN_TICKS_MIN = 20;
   public static final int SPIN_TICKS_MAX = 600;
   public static final int MAX_TARGET_COUNT_MIN = 1;
   public static final int MAX_TARGET_COUNT_MAX = 64;
   public static final int ATTEMPT_LIMIT_MIN = 0;
   public static final int ATTEMPT_LIMIT_MAX = 10000;
   public static final int ATTEMPT_WINDOW_MIN = 0;
   public static final int ATTEMPT_WINDOW_MAX = 86400;
   public static final double GLOBAL_MULTIPLIER_MIN = 0.01;
   public static final double GLOBAL_MULTIPLIER_MAX = 1000.0;
   private static final int MAX_ENTRIES = 20000;
   public double houseEdge;
   public double minChance;
   public double maxChance;
   public int spinTicks;
   public int maxTargetCount;
   public int attemptLimit;
   public int attemptWindowSeconds;
   public double globalValueMultiplier;
   public final Map<String, Double> valueOverrides = new HashMap<>();
   public final Map<String, Double> valueMultipliers = new HashMap<>();
   public final Set<String> blacklist = new HashSet<>();
   private static Consumer<ConfigSnapshot> saver;

   private ConfigSnapshot() {
   }

   public static ConfigSnapshot current() {
      ConfigSnapshot snapshot = new ConfigSnapshot();
      snapshot.houseEdge = UpgraderConfig.houseEdge;
      snapshot.minChance = UpgraderConfig.minChance;
      snapshot.maxChance = UpgraderConfig.maxChance;
      snapshot.spinTicks = UpgraderConfig.spinTicks;
      snapshot.maxTargetCount = UpgraderConfig.maxTargetCount;
      snapshot.attemptLimit = UpgraderConfig.attemptLimit;
      snapshot.attemptWindowSeconds = UpgraderConfig.attemptWindowSeconds;
      snapshot.globalValueMultiplier = UpgraderConfig.globalValueMultiplier;
      snapshot.valueOverrides.putAll(UpgraderConfig.valueOverrides);
      snapshot.valueMultipliers.putAll(UpgraderConfig.valueMultipliers);
      snapshot.blacklist.addAll(UpgraderConfig.blacklist);
      return snapshot;
   }

   public static void bindSaver(Consumer<ConfigSnapshot> saver) {
      ConfigSnapshot.saver = saver;
   }

   public static boolean canSave() {
      return saver != null;
   }

   public void save() {
      if (saver != null) {
         saver.accept(this);
      }
   }

   public void sanitize() {
      this.houseEdge = clamp(this.houseEdge, 0.01, 1.0);
      this.minChance = clamp(this.minChance, 0.0, 1.0);
      this.maxChance = clamp(this.maxChance, 0.01, 1.0);
      this.spinTicks = (int)clamp(this.spinTicks, 20.0, 600.0);
      this.maxTargetCount = (int)clamp(this.maxTargetCount, 1.0, 64.0);
      this.attemptLimit = (int)clamp(this.attemptLimit, 0.0, 10000.0);
      this.attemptWindowSeconds = (int)clamp(this.attemptWindowSeconds, 0.0, 86400.0);
      this.globalValueMultiplier = clamp(this.globalValueMultiplier, 0.01, 1000.0);
      this.valueOverrides.entrySet().removeIf(e -> e.getKey().isBlank() || !(e.getValue() > 0.0) || Double.isInfinite(e.getValue()));
      this.valueMultipliers.entrySet().removeIf(e -> e.getKey().isBlank() || !(e.getValue() > 0.0) || Double.isInfinite(e.getValue()));
      this.blacklist.removeIf(String::isBlank);
   }

   private static double clamp(double value, double min, double max) {
      return value >= min ? Math.min(value, max) : min;
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeDouble(this.houseEdge);
      buf.writeDouble(this.minChance);
      buf.writeDouble(this.maxChance);
      buf.writeVarInt(this.spinTicks);
      buf.writeVarInt(this.maxTargetCount);
      buf.writeVarInt(this.attemptLimit);
      buf.writeVarInt(this.attemptWindowSeconds);
      buf.writeDouble(this.globalValueMultiplier);
      writeMap(buf, this.valueOverrides);
      writeMap(buf, this.valueMultipliers);
      buf.writeVarInt(this.blacklist.size());

      for (String id : this.blacklist) {
         buf.writeUtf(id, 256);
      }
   }

   public static ConfigSnapshot read(FriendlyByteBuf buf) {
      ConfigSnapshot snapshot = new ConfigSnapshot();
      snapshot.houseEdge = buf.readDouble();
      snapshot.minChance = buf.readDouble();
      snapshot.maxChance = buf.readDouble();
      snapshot.spinTicks = buf.readVarInt();
      snapshot.maxTargetCount = buf.readVarInt();
      snapshot.attemptLimit = buf.readVarInt();
      snapshot.attemptWindowSeconds = buf.readVarInt();
      snapshot.globalValueMultiplier = buf.readDouble();
      readMap(buf, snapshot.valueOverrides);
      readMap(buf, snapshot.valueMultipliers);
      int blacklisted = count(buf);

      for (int i = 0; i < blacklisted; i++) {
         snapshot.blacklist.add(buf.readUtf(256));
      }

      return snapshot;
   }

   public int encodedSize() {
      int size = 64;

      for (String id : this.valueOverrides.keySet()) {
         size += id.length() + 10;
      }

      for (String id : this.valueMultipliers.keySet()) {
         size += id.length() + 10;
      }

      for (String id : this.blacklist) {
         size += id.length() + 2;
      }

      return size;
   }

   public static void writeMap(FriendlyByteBuf buf, Map<String, Double> map) {
      buf.writeVarInt(map.size());

      for (Entry<String, Double> entry : map.entrySet()) {
         buf.writeUtf(entry.getKey(), 256);
         buf.writeDouble(entry.getValue());
      }
   }

   public static void readMap(FriendlyByteBuf buf, Map<String, Double> into) {
      int size = count(buf);

      for (int i = 0; i < size; i++) {
         into.put(buf.readUtf(256), buf.readDouble());
      }
   }

   private static int count(FriendlyByteBuf buf) {
      int size = buf.readVarInt();
      if (size >= 0 && size <= 20000) {
         return size;
      } else {
         throw new IllegalArgumentException("Too many config entries: " + size);
      }
   }
}
