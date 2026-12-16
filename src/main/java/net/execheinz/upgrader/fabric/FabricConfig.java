package net.execheinz.upgrader.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.execheinz.upgrader.ConfigSnapshot;
import net.execheinz.upgrader.UpgraderConfig;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

   public static void load() {
      Path path = path();
      FabricConfig.Model model = read(path);
      if (model == null) {
         model = new FabricConfig.Model();
         write(path, model);
      }

      apply(model);
   }

   public static void save(ConfigSnapshot snapshot) {
      FabricConfig.Model model = new FabricConfig.Model();
      model.houseEdge = snapshot.houseEdge;
      model.minChance = snapshot.minChance;
      model.maxChance = snapshot.maxChance;
      model.spinDurationTicks = snapshot.spinTicks;
      model.valueOverrides = UpgraderConfig.formatPairs(snapshot.valueOverrides);
      model.blacklist = new ArrayList<>(new TreeSet<>(snapshot.blacklist));
      model.globalValueMultiplier = snapshot.globalValueMultiplier;
      model.valueMultipliers = UpgraderConfig.formatPairs(snapshot.valueMultipliers);
      model.maxTargetCount = snapshot.maxTargetCount;
      model.attemptLimit = snapshot.attemptLimit;
      model.attemptWindowSeconds = snapshot.attemptWindowSeconds;
      write(path(), model);
      apply(model);
   }

   private static Path path() {
      return FabricLoader.getInstance().getConfigDir().resolve("upgrader.json");
   }

   private static void apply(FabricConfig.Model model) {
      Map<String, Double> overrides = UpgraderConfig.parsePairs(model.valueOverrides);
      Map<String, Double> multipliers = UpgraderConfig.parsePairs(model.valueMultipliers);
      UpgraderConfig.apply(
         model.houseEdge,
         model.minChance,
         model.maxChance,
         model.spinDurationTicks,
         overrides,
         new HashSet<>(model.blacklist),
         model.maxTargetCount,
         model.attemptLimit,
         model.attemptWindowSeconds,
         model.globalValueMultiplier,
         multipliers
      );
   }

   private static FabricConfig.Model read(Path path) {
      if (!Files.isRegularFile(path)) {
         return null;
      }

      try (Reader reader = Files.newBufferedReader(path)) {
         return (FabricConfig.Model)GSON.fromJson(reader, FabricConfig.Model.class);
      } catch (IOException | JsonSyntaxException e) {
         return null;
      }
   }

   private static void write(Path path, FabricConfig.Model model) {
      try {
         Files.createDirectories(path.getParent());

         try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(model, writer);
         }
      } catch (IOException var7) {
      }
   }

   private FabricConfig() {
   }

   private static final class Model {
      double houseEdge = 0.9;
      double minChance = 0.001;
      double maxChance = 0.9;
      int spinDurationTicks = 70;
      List<String> valueOverrides = new ArrayList<>();
      List<String> blacklist = new ArrayList<>();
      double globalValueMultiplier = 1.0;
      List<String> valueMultipliers = new ArrayList<>();
      int maxTargetCount = 64;
      int attemptLimit = 0;
      int attemptWindowSeconds = 0;
   }
}
