package net.execheinz.upgrader.client.config;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.execheinz.upgrader.ConfigSnapshot;
import net.execheinz.upgrader.Ids;
import net.execheinz.upgrader.value.ItemValues;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ItemPricesScreen extends Screen {
   private static final int TOGGLE_W = 20;
   private static final int FINAL_W = 46;
   private static final int MULT_W = 34;
   private static final int PRICE_W = 54;
   private static final int GAP = 4;
   private static final int TIMES_W = 10;
   private final UpgraderConfigScreen parent;
   private final ConfigSnapshot draft;
   private final boolean editable;
   private final List<ItemPricesScreen.ItemRow> allRows = new ArrayList<>();
   private Map<String, Double> basePrices;
   private ItemPricesScreen.Source source;
   private ItemPricesScreen.Filter filter = ItemPricesScreen.Filter.ALL;
   private ItemPricesScreen.Sort sort = ItemPricesScreen.Sort.NAME;
   private String query = "";
   private ItemPricesScreen.PriceList list;
   private EditBox searchBox;
   private ItemStack hoveredStack;

   ItemPricesScreen(UpgraderConfigScreen parent, ConfigSnapshot draft, Map<String, Double> serverPrices, boolean editable) {
      super(Component.translatable("config.upgrader.item_prices.title"));
      this.parent = parent;
      this.draft = draft;
      this.editable = editable;
      if (serverPrices != null) {
         this.basePrices = serverPrices;
         this.source = ItemPricesScreen.Source.SERVER;
      } else {
         this.fetchPrices();
      }

      for (Item item : BuiltInRegistries.ITEM) {
         if (item != Items.AIR) {
            this.allRows.add(new ItemPricesScreen.ItemRow(item));
         }
      }
   }

   private void fetchPrices() {
      Minecraft minecraft = Minecraft.getInstance();
      IntegratedServer server = minecraft.getSingleplayerServer();
      if (server != null) {
         this.source = ItemPricesScreen.Source.COMPUTING;
         server.submit(() -> ItemValues.basePrices(server.overworld())).whenComplete((prices, error) -> minecraft.execute(() -> {
            this.basePrices = prices;
            this.source = error == null && prices != null ? ItemPricesScreen.Source.LIVE : ItemPricesScreen.Source.FAILED;

            for (ItemPricesScreen.ItemRow row : this.allRows) {
               row.restyle();
            }

            this.refilter(false);
         }));
      } else {
         this.basePrices = ItemValues.lastBasePrices();
         this.source = this.basePrices != null ? ItemPricesScreen.Source.LAST_WORLD : ItemPricesScreen.Source.NONE;
      }
   }

   protected void init() {
      int top = 58;
      this.list = new ItemPricesScreen.PriceList(this.minecraft, this.width, this.height - top - 46, top);
      this.addRenderableWidget(this.list);
      int rowWidth = this.list.getRowWidth();
      int left = (this.width - rowWidth) / 2;
      int buttonWidth = 74;
      int searchWidth = rowWidth - (buttonWidth + 4) * 2;
      this.searchBox = new EditBox(this.font, left, 22, searchWidth, 18, Component.translatable("config.upgrader.search"));
      this.searchBox.setHint(Component.translatable("config.upgrader.search").withStyle(ChatFormatting.DARK_GRAY));
      this.searchBox.setValue(this.query);
      this.searchBox.setResponder(text -> {
         this.query = text.trim().toLowerCase(Locale.ROOT);
         this.refilter(true);
      });
      this.addRenderableWidget(this.searchBox);
      this.addRenderableWidget(Button.builder(this.filterLabel(), button -> {
         this.filter = ItemPricesScreen.Filter.values()[(this.filter.ordinal() + 1) % ItemPricesScreen.Filter.values().length];
         button.setMessage(this.filterLabel());
         this.refilter(true);
      }).bounds(left + searchWidth + 4, 21, buttonWidth, 20).build());
      this.addRenderableWidget(Button.builder(this.sortLabel(), button -> {
         this.sort = ItemPricesScreen.Sort.values()[(this.sort.ordinal() + 1) % ItemPricesScreen.Sort.values().length];
         button.setMessage(this.sortLabel());
         this.refilter(true);
      }).bounds(left + searchWidth + 4 + buttonWidth + 4, 21, buttonWidth, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.back"), button -> this.onClose()).bounds(this.width / 2 - 75, this.height - 27, 150, 20).build()
      );
      this.refilter(false);
      this.setInitialFocus(this.searchBox);
   }

   private Component filterLabel() {
      return Component.translatable("config.upgrader.filter." + this.filter.name().toLowerCase(Locale.ROOT));
   }

   private Component sortLabel() {
      return Component.translatable("config.upgrader.sort." + this.sort.name().toLowerCase(Locale.ROOT));
   }

   private void refilter(boolean toTop) {
      if (this.list != null) {
         List<ItemPricesScreen.ItemRow> shown = new ArrayList<>();

         for (ItemPricesScreen.ItemRow row : this.allRows) {
            if (row.matches()) {
               shown.add(row);
            }
         }

         Comparator<ItemPricesScreen.ItemRow> byName = Comparator.comparing(row -> row.lowerName);
         Comparator<ItemPricesScreen.ItemRow> byPrice = Comparator.comparingDouble(row -> {
            double price = row.finalPrice();
            return Double.isNaN(price) ? Double.MAX_VALUE : price;
         });

         shown.sort(switch (this.sort) {
            case NAME -> byName;
            case PRICE_UP -> byPrice.thenComparing(byName);
            case PRICE_DOWN -> Comparator.<ItemPricesScreen.ItemRow>comparingDouble(row -> {
               double price = row.finalPrice();
               return Double.isNaN(price) ? Double.MAX_VALUE : -price;
            }).thenComparing(byName);
         });
         this.list.show(shown);
         if (toTop) {
            this.list.setScrollAmount(0.0);
         }
      }
   }

   public void onClose() {
      ConfigWidgets.open(this.parent);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics) {
      this.hoveredStack = null;
      super.extractRenderState(graphics);
      int mouseX = graphics.mouseX();
      int mouseY = graphics.mouseY();
      graphics.centeredText(this.font, this.title, this.width / 2, 8, -1);
      int right = this.list.contentRight();
      int y = 46;
      int toggleX = right - 20;
      int finalX = toggleX - 4 - 46;
      int multX = finalX - 4 - 34;
      int priceX = multX - 10 - 54;
      graphics.text(this.font, Component.translatable("config.upgrader.column.item"), this.list.contentLeft(), y, -6250336);
      this.heading(graphics, "price", priceX, 54, y, false, mouseX, mouseY);
      this.heading(graphics, "multiplier", multX, 34, y, false, mouseX, mouseY);
      this.heading(graphics, "final", finalX, 46, y, true, mouseX, mouseY);
      this.heading(graphics, "blacklist", toggleX - 6, 32, y, false, mouseX, mouseY);
      Component status = Component.translatable(
         "config.upgrader.prices." + this.source.name().toLowerCase(Locale.ROOT), new Object[]{this.list.shownCount(), this.allRows.size()}
      );
      graphics.centeredText(this.font, status, this.width / 2, this.height - 40, -6250336);
      if (this.hoveredStack != null) {
         ConfigWidgets.itemTooltip(graphics, this.hoveredStack, mouseX, mouseY);
      }
   }

   private void heading(GuiGraphicsExtractor graphics, String key, int x, int w, int y, boolean rightAligned, int mouseX, int mouseY) {
      Component text = Component.translatable("config.upgrader.column." + key);
      if (rightAligned) {
         graphics.text(this.font, text, x + w - this.font.width(text), y, -6250336);
      } else {
         graphics.centeredText(this.font, text, x + w / 2, y, -6250336);
      }

      if (mouseX >= x && mouseX < x + w && mouseY >= y - 2 && mouseY < y + 10) {
         ConfigWidgets.tooltip(this, graphics, this.font.split(Component.translatable("config.upgrader.column." + key + ".tooltip"), 220), mouseX, mouseY);
      }
   }

   private enum Filter {
      ALL,
      BLOCKS,
      ITEMS,
      CHANGED;
   }

   private final class ItemRow extends ConfigWidgets.Row<ItemPricesScreen.ItemRow> {
      private final ItemStack stack;
      private final String id;
      private final String name;
      private final String lowerName;
      private final boolean isBlock;
      private final boolean builtInBlacklisted;
      private final EditBox priceBox;
      private final EditBox multBox;
      private final Button toggle;

      ItemRow(Item item) {
         this.stack = new ItemStack(item);
         this.id = Ids.of(item);
         this.name = this.stack.getHoverName().getString();
         this.lowerName = this.name.toLowerCase(Locale.ROOT);
         this.isBlock = item instanceof BlockItem;
         this.builtInBlacklisted = ItemValues.isBuiltInBlacklisted(item);
         Component itemName = this.stack.getHoverName();
         Font font = Minecraft.getInstance().font;
         this.priceBox = new EditBox(font, 0, 0, 54, 16, itemName);
         this.priceBox.setMaxLength(21);
         this.priceBox.setEditable(ItemPricesScreen.this.editable);
         Double override = ItemPricesScreen.this.draft.valueOverrides.get(this.id);
         if (override != null) {
            this.priceBox.setValue(UpgraderConfigScreen.exact(override));
         }

         this.priceBox.setTooltip(Tooltip.create(Component.translatable("config.upgrader.column.price.tooltip")));
         ConfigWidgets.numericInput(this.priceBox, false, text -> {
            Double value = UpgraderConfigScreen.parse(text);
            if (value == null) {
               ItemPricesScreen.this.draft.valueOverrides.remove(this.id);
            } else if (value > 0.0) {
               ItemPricesScreen.this.draft.valueOverrides.put(this.id, value);
            } else {
               ItemPricesScreen.this.draft.valueOverrides.remove(this.id);
            }

            this.restyle();
         });
         this.multBox = new EditBox(font, 0, 0, 34, 16, itemName);
         this.multBox.setMaxLength(12);
         this.multBox.setEditable(ItemPricesScreen.this.editable);
         this.multBox.setHint(Component.literal("1").withStyle(ChatFormatting.DARK_GRAY));
         Double multiplier = ItemPricesScreen.this.draft.valueMultipliers.get(this.id);
         if (multiplier != null) {
            this.multBox.setValue(UpgraderConfigScreen.exact(multiplier));
         }

         this.multBox.setTooltip(Tooltip.create(Component.translatable("config.upgrader.column.multiplier.tooltip")));
         ConfigWidgets.numericInput(this.multBox, false, text -> {
            Double value = UpgraderConfigScreen.parse(text);
            if (value != null && !(value <= 0.0) && value != 1.0) {
               ItemPricesScreen.this.draft.valueMultipliers.put(this.id, value);
            } else {
               ItemPricesScreen.this.draft.valueMultipliers.remove(this.id);
            }

            this.restyle();
         });
         this.toggle = Button.builder(Component.empty(), button -> {
            if (!ItemPricesScreen.this.draft.blacklist.remove(this.id)) {
               ItemPricesScreen.this.draft.blacklist.add(this.id);
            }

            this.restyle();
         }).size(20, 16).build();
         this.restyle();
      }

      private boolean blacklisted() {
         return this.builtInBlacklisted || ItemPricesScreen.this.draft.blacklist.contains(this.id);
      }

      private boolean changed() {
         return ItemPricesScreen.this.draft.valueOverrides.containsKey(this.id)
            || ItemPricesScreen.this.draft.valueMultipliers.containsKey(this.id)
            || ItemPricesScreen.this.draft.blacklist.contains(this.id);
      }

      boolean matches() {
         boolean byKind = switch (ItemPricesScreen.this.filter) {
            case ALL -> true;
            case BLOCKS -> this.isBlock;
            case ITEMS -> !this.isBlock;
            case CHANGED -> this.changed();
         };
         return !byKind
            ? false
            : ItemPricesScreen.this.query.isEmpty() || this.lowerName.contains(ItemPricesScreen.this.query) || this.id.contains(ItemPricesScreen.this.query);
      }

      double finalPrice() {
         Double base = ItemPricesScreen.this.draft.valueOverrides.get(this.id);
         if (base == null && ItemPricesScreen.this.basePrices != null) {
            base = ItemPricesScreen.this.basePrices.get(this.id);
         }

         return base == null
            ? Double.NaN
            : base * ItemPricesScreen.this.draft.globalValueMultiplier * ItemPricesScreen.this.draft.valueMultipliers.getOrDefault(this.id, 1.0);
      }

      private void restyle() {
         String typed = this.priceBox.getValue();
         Double price = UpgraderConfigScreen.parse(typed);
         this.priceBox.setTextColor(typed.isEmpty() ? -1 : (price != null && price > 0.0 ? -12208 : -43691));
         String typedMult = this.multBox.getValue();
         Double mult = UpgraderConfigScreen.parse(typedMult);
         this.multBox.setTextColor(typedMult.isEmpty() ? -1 : (mult != null && mult > 0.0 ? -12208 : -43691));
         Double base = ItemPricesScreen.this.basePrices == null ? null : ItemPricesScreen.this.basePrices.get(this.id);
         this.priceBox.setHint(Component.literal(base == null ? "?" : UpgraderConfigScreen.rounded(base)).withStyle(ChatFormatting.DARK_GRAY));
         if (this.builtInBlacklisted) {
            this.toggle.active = false;
            this.toggle.setMessage(Component.literal("✖").withStyle(ChatFormatting.DARK_GRAY));
            this.toggle.setTooltip(Tooltip.create(Component.translatable("config.upgrader.blacklist.builtin")));
         } else {
            this.toggle.active = ItemPricesScreen.this.editable;
            boolean off = ItemPricesScreen.this.draft.blacklist.contains(this.id);
            this.toggle.setMessage(Component.literal(off ? "✖" : "✔").withStyle(off ? ChatFormatting.RED : ChatFormatting.GREEN));
            this.toggle.setTooltip(Tooltip.create(Component.translatable(off ? "config.upgrader.blacklist.on" : "config.upgrader.blacklist.off")));
         }
      }

      @Override
      void drawRow(GuiGraphicsExtractor graphics, int x, int top, int width, int height, int mouseX, int mouseY, float partialTick) {
         int right = x + width;
         int middle = top + height / 2;
         int boxY = middle - 8;
         int toggleX = right - 20;
         int finalX = toggleX - 4 - 46;
         int multX = finalX - 4 - 34;
         int priceX = multX - 10 - 54;
         graphics.item(this.stack, x, middle - 8);
         int nameWidth = priceX - 4 - (x + 20);
         boolean changed = this.changed();
         graphics.text(
            ItemPricesScreen.this.font,
            ItemPricesScreen.this.font.plainSubstrByWidth(this.name, nameWidth),
            x + 20,
            middle - 9,
            this.blacklisted() ? -6250336 : (changed ? -12208 : -1)
         );
         graphics.text(ItemPricesScreen.this.font, ItemPricesScreen.this.font.plainSubstrByWidth(this.id, nameWidth), x + 20, middle + 1, -9408400);
         if (mouseX >= x && mouseX < x + 16 && mouseY >= middle - 8 && mouseY < middle + 8) {
            ItemPricesScreen.this.hoveredStack = this.stack;
         }

         this.place(this.priceBox, priceX, boxY, graphics, mouseX, mouseY, partialTick);
         graphics.centeredText(ItemPricesScreen.this.font, "×", multX - 5, middle - 4, -6250336);
         this.place(this.multBox, multX, boxY, graphics, mouseX, mouseY, partialTick);
         double price = this.finalPrice();
         String shown = this.blacklisted() ? "—" : (Double.isNaN(price) ? "?" : UpgraderConfigScreen.rounded(price));
         graphics.text(ItemPricesScreen.this.font, shown, finalX + 46 - ItemPricesScreen.this.font.width(shown), middle - 4, this.blacklisted() ? -6250336 : -1);
         this.place(this.toggle, toggleX, boxY, graphics, mouseX, mouseY, partialTick);
      }

      private void place(AbstractWidget widget, int x, int y, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
         widget.setX(x);
         widget.setY(y);
         ConfigWidgets.draw(widget, graphics, mouseX, mouseY, partialTick);
      }

      public List<? extends GuiEventListener> children() {
         return List.of(this.priceBox, this.multBox, this.toggle);
      }

      public List<? extends NarratableEntry> narratables() {
         return List.of(this.priceBox, this.multBox, this.toggle);
      }
   }

   private static final class PriceList extends ConfigWidgets.RowList<ItemPricesScreen.ItemRow> {
      PriceList(Minecraft minecraft, int width, int height, int y) {
         super(minecraft, width, height, y, 24, 460);
      }

      void show(List<ItemPricesScreen.ItemRow> rows) {
         this.replaceEntries(rows);
      }

      int shownCount() {
         return this.children().size();
      }
   }

   private enum Sort {
      NAME,
      PRICE_UP,
      PRICE_DOWN;
   }

   private enum Source {
      COMPUTING,
      LIVE,
      SERVER,
      LAST_WORLD,
      NONE,
      FAILED;
   }
}
