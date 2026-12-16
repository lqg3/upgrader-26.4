package net.execheinz.upgrader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.execheinz.upgrader.value.ItemValues;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class UpgraderConfig {
   private static final Logger LOGGER = LoggerFactory.getLogger("upgrader");
   public static double houseEdge = 0.9;
   public static double minChance = 0.001;
   public static double maxChance = 0.9;
   public static int spinTicks = 70;
   public static Map<String, Double> valueOverrides = Map.of();
   public static Set<String> blacklist = Set.of();
   public static int maxTargetCount = 64;
   public static int attemptLimit = 0;
   public static int attemptWindowSeconds = 0;
   public static double globalValueMultiplier = 1.0;
   public static Map<String, Double> valueMultipliers = Map.of();

   public static void apply(
      double houseEdge,
      double minChance,
      double maxChance,
      int spinTicks,
      Map<String, Double> valueOverrides,
      Set<String> blacklist,
      int maxTargetCount,
      int attemptLimit,
      int attemptWindowSeconds,
      double globalValueMultiplier,
      Map<String, Double> valueMultipliers
   ) {
      double globalMultiplier = globalValueMultiplier > 0.0 ? globalValueMultiplier : 1.0;
      List<Object> was = List.of(UpgraderConfig.valueOverrides, UpgraderConfig.blacklist, UpgraderConfig.globalValueMultiplier, UpgraderConfig.valueMultipliers);
      boolean pricesChanged = !UpgraderConfig.valueOverrides.equals(valueOverrides)
         || !UpgraderConfig.blacklist.equals(blacklist)
         || UpgraderConfig.globalValueMultiplier != globalMultiplier
         || !UpgraderConfig.valueMultipliers.equals(valueMultipliers);
      UpgraderConfig.maxTargetCount = Math.max(1, maxTargetCount);
      UpgraderConfig.attemptLimit = Math.max(0, attemptLimit);
      UpgraderConfig.attemptWindowSeconds = Math.max(0, attemptWindowSeconds);
      UpgraderConfig.houseEdge = houseEdge;
      UpgraderConfig.minChance = minChance;
      UpgraderConfig.maxChance = Math.max(maxChance, minChance);
      UpgraderConfig.spinTicks = spinTicks;
      UpgraderConfig.valueOverrides = Map.copyOf(valueOverrides);
      UpgraderConfig.blacklist = Set.copyOf(blacklist);
      UpgraderConfig.globalValueMultiplier = globalMultiplier;
      UpgraderConfig.valueMultipliers = Map.copyOf(valueMultipliers);
      if (pricesChanged) {
         LOGGER.debug(
            "Price inputs changed (overrides {} -> {}, blacklist {} -> {}, global {} -> {}, multipliers {} -> {}); dropping the price table",
            new Object[]{was.get(0), valueOverrides, was.get(1), blacklist, was.get(2), globalMultiplier, was.get(3), valueMultipliers}
         );
         ItemValues.invalidate();
      }
   }

   public static Map<String, Double> parsePairs(List<? extends String> entries) {
      Map<String, Double> parsed = new HashMap<>();

      for (String entry : entries) {
         int split = entry.indexOf(61);
         if (split > 0) {
            try {
               parsed.put(entry.substring(0, split).trim(), Double.parseDouble(entry.substring(split + 1).trim()));
            } catch (NumberFormatException var6) {
            }
         }
      }

      return parsed;
   }

   public static List<String> formatPairs(Map<String, Double> values) {
      List<String> entries = new ArrayList<>();

      for (Entry<String, Double> entry : new TreeMap<>(values).entrySet()) {
         double value = entry.getValue();
         String number = value == Math.rint(value) && Math.abs(value) < 1.0E15 ? Long.toString((long)value) : Double.toString(value);
         entries.add(entry.getKey() + "=" + number);
      }

      return entries;
   }

   private UpgraderConfig() {
   }
}
