package net.execheinz.upgrader.client.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.execheinz.upgrader.ConfigSnapshot;
import net.execheinz.upgrader.network.ClientboundConfigPacket;
import net.execheinz.upgrader.network.ServerboundConfigRequestPacket;
import net.execheinz.upgrader.network.ServerboundConfigSavePacket;
import net.execheinz.upgrader.network.UpgraderNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class UpgraderConfigScreen extends Screen {
   static final int TEXT = -1;
   static final int MUTED = -6250336;
   static final int INVALID = -43691;
   static final int CHANGED = -12208;
   private static final int SERVER_TIMEOUT = 100;
   private final Screen parent;
   private ConfigSnapshot draft;
   private UpgraderConfigScreen.Mode mode;
   private Map<String, Double> serverPrices;
   private int waited;
   private Component saveError;
   private final List<UpgraderConfigScreen.SettingRow> rows = new ArrayList<>();
   private ItemPricesScreen pricesScreen;
   private Button doneButton;

   public UpgraderConfigScreen(Screen parent) {
      super(Component.translatable("config.upgrader.title"));
      this.parent = parent;
      this.draft = ConfigSnapshot.current();
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.getConnection() != null && minecraft.getSingleplayerServer() == null) {
         this.mode = UpgraderConfigScreen.Mode.LOADING;
         UpgraderNetwork.toServer(new ServerboundConfigRequestPacket());
      } else {
         this.mode = UpgraderConfigScreen.Mode.LOCAL;
      }
   }

   public static void open(Screen parent) {
      ConfigWidgets.open(new UpgraderConfigScreen(parent));
   }

   public void onServerConfig(ClientboundConfigPacket packet) {
      if (this.mode == UpgraderConfigScreen.Mode.LOADING || this.mode == UpgraderConfigScreen.Mode.NO_ANSWER) {
         this.draft = packet.config();
         this.serverPrices = packet.basePrices();
         this.mode = packet.canEdit() ? UpgraderConfigScreen.Mode.SERVER_EDIT : UpgraderConfigScreen.Mode.SERVER_VIEW;
         this.pricesScreen = null;
         this.rebuildWidgets();
      }
   }

   public void tick() {
      super.tick();
      if (this.mode == UpgraderConfigScreen.Mode.LOADING && ++this.waited > 100) {
         this.mode = UpgraderConfigScreen.Mode.NO_ANSWER;
         this.rebuildWidgets();
      }
   }

   private boolean editable() {
      return this.mode == UpgraderConfigScreen.Mode.SERVER_EDIT || this.mode == UpgraderConfigScreen.Mode.LOCAL && ConfigSnapshot.canSave();
   }

   protected void init() {
      this.rows.clear();
      this.doneButton = null;
      if (this.mode != UpgraderConfigScreen.Mode.LOADING && this.mode != UpgraderConfigScreen.Mode.NO_ANSWER) {
         UpgraderConfigScreen.SettingsList list = new UpgraderConfigScreen.SettingsList(this.minecraft, this.width, this.height - 32 - 36, 32);
         this.decimal(list, "house_edge", () -> this.draft.houseEdge, v -> this.draft.houseEdge = v, 0.01, 1.0);
         this.decimal(list, "min_chance", () -> this.draft.minChance, v -> this.draft.minChance = v, 0.0, 1.0);
         this.decimal(list, "max_chance", () -> this.draft.maxChance, v -> this.draft.maxChance = v, 0.01, 1.0);
         this.integer(list, "spin_ticks", () -> this.draft.spinTicks, v -> this.draft.spinTicks = (int)v, 20, 600);
         this.integer(list, "max_target_count", () -> this.draft.maxTargetCount, v -> this.draft.maxTargetCount = (int)v, 1, 64);
         this.integer(list, "attempt_limit", () -> this.draft.attemptLimit, v -> this.draft.attemptLimit = (int)v, 0, 10000);
         this.integer(list, "attempt_window", () -> this.draft.attemptWindowSeconds, v -> this.draft.attemptWindowSeconds = (int)v, 0, 86400);
         this.decimal(list, "global_multiplier", () -> this.draft.globalValueMultiplier, v -> this.draft.globalValueMultiplier = v, 0.01, 1000.0);
         this.addRenderableWidget(list);
         int buttonWidth = 100;
         int gap = 6;
         int x = this.width / 2 - (buttonWidth * 3 + gap * 2) / 2;
         int y = this.height - 28;
         boolean itemsUsable = ConfigWidgets.itemsUsable();
         Button prices = (Button)this.addRenderableWidget(
            Button.builder(Component.translatable("config.upgrader.item_prices"), b -> this.openPrices())
               .bounds(x, y, buttonWidth, 20)
               .tooltip(Tooltip.create(Component.translatable(itemsUsable ? "config.upgrader.item_prices.tooltip" : "config.upgrader.item_prices.unavailable")))
               .build()
         );
         prices.active = itemsUsable;
         if (this.editable()) {
            this.doneButton = (Button)this.addRenderableWidget(
               Button.builder(Component.translatable("gui.done"), b -> this.save()).bounds(x + buttonWidth + gap, y, buttonWidth, 20).build()
            );
            this.addRenderableWidget(
               Button.builder(Component.translatable("gui.cancel"), b -> this.onClose()).bounds(x + (buttonWidth + gap) * 2, y, buttonWidth, 20).build()
            );
         } else {
            this.addRenderableWidget(
               Button.builder(Component.translatable("gui.back"), b -> this.onClose()).bounds(x + buttonWidth + gap, y, buttonWidth * 2 + gap, 20).build()
            );
         }

         this.updateDone();
      } else {
         this.addRenderableWidget(
            Button.builder(Component.translatable("gui.cancel"), b -> this.onClose()).bounds(this.width / 2 - 75, this.height - 28, 150, 20).build()
         );
      }
   }

   private void openPrices() {
      if (this.pricesScreen == null) {
         this.pricesScreen = new ItemPricesScreen(this, this.draft, this.serverPrices, this.editable());
      }

      ConfigWidgets.open(this.pricesScreen);
   }

   private void save() {
      if (this.mode == UpgraderConfigScreen.Mode.SERVER_EDIT) {
         if (this.draft.encodedSize() > 30000) {
            this.saveError = Component.translatable("config.upgrader.server.too_big");
            return;
         }

         UpgraderNetwork.toServer(new ServerboundConfigSavePacket(this.draft));
      } else {
         this.draft.save();
      }

      ConfigWidgets.open(this.parent);
   }

   public void onClose() {
      ConfigWidgets.open(this.parent);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics) {
      super.extractRenderState(graphics);
      graphics.centeredText(this.font, this.title, this.width / 2, 8, -1);
      if (this.mode != UpgraderConfigScreen.Mode.LOADING && this.mode != UpgraderConfigScreen.Mode.NO_ANSWER) {
         graphics.centeredText(
            this.font, this.saveError != null ? this.saveError : this.scopeNote(), this.width / 2, 19, this.saveError != null ? -43691 : -6250336
         );
      } else {
         graphics.centeredText(
            this.font, this.scopeNote(), this.width / 2, this.height / 2 - 4, this.mode == UpgraderConfigScreen.Mode.NO_ANSWER ? -43691 : -6250336
         );
      }
   }

   private Component scopeNote() {
      return Component.translatable(switch (this.mode) {
         case LOCAL -> ConfigSnapshot.canSave() ? "config.upgrader.scope.local" : "config.upgrader.scope.read_only";
         case LOADING -> "config.upgrader.scope.loading";
         case SERVER_EDIT -> "config.upgrader.scope.server_edit";
         case SERVER_VIEW -> "config.upgrader.scope.server_view";
         case NO_ANSWER -> "config.upgrader.scope.no_answer";
      });
   }

   private void updateDone() {
      if (this.doneButton != null) {
         boolean valid = true;

         for (UpgraderConfigScreen.SettingRow row : this.rows) {
            valid &= row.valid;
         }

         this.doneButton.active = valid;
      }
   }

   private void decimal(UpgraderConfigScreen.SettingsList list, String key, DoubleSupplier get, DoubleConsumer set, double min, double max) {
      this.add(list, key, get, set, min, max, false);
   }

   private void integer(UpgraderConfigScreen.SettingsList list, String key, DoubleSupplier get, DoubleConsumer set, int min, int max) {
      this.add(list, key, get, set, min, max, true);
   }

   private void add(UpgraderConfigScreen.SettingsList list, String key, DoubleSupplier get, DoubleConsumer set, double min, double max, boolean whole) {
      UpgraderConfigScreen.SettingRow row = new UpgraderConfigScreen.SettingRow(key, get, set, min, max, whole);
      this.rows.add(row);
      list.add(row);
   }

   static String exact(double value) {
      return value == Math.rint(value) && Math.abs(value) < 1.0E15 ? Long.toString((long)value) : Double.toString(value);
   }

   static String rounded(double value) {
      return Math.abs(value) >= 100.0 ? Long.toString(Math.round(value)) : exact(Math.round(value * 10.0) / 10.0);
   }

   static boolean numeric(String text, boolean whole) {
      return text.matches(whole ? "\\d{0,10}" : "\\d{0,12}(\\.\\d{0,8})?");
   }

   static Double parse(String text) {
      if (!text.isEmpty() && !text.equals(".")) {
         try {
            return Double.parseDouble(text);
         } catch (NumberFormatException e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private enum Mode {
      LOCAL,
      LOADING,
      SERVER_EDIT,
      SERVER_VIEW,
      NO_ANSWER;
   }

   private final class SettingRow extends ConfigWidgets.Row<UpgraderConfigScreen.SettingRow> {
      private static final int BOX_WIDTH = 80;
      private final Component label;
      private final EditBox box;
      private boolean valid;

      SettingRow(String key, DoubleSupplier get, DoubleConsumer set, double min, double max, boolean whole) {
         this.label = Component.translatable("config.upgrader." + key);
         double current = get.getAsDouble();
         this.valid = current >= min && current <= max;
         Component tooltip = Component.translatable("config.upgrader." + key + ".tooltip")
            .append("\n")
            .append(Component.translatable("config.upgrader.range", new Object[]{UpgraderConfigScreen.exact(min), UpgraderConfigScreen.exact(max)}));
         this.box = new EditBox(UpgraderConfigScreen.this.font, 0, 0, 80, 16, this.label);
         this.box.setMaxLength(24);
         this.box.setValue(UpgraderConfigScreen.exact(current));
         this.box.setTooltip(Tooltip.create(tooltip));
         this.box.setTextColor(this.valid ? -1 : -43691);
         this.box.setEditable(UpgraderConfigScreen.this.editable());
         ConfigWidgets.numericInput(this.box, whole, text -> {
            Double value = UpgraderConfigScreen.parse(text);
            this.valid = value != null && value >= min && value <= max;
            this.box.setTextColor(this.valid ? -1 : -43691);
            if (this.valid) {
               set.accept(value);
            }

            UpgraderConfigScreen.this.updateDone();
         });
      }

      @Override
      void drawRow(GuiGraphicsExtractor graphics, int left, int top, int width, int height, int mouseX, int mouseY, float partialTick) {
         int boxX = left + width - 80;
         String text = UpgraderConfigScreen.this.font.plainSubstrByWidth(this.label.getString(), boxX - left - 6);
         graphics.text(UpgraderConfigScreen.this.font, text, left, top + height / 2 - 4, this.valid ? -1 : -43691);
         this.box.setX(boxX);
         this.box.setY(top + (height - 16) / 2);
         ConfigWidgets.draw(this.box, graphics, mouseX, mouseY, partialTick);
      }

      public List<? extends GuiEventListener> children() {
         return List.of(this.box);
      }

      public List<? extends NarratableEntry> narratables() {
         return List.of(this.box);
      }
   }

   private static final class SettingsList extends ConfigWidgets.RowList<UpgraderConfigScreen.SettingRow> {
      SettingsList(Minecraft minecraft, int width, int height, int y) {
         super(minecraft, width, height, y, 24, 340);
      }

      void add(UpgraderConfigScreen.SettingRow row) {
         this.addEntry(row);
      }
   }
}
