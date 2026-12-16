package net.execheinz.upgrader.value;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.execheinz.upgrader.Ids;
import net.execheinz.upgrader.UpgraderConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ItemValues {
   private static final Logger LOGGER = LoggerFactory.getLogger("upgrader");
   private static final int MAX_PASSES = 16;
   private static final int MAX_FLOOR_ROUNDS = 24;
   private static final int LOOT_SAMPLES = 128;
   private static final double LOOT_CONFIDENCE = 2.0;
   private static final Pattern LOOT_ID = Pattern.compile("\"([a-z0-9_.-]+:[a-z0-9_./-]+)\"");
   private static volatile Map<Item, Double> values;

   public static void invalidate() {
      values = null;
   }

   public static boolean isBlacklisted(Item item) {
      return isBuiltInBlacklisted(item) || UpgraderConfig.blacklist.contains(Ids.of(item));
   }

   public static boolean isBuiltInBlacklisted(Item item) {
      if (item == Items.AIR || BaseValues.isBlacklisted(item)) {
         return true;
      } else {
         return item instanceof SpawnEggItem ? true : Ids.of(item).startsWith("upgrader:");
      }
   }

   public static Map<String, Double> basePrices(Level level) {
      return basePrices(table(level));
   }

   @Nullable
   public static Map<String, Double> lastBasePrices() {
      Map<Item, Double> local = values;
      return local == null ? null : basePrices(local);
   }

   private static Map<String, Double> basePrices(Map<Item, Double> table) {
      Map<String, Double> prices = new HashMap<>();

      for (Item item : BuiltInRegistries.ITEM) {
         String id = Ids.of(item);
         if (!id.isEmpty()) {
            prices.put(id, rawValue(table, item));
         }
      }

      return prices;
   }

   public static double unitValue(Level level, Item item) {
      return rawValue(table(level), item) * UpgraderConfig.globalValueMultiplier * itemMultiplier(item);
   }

   private static double rawValue(Map<Item, Double> table, Item item) {
      Double value = table.get(item);
      return value != null ? value : rarityFallback(item);
   }

   private static double itemMultiplier(Item item) {
      String id = Ids.of(item);
      return id.isEmpty() ? 1.0 : UpgraderConfig.valueMultipliers.getOrDefault(id, 1.0);
   }

   public static double stackValue(Level level, ItemStack stack) {
      if (stack.isEmpty()) {
         return 0.0;
      }

      double value = unitValue(level, stack.getItem()) * stack.getCount();
      if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
         double remaining = 1.0 - (double)stack.getDamageValue() / stack.getMaxDamage();
         value *= Math.max(0.05, remaining);
      }

      return value;
   }

   public static List<Item> catalog(Level level) {
      List<Item> items = new ArrayList<>();

      for (Item item : BuiltInRegistries.ITEM) {
         if (!isBlacklisted(item)) {
            items.add(item);
         }
      }

      items.sort((a, b) -> {
         int byValue = Double.compare(unitValue(level, a), unitValue(level, b));
         return byValue != 0 ? byValue : Ids.of(a).compareTo(Ids.of(b));
      });
      return items;
   }

   private static Map<Item, Double> table(Level level) {
      Map<Item, Double> local = values;
      if (local == null) {
         synchronized (ItemValues.class) {
            local = values;
            if (local == null) {
               local = compute(level);
               values = local;
            }
         }
      }

      return local;
   }

   private static Map<Item, Double> compute(Level level) {
      long started = System.nanoTime();
      Map<Item, Double> table = new HashMap<>();
      Set<Item> overridden = new HashSet<>();
      int anchors = 0;

      for (Item item : BuiltInRegistries.ITEM) {
         Double value = configOverride(item);
         if (value != null) {
            table.put(item, value);
            overridden.add(item);
         } else if ((value = BaseValues.get(item)) != null) {
            table.put(item, value);
            anchors++;
         }
      }

      List<ItemValues.PricedRecipe> recipes = normalize(level);
      long recipesDone = System.nanoTime();
      Map<Item, List<ItemValues.Drop>> loot = level instanceof ServerLevel server ? sampleLoot(server) : Map.of();
      long lootDone = System.nanoTime();
      Set<Item> fixed = new HashSet<>(overridden);
      relax(recipes, table, fixed);
      int raisedByLoot = 0;
      int raisedByConversion = 0;

      for (int round = 0; round < 24; round++) {
         int byLoot = lootFloors(loot, table, fixed);
         int byConversion = conversionFloors(recipes, table, fixed);
         raisedByLoot += byLoot;
         raisedByConversion += byConversion;
         if (byLoot + byConversion == 0) {
            break;
         }

         relax(recipes, table, fixed);
      }

      LOGGER.info(
         "Priced {} items in {} ms ({} ms reading {} recipes, {} ms rolling loot for {} blocks): {} config overrides, {} anchors, {} loot floors, {} conversion floors",
         new Object[]{
            table.size(),
            (System.nanoTime() - started) / 1000000L,
            (recipesDone - started) / 1000000L,
            recipes.size(),
            (lootDone - recipesDone) / 1000000L,
            loot.size(),
            overridden.size(),
            anchors,
            raisedByLoot,
            raisedByConversion
         }
      );
      if (LOGGER.isDebugEnabled()) {
         List<Entry<Item, Double>> sorted = new ArrayList<>(table.entrySet());
         sorted.sort(Entry.comparingByValue());

         for (Entry<Item, Double> entry : sorted) {
            LOGGER.debug("Price: {} = {}", Ids.of(entry.getKey()), round(entry.getValue()));
         }
      }

      return table;
   }

   private static void relax(List<ItemValues.PricedRecipe> recipes, Map<Item, Double> table, Set<Item> fixed) {
      for (int pass = 0; pass < 16; pass++) {
         boolean changed = false;

         for (ItemValues.PricedRecipe recipe : recipes) {
            if (!fixed.contains(recipe.result())) {
               double cost = recipe.cost(table);
               if (!Double.isInfinite(cost)) {
                  cost = Math.max(1.0, cost);
                  Double current = table.get(recipe.result());
                  if (current == null || cost < current - 1.0E-6) {
                     table.put(recipe.result(), cost);
                     changed = true;
                  }
               }
            }
         }

         if (!changed) {
            break;
         }
      }
   }

   private static int lootFloors(Map<Item, List<ItemValues.Drop>> loot, Map<Item, Double> table, Set<Item> fixed) {
      int raised = 0;

      for (Entry<Item, List<ItemValues.Drop>> entry : loot.entrySet()) {
         Item block = entry.getKey();
         if (!isOverridden(block)) {
            double floor = 0.0;

            for (ItemValues.Drop drop : entry.getValue()) {
               floor += (drop.perBreak() + 2.0 * drop.error()) * rawValue(table, drop.item());
            }

            double current = rawValue(table, block);
            if (floor > current + 1.0E-6) {
               LOGGER.debug("Loot floor: {} {} -> {}", new Object[]{Ids.of(block), round(current), round(floor)});
               table.put(block, floor);
               fixed.add(block);
               raised++;
            }
         }
      }

      return raised;
   }

   private static int conversionFloors(List<ItemValues.PricedRecipe> recipes, Map<Item, Double> table, Set<Item> fixed) {
      Map<Item, Double> floors = new HashMap<>();

      for (ItemValues.PricedRecipe recipe : recipes) {
         Double result = table.get(recipe.result());
         if (result != null) {
            List<List<Item>> groups = recipe.ingredientGroups();
            double[] groupCost = new double[groups.size()];
            double total = 0.0;

            for (int i = 0; i < groups.size(); i++) {
               double cheapest = Double.POSITIVE_INFINITY;

               for (Item item : groups.get(i)) {
                  cheapest = Math.min(cheapest, rawValue(table, item));
               }

               groupCost[i] = cheapest;
               total += cheapest;
            }

            double worth = result * recipe.count();
            Set<Item> seen = new HashSet<>();

            for (List<Item> group : groups) {
               for (Item item : group) {
                  if (!table.containsKey(item) && seen.add(item)) {
                     int slots = 0;
                     double rest = 0.0;

                     for (int i = 0; i < groups.size(); i++) {
                        if (groups.get(i).contains(item)) {
                           slots++;
                        } else {
                           rest += groupCost[i];
                        }
                     }

                     double share = (worth - rest) / slots;
                     if (share > rarityFallback(item) + 1.0E-6) {
                        floors.merge(item, share, Math::max);
                     }
                  }
               }
            }
         }
      }

      for (Entry<Item, Double> floor : floors.entrySet()) {
         LOGGER.debug("Conversion floor: {} {} -> {}", new Object[]{Ids.of(floor.getKey()), round(rarityFallback(floor.getKey())), round(floor.getValue())});
         table.put(floor.getKey(), floor.getValue());
         fixed.add(floor.getKey());
      }

      return floors.size();
   }

   private static Map<Item, List<ItemValues.Drop>> sampleLoot(ServerLevel level) {
      Map<Item, List<ItemValues.Drop>> loot = new HashMap<>();
      ItemStack tool = fortunePickaxe(level);
      Iterator var3 = BuiltInRegistries.ITEM.iterator();

      while (true) {
         Item item;
         Map<Item, double[]> totals;
         label71:
         while (true) {
            if (!var3.hasNext()) {
               return loot;
            }

            item = (Item)var3.next();
            if (item instanceof BlockItem blockItem && !isBlacklisted(item)) {
               Block block = blockItem.getBlock();
               BlockState state = block.defaultBlockState();
               totals = new HashMap<>();
               Map<Item, Integer> roll = new HashMap<>();

               try {
                  if (dropsSomethingElse(level, block, item)) {
                     int i = 0;

                     while (true) {
                        if (i >= 128) {
                           break label71;
                        }

                        roll.clear();

                        for (ItemStack drop : Block.getDrops(state, level, BlockPos.ZERO, null, null, tool)) {
                           if (!drop.isEmpty()) {
                              roll.merge(drop.getItem(), drop.getCount(), Integer::sum);
                           }
                        }

                        for (Entry<Item, Integer> got : roll.entrySet()) {
                           double[] stats = totals.computeIfAbsent(got.getKey(), key -> new double[2]);
                           stats[0] += got.getValue().intValue();
                           stats[1] += (double)got.getValue().intValue() * got.getValue().intValue();
                        }

                        i++;
                     }
                  }
               } catch (Exception e) {
                  LOGGER.debug("Loot for {} could not be rolled: {}", Ids.of(item), e.toString());
               }
            }
         }

         List<ItemValues.Drop> drops = new ArrayList<>(totals.size());

         for (Entry<Item, double[]> total : totals.entrySet()) {
            double mean = total.getValue()[0] / 128.0;
            double variance = Math.max(0.0, total.getValue()[1] / 128.0 - mean * mean);
            double error = Math.sqrt(variance / 128.0);
            if (total.getKey() != item || !(mean >= 1.0)) {
               drops.add(new ItemValues.Drop(total.getKey(), mean, error));
            }
         }

         if (!drops.isEmpty()) {
            loot.put(item, drops);
         }
      }
   }

   private static boolean dropsSomethingElse(ServerLevel level, Block block, Item self) {
      String json = lootJson(level, block);
      if (json == null) {
         return false;
      }

      Matcher ids = LOOT_ID.matcher(json);

      while (ids.find()) {
         Item named = Ids.item(ids.group(1));
         if (named != null && named != Items.AIR && named != self) {
            return true;
         }
      }

      return false;
   }

   @Nullable
   private static String lootJson(ServerLevel level, Block block) {
      Optional<ResourceKey<LootTable>> key = block.getLootTable();
      if (key.isEmpty()) {
         return null;
      }

      LootTable table = level.getServer().reloadableRegistries().getLootTable(key.get());
      return LootTable.DIRECT_CODEC
         .encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), table)
         .result()
         .map(Object::toString)
         .orElse(null);
   }

   private static ItemStack fortunePickaxe(ServerLevel level) {
      ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
      tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
      return tool;
   }

   private static List<ItemValues.PricedRecipe> normalize(Level level) {
      List<ItemValues.PricedRecipe> normalized = new ArrayList<>();
      List<Item> allItems = new ArrayList<>();

      for (Item item : BuiltInRegistries.ITEM) {
         allItems.add(item);
      }

      List<ItemStack> allStacks = null;

      for (Recipe<?> recipe : allRecipes(level)) {
         if (!recipe.isSpecial() && !(recipe instanceof SmithingTrimRecipe)) {
            ItemStack result = resultOf(recipe, level);
            if (!result.isEmpty() && result.getCount() > 0) {
               List<List<Item>> groups;
               if (!(recipe instanceof SmithingRecipe smithing)) {
                  groups = craftingOptions(recipe);
               } else {
                  if (allStacks == null) {
                     allStacks = new ArrayList<>(allItems.size());

                     for (Item item : allItems) {
                        allStacks.add(new ItemStack(item));
                     }
                  }

                  groups = smithingOptions(smithing, allItems, allStacks);
               }

               if (groups != null && !groups.isEmpty()) {
                  int count = result.getCount();
                  List<List<Item>> kept = new ArrayList<>(groups.size());

                  for (List<Item> group : groups) {
                     if (group.size() == 1 && group.get(0) == result.getItem()) {
                        count--;
                     } else {
                        kept.add(group);
                     }
                  }

                  if (count > 0 && !kept.isEmpty()) {
                     normalized.add(new ItemValues.PricedRecipe(result.getItem(), count, kept));
                  }
               }
            }
         }
      }

      return normalized;
   }

   private static List<Recipe<?>> allRecipes(Level level) {
      List<Recipe<?>> recipes = new ArrayList<>();
      if (level.recipeAccess() instanceof RecipeManager manager) {
         for (RecipeHolder<?> holder : manager.getRecipes()) {
            recipes.add(holder.value());
         }
      }

      return recipes;
   }

   @Nullable
   private static List<List<Item>> craftingOptions(Recipe<?> recipe) {
      List<List<Item>> groups = new ArrayList<>();

      for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
         List<Item> group = new ArrayList<>();
         ingredient.items().forEach(holder -> group.add((Item)holder.value()));
         if (group.isEmpty()) {
            return null;
         }

         groups.add(group);
      }

      return groups;
   }

   @Nullable
   private static List<List<Item>> smithingOptions(SmithingRecipe recipe, List<Item> allItems, List<ItemStack> allStacks) {
      List<Item> base = new ArrayList<>();
      List<Item> addition = new ArrayList<>();
      recipe.baseIngredient().items().forEach(holder -> base.add((Item)holder.value()));
      recipe.additionIngredient().ifPresent(ingredient -> ingredient.items().forEach(holder -> addition.add((Item)holder.value())));
      return !base.isEmpty() && !addition.isEmpty() ? List.of(base, addition) : null;
   }

   private static ItemStack resultOf(Recipe<?> recipe, Level level) {
      try {
         List<RecipeDisplay> displays = recipe.display();
         return displays.isEmpty() ? ItemStack.EMPTY : displays.getFirst().result().resolveForFirstStack(SlotDisplayContext.fromLevel(level));
      } catch (Exception e) {
         return ItemStack.EMPTY;
      }
   }

   private static boolean isOverridden(Item item) {
      return configOverride(item) != null;
   }

   @Nullable
   private static Double configOverride(Item item) {
      return UpgraderConfig.valueOverrides.isEmpty() ? null : UpgraderConfig.valueOverrides.get(Ids.of(item));
   }

   private static double rarityFallback(Item item) {
      return switch (item.getDefaultInstance().getRarity()) {
         case UNCOMMON -> 150.0;
         case RARE -> 600.0;
         case EPIC -> 2500.0;
         default -> 3.0;
      };
   }

   private static double round(double value) {
      return Math.round(value * 10.0) / 10.0;
   }

   private ItemValues() {
   }

   private record Drop(Item item, double perBreak, double error) {
   }

   private record PricedRecipe(Item result, int count, List<List<Item>> ingredientGroups) {
      double cost(Map<Item, Double> table) {
         double sum = 0.0;

         for (List<Item> group : this.ingredientGroups) {
            double cheapest = Double.POSITIVE_INFINITY;

            for (Item item : group) {
               Double value = table.get(item);
               if (value != null && value < cheapest) {
                  cheapest = value;
               }
            }

            if (Double.isInfinite(cheapest)) {
               return Double.POSITIVE_INFINITY;
            }

            sum += cheapest;
         }

         return sum <= 0.0 ? Double.POSITIVE_INFINITY : sum / this.count;
      }
   }
}
