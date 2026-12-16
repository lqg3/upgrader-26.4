package net.execheinz.upgrader.value;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class BaseValues {
   private static final Map<Item, Double> VALUES = new HashMap<>();
   private static final Set<Item> BLACKLIST = new HashSet<>();

   private static void put(double value, Item... items) {
      for (Item item : items) {
         VALUES.put(item, value);
      }
   }

   public static Double get(Item item) {
      return VALUES.get(item);
   }

   public static boolean isBlacklisted(Item item) {
      return BLACKLIST.contains(item);
   }

   private BaseValues() {
   }

   static {
      put(
         1.0,
         Items.DIRT,
         Items.COBBLESTONE,
         Items.COBBLED_DEEPSLATE,
         Items.SAND,
         Items.RED_SAND,
         Items.GRAVEL,
         Items.NETHERRACK,
         Items.END_STONE,
         Items.GRANITE,
         Items.DIORITE,
         Items.ANDESITE,
         Items.TUFF,
         Items.CALCITE,
         Items.BASALT,
         Items.BLACKSTONE,
         Items.SNOWBALL,
         Items.WHEAT_SEEDS,
         Items.KELP
      );
      put(
         2.0,
         Items.STONE,
         Items.DEEPSLATE,
         Items.FLINT,
         Items.BAMBOO,
         Items.CACTUS,
         Items.SUGAR_CANE,
         Items.OBSIDIAN,
         Items.SOUL_SAND,
         Items.SOUL_SOIL,
         Items.CLAY_BALL,
         Items.MOSS_BLOCK
      );
      put(
         4.0,
         Items.OAK_LOG,
         Items.SPRUCE_LOG,
         Items.BIRCH_LOG,
         Items.JUNGLE_LOG,
         Items.ACACIA_LOG,
         Items.DARK_OAK_LOG,
         Items.MANGROVE_LOG,
         Items.CHERRY_LOG,
         Items.CRIMSON_STEM,
         Items.WARPED_STEM
      );
      put(3.0, Items.WHEAT, Items.POTATO, Items.CARROT, Items.BEETROOT, Items.APPLE, Items.EGG);
      put(6.0, Items.PORKCHOP, Items.BEEF, Items.CHICKEN, Items.MUTTON, Items.COD, Items.SALMON);
      put(30.0, Items.HONEYCOMB, Items.PUFFERFISH);
      put(4.0, Items.CHORUS_FRUIT);
      put(4.0, Items.STRING, Items.FEATHER, Items.BONE, Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.INK_SAC);
      put(12.0, Items.LEATHER, Items.SLIME_BALL, Items.RABBIT_HIDE, Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS);
      put(20.0, Items.GUNPOWDER, Items.MAGMA_CREAM, Items.GLOW_INK_SAC);
      put(50.0, Items.ENDER_PEARL, Items.BLAZE_ROD, Items.PHANTOM_MEMBRANE, Items.NAUTILUS_SHELL);
      put(120.0, Items.GHAST_TEAR, Items.RABBIT_FOOT, Items.SHULKER_SHELL);
      put(6.0, Items.COAL);
      put(8.0, Items.REDSTONE, Items.GLOWSTONE_DUST);
      put(10.0, Items.LAPIS_LAZULI);
      put(12.0, Items.COPPER_INGOT, Items.RAW_COPPER, Items.QUARTZ, Items.AMETHYST_SHARD);
      put(40.0, Items.IRON_INGOT, Items.RAW_IRON);
      put(60.0, Items.GOLD_INGOT, Items.RAW_GOLD);
      put(140.0, Items.EMERALD);
      put(400.0, Items.DIAMOND);
      put(1200.0, Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP);
      put(300.0, Items.HEART_OF_THE_SEA, Items.ECHO_SHARD, Items.SPONGE);
      put(600.0, Items.SADDLE, Items.NAME_TAG);
      put(800.0, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
      put(1500.0, Items.TOTEM_OF_UNDYING, Items.TRIDENT);
      put(2500.0, Items.ENCHANTED_GOLDEN_APPLE);
      put(2500.0, Items.ELYTRA);
      put(4000.0, Items.NETHER_STAR);
      put(1400.0, Items.WITHER_SKELETON_SKULL);
      put(20000.0, Items.DRAGON_EGG);
      BLACKLIST.add(Items.BEDROCK);
      BLACKLIST.add(Items.BARRIER);
      BLACKLIST.add(Items.LIGHT);
      BLACKLIST.add(Items.STRUCTURE_BLOCK);
      BLACKLIST.add(Items.STRUCTURE_VOID);
      BLACKLIST.add(Items.JIGSAW);
      BLACKLIST.add(Items.COMMAND_BLOCK);
      BLACKLIST.add(Items.CHAIN_COMMAND_BLOCK);
      BLACKLIST.add(Items.REPEATING_COMMAND_BLOCK);
      BLACKLIST.add(Items.COMMAND_BLOCK_MINECART);
      BLACKLIST.add(Items.DEBUG_STICK);
      BLACKLIST.add(Items.KNOWLEDGE_BOOK);
      BLACKLIST.add(Items.SPAWNER);
      BLACKLIST.add(Items.BUDDING_AMETHYST);
      BLACKLIST.add(Items.END_PORTAL_FRAME);
      BLACKLIST.add(Items.REINFORCED_DEEPSLATE);
      BLACKLIST.add(Items.PETRIFIED_OAK_SLAB);
      BLACKLIST.add(Items.FARMLAND);
      BLACKLIST.add(Items.DIRT_PATH);
      BLACKLIST.add(Items.INFESTED_STONE);
      BLACKLIST.add(Items.INFESTED_COBBLESTONE);
      BLACKLIST.add(Items.INFESTED_DEEPSLATE);
      BLACKLIST.add(Items.INFESTED_STONE_BRICKS);
      BLACKLIST.add(Items.INFESTED_MOSSY_STONE_BRICKS);
      BLACKLIST.add(Items.INFESTED_CRACKED_STONE_BRICKS);
      BLACKLIST.add(Items.INFESTED_CHISELED_STONE_BRICKS);
      BLACKLIST.add(Items.TRIAL_SPAWNER);
      BLACKLIST.add(Items.VAULT);
      BLACKLIST.add(Items.SUSPICIOUS_SAND);
      BLACKLIST.add(Items.SUSPICIOUS_GRAVEL);
      BLACKLIST.add(Items.TRIAL_KEY);
      BLACKLIST.add(Items.OMINOUS_TRIAL_KEY);
      BLACKLIST.add(Items.POTION);
      BLACKLIST.add(Items.SPLASH_POTION);
      BLACKLIST.add(Items.LINGERING_POTION);
      BLACKLIST.add(Items.TIPPED_ARROW);
      BLACKLIST.add(Items.ENCHANTED_BOOK);
      BLACKLIST.add(Items.WRITTEN_BOOK);
      BLACKLIST.add(Items.SUSPICIOUS_STEW);
      BLACKLIST.add(Items.FILLED_MAP);
   }
}
