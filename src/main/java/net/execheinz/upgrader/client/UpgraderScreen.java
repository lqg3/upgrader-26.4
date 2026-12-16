package net.execheinz.upgrader.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import net.execheinz.upgrader.UpgraderConfig;
import net.execheinz.upgrader.menu.UpgraderMenu;
import net.execheinz.upgrader.network.ClientboundUpgradeResultPacket;
import net.execheinz.upgrader.network.ClientboundUpgraderSyncPacket;
import net.execheinz.upgrader.network.ServerboundSetCountPacket;
import net.execheinz.upgrader.network.ServerboundSetTargetPacket;
import net.execheinz.upgrader.network.ServerboundStartUpgradePacket;
import net.execheinz.upgrader.network.UpgraderNetwork;
import net.execheinz.upgrader.value.UpgradeOdds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class UpgraderScreen extends AbstractContainerScreen<UpgraderMenu> {
   static final int WIDTH = 288;
   static final int HEIGHT = 240;
   private static final int CARD_L_X1 = 8;
   private static final int CARD_R_X1 = 198;
   private static final int CARD_W = 82;
   private static final int CARD_Y1 = 22;
   private static final int CARD_Y2 = 116;
   static final int INPUT_X = 40;
   static final int INPUT_Y = 34;
   private static final int TARGET_X = 230;
   private static final int TARGET_Y = 34;
   private static final float WHEEL_CX = 144.0F;
   private static final float WHEEL_CY = 70.0F;
   private static final float RING_IN = 30.0F;
   private static final float RING_OUT = 41.0F;
   private static final float TICK_IN = 43.0F;
   private static final float TICK_OUT = 47.0F;
   private static final int HINT_Y = 56;
   private static final int ROW_Y = 122;
   private static final int ROW_H = 22;
   static final int INV_X = 63;
   static final int INV_Y = 160;
   static final int HOTBAR_Y = 218;
   private static final int PICKER_X1 = 8;
   private static final int PICKER_Y1 = 18;
   private static final int PICKER_X2 = 280;
   private static final int PICKER_Y2 = 232;
   private static final int GRID_X = 18;
   private static final int GRID_Y = 44;
   private static final int GRID_COLS = 14;
   private static final int GRID_ROWS = 9;
   private static final int CELL = 18;
   private static final int ROOT_BORDER = -13024934;
   private static final int ROOT_TOP = -15262940;
   private static final int ROOT_BOTTOM = -15789542;
   private static final int CARD_BORDER = -13749180;
   private static final int CARD_TOP = -14802128;
   private static final int CARD_BOTTOM = -15328732;
   private static final int HEX = 785097294;
   private static final int SLOT_BG = -16052974;
   private static final int SLOT_BORDER = -12761506;
   private static final int TEXT = -1643790;
   private static final int TEXT_DIM = -7892829;
   private static final int TRACK = -14538698;
   private static final int ZONE_FROM = -8090;
   private static final int ZONE_TO = -1144277;
   private static final int GOLD = -865972;
   private long inputValue;
   private long targetValue;
   private float chance;
   private int targetCount = 1;
   private int cooldownSeconds;
   private boolean spinning;
   private long spinStartMs;
   private long spinDurationMs;
   private float spinTotalAngle;
   private float spinChance;
   private boolean spinWin;
   private int spinTicks;
   private long resultFlashUntil;
   private boolean lastResultWin;
   private boolean spun;
   private boolean pickerOpen;
   private EditBox searchBox;
   private List<ItemStack> catalog;
   private List<ItemStack> filtered = List.of();
   private int scrollRow;
   private StyledButton upgradeButton;
   private final List<StyledButton> presets = new ArrayList<>();
   private static final int AMOUNT_Y = 80;
   private static final int AMOUNT_H = 12;
   private static final int BAR_Y = 98;
   private static final int BAR_H = 5;
   private static final int PAD = 8;

   public UpgraderScreen(UpgraderMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 288, 240);
      this.inventoryLabelX = 63;
      this.inventoryLabelY = 150;
   }

   protected void init() {
      super.init();
      this.presets.clear();
      this.upgradeButton = StyledButton.gold(
         this.leftPos + 8,
         this.topPos + 122,
         141,
         22,
         Component.translatable("gui.upgrader.upgrade"),
         b -> UpgraderNetwork.toServer(new ServerboundStartUpgradePacket())
      );
      this.addRenderableWidget(this.upgradeButton);
      this.addPreset(0, "x2", -1643790, () -> this.targetValueFor(this.inputValue * 2.0));
      this.addPreset(1, "x4", -1643790, () -> this.targetValueFor(this.inputValue * 4.0));
      this.addPreset(2, "x8", -1643790, () -> this.targetValueFor(this.inputValue * 8.0));
      this.addPreset(3, "30%", -1550516, () -> this.targetValueForChance(0.3));
      this.addPreset(4, "50%", -865972, () -> this.targetValueForChance(0.5));
      this.addPreset(5, "70%", -11740828, () -> this.targetValueForChance(0.7));
      this.searchBox = new EditBox(this.font, this.leftPos + 14, this.topPos + 24, 260, 14, Component.translatable("gui.upgrader.search"));
      this.searchBox.setMaxLength(64);
      this.searchBox.setHint(Component.translatable("gui.upgrader.search").withStyle(ChatFormatting.DARK_GRAY));
      this.searchBox.setResponder(text -> {
         this.scrollRow = 0;
         this.refilter();
      });
   }

   private void addPreset(int index, String label, int color, DoubleSupplier wantedValue) {
      StyledButton button = StyledButton.chip(
         this.leftPos + 155 + index * 21, this.topPos + 122, 20, 22, Component.literal(label), color, b -> this.applyPreset(wantedValue.getAsDouble())
      );
      this.presets.add(button);
      this.addRenderableWidget(button);
   }

   public void onSync(ClientboundUpgraderSyncPacket packet) {
      this.inputValue = packet.inputValue();
      this.targetValue = packet.targetValue();
      this.chance = packet.chance();
      this.targetCount = packet.targetCount();
      this.cooldownSeconds = packet.cooldownSeconds();
   }

   public void onResult(ClientboundUpgradeResultPacket packet) {
      this.spinning = true;
      this.spun = true;
      this.spinStartMs = System.currentTimeMillis();
      this.spinDurationMs = Math.max(1L, packet.durationTicks() * 50L);
      this.spinChance = packet.chance();
      this.spinWin = packet.success();
      this.spinTicks = 0;
      this.spinTotalAngle = 1800.0F + packet.landingAngle();
      this.resultFlashUntil = 0L;
      if (this.pickerOpen) {
         this.closePicker();
      }
   }

   protected void containerTick() {
      super.containerTick();
      if (this.spinning) {
         float progress = this.progress();
         if (progress >= 1.0F) {
            this.spinning = false;
            this.lastResultWin = this.spinWin;
            this.resultFlashUntil = System.currentTimeMillis() + 1600L;
            this.playUi(this.spinWin ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ANVIL_LAND, this.spinWin ? 1.5F : 0.7F);
         } else {
            int interval = progress < 0.55F ? 2 : (progress < 0.85F ? 4 : 7);
            if (this.spinTicks % interval == 0) {
               this.playUi(SoundEvents.NOTE_BLOCK_HAT, 1.7F);
            }

            this.spinTicks++;
         }
      }
   }

   private void playUi(Holder<SoundEvent> sound, float pitch) {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.35F));
      }
   }

   private void playUi(SoundEvent sound, float pitch) {
      this.playUi(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), pitch);
   }

   private float progress() {
      return Math.clamp((float)(System.currentTimeMillis() - this.spinStartMs) / (float)this.spinDurationMs, 0.0F, 1.0F);
   }

   private float needleAngle() {
      if (!this.spun) {
         return 0.0F;
      }

      float eased = 1.0F - (float)Math.pow(1.0F - this.progress(), 3.0);
      return eased * this.spinTotalAngle % 360.0F;
   }

   private float displayedChance() {
      return !this.spinning && this.resultFlashUntil <= System.currentTimeMillis() ? this.chance : this.spinChance;
   }

   public void extractRenderState(GuiGraphicsExtractor graphics) {
      boolean ready = !this.spinning && !this.pickerOpen;
      if (this.upgradeButton != null) {
         this.upgradeButton.active = ready
            && this.cooldownSeconds <= 0
            && !((UpgraderMenu)this.menu).getInputStack().isEmpty()
            && ((UpgraderMenu)this.menu).getTarget() != null;
         this.upgradeButton
            .setMessage(
               this.cooldownSeconds > 0
                  ? Component.translatable("gui.upgrader.cooldown", new Object[]{this.cooldownSeconds})
                  : Component.translatable("gui.upgrader.upgrade")
            );
         this.upgradeButton.setVisible(!this.pickerOpen);
      }

      for (StyledButton preset : this.presets) {
         preset.active = ready && this.inputValue > 0L;
         preset.setVisible(!this.pickerOpen);
      }

      if (this.pickerOpen) {
         graphics.extractWithoutMouse(() -> super.extractRenderState(graphics));
         graphics.nextStratum();
         this.renderPicker(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
      } else {
         super.extractRenderState(graphics);
         this.renderTargetTooltip(graphics, graphics.mouseX(), graphics.mouseY());
      }
   }

   public void extractBackground(GuiGraphicsExtractor graphics) {
      super.extractBackground(graphics);
      int x = this.leftPos;
      int y = this.topPos;
      WheelRenderer.cached(graphics, "panel", "288x240", x, y, 288, 240, () -> {
         WheelRenderer.card(graphics, x, y, x + 288, y + 240, 6, -13024934, -15262940, -15789542);
         this.renderCard(graphics, x + 8, y + 22);
         this.renderCard(graphics, x + 198, y + 22);
         slot(graphics, x + 40, y + 34);
         slot(graphics, x + 230, y + 34);
         this.renderInventoryBg(graphics);
      });
      this.renderCardText(graphics);
      this.renderAmount(graphics);
      this.renderWheel(graphics);
   }

   private int maxCount() {
      Item target = ((UpgraderMenu)this.menu).getTarget();
      return target == null ? 1 : Math.max(1, new ItemStack(target).getMaxStackSize());
   }

   private void renderAmount(GuiGraphicsExtractor graphics) {
      if (((UpgraderMenu)this.menu).getTarget() != null) {
         int x1 = this.leftPos + 198;
         int cx = x1 + 41;
         int max = this.maxCount();
         graphics.centeredText(this.font, Component.translatable("gui.upgrader.amount"), cx, this.topPos + 80 - 10, -7892829);
         WheelRenderer.card(graphics, x1 + 8, this.topPos + 80, x1 + 8 + 12, this.topPos + 80 + 12, 3, -12761506, -14802128, -15328732);
         graphics.centeredText(this.font, Component.literal("-"), x1 + 8 + 6, this.topPos + 80 + 2, this.targetCount > 1 ? -1643790 : -7892829);
         WheelRenderer.card(graphics, x1 + 82 - 8 - 12, this.topPos + 80, x1 + 82 - 8, this.topPos + 80 + 12, 3, -12761506, -14802128, -15328732);
         graphics.centeredText(this.font, Component.literal("+"), x1 + 82 - 8 - 6, this.topPos + 80 + 2, this.targetCount < max ? -1643790 : -7892829);
         graphics.centeredText(this.font, Component.literal(Integer.toString(this.targetCount)), cx, this.topPos + 80 + 2, -865972);
         int barX1 = x1 + 8;
         int barX2 = x1 + 82 - 8;
         WheelRenderer.roundedRect(graphics, barX1, this.topPos + 98, barX2, this.topPos + 98 + 5, 2, -14538698);
         if (max > 1) {
            int filled = barX1 + Math.round((float)((barX2 - barX1) * (this.targetCount - 1)) / (max - 1));
            WheelRenderer.roundedRect(graphics, barX1, this.topPos + 98, Math.max(barX1 + 2, filled), this.topPos + 98 + 5, 2, -8090, -1144277);
            WheelRenderer.roundedRect(graphics, filled - 2, this.topPos + 98 - 2, filled + 2, this.topPos + 98 + 5 + 2, 2, -865972);
         }
      }
   }

   private boolean clickAmount(double mouseX, double mouseY) {
      if (((UpgraderMenu)this.menu).getTarget() == null) {
         return false;
      } else {
         int x1 = this.leftPos + 198;
         int max = this.maxCount();
         int mx = (int)mouseX;
         int my = (int)mouseY;
         if (inBox(mx, my, x1 + 8, this.topPos + 80, 12, 12)) {
            this.sendCount(this.targetCount - 1);
            return true;
         } else if (inBox(mx, my, x1 + 82 - 8 - 12, this.topPos + 80, 12, 12)) {
            this.sendCount(this.targetCount + 1);
            return true;
         } else {
            int barX1 = x1 + 8;
            int barX2 = x1 + 82 - 8;
            if (inBox(mx, my, barX1, this.topPos + 98 - 4, barX2 - barX1, 13) && max > 1) {
               float t = Math.clamp((float)(mx - barX1) / (barX2 - barX1), 0.0F, 1.0F);
               this.sendCount(1 + Math.round(t * (max - 1)));
               return true;
            } else {
               return false;
            }
         }
      }
   }

   private void sendCount(int count) {
      int clamped = Math.clamp(count, 1, this.maxCount());
      if (clamped != this.targetCount) {
         this.targetCount = clamped;
         UpgraderNetwork.toServer(new ServerboundSetCountPacket(clamped));
         this.playUi(SoundEvents.UI_BUTTON_CLICK, 1.2F);
      }
   }

   private void renderCard(GuiGraphicsExtractor graphics, int x1, int y1) {
      int x2 = x1 + 82;
      int y2 = this.topPos + 116;
      WheelRenderer.card(graphics, x1, y1, x2, y2, 5, -13749180, -14802128, -15328732);
      WheelRenderer.hexGrid(graphics, x1 + 2, y1 + 2, x2 - 2, y2 - 2, 9.0F, 785097294);
   }

   private void renderCardText(GuiGraphicsExtractor graphics) {
      int x = this.leftPos;
      int y = this.topPos;
      int leftCx = x + 8 + 41;
      int rightCx = x + 198 + 41;
      if (((UpgraderMenu)this.menu).getInputStack().isEmpty()) {
         int next = this.wrapped(graphics, Component.translatable("gui.upgrader.pick_input"), leftCx, y + 56, 72, -1643790);
         this.wrapped(graphics, Component.translatable("gui.upgrader.pick_input_hint"), leftCx, next + 3, 72, -7892829);
      } else {
         graphics.centeredText(this.font, Component.translatable("gui.upgrader.value", new Object[]{format(this.inputValue)}), leftCx, y + 60, -7892829);
      }

      Item target = ((UpgraderMenu)this.menu).getTarget();
      if (target == null) {
         int next = this.wrapped(graphics, Component.translatable("gui.upgrader.pick_target"), rightCx, y + 56, 72, -1643790);
         this.wrapped(graphics, Component.translatable("gui.upgrader.pick_target_hint"), rightCx, next + 3, 72, -7892829);
      } else {
         graphics.item(new ItemStack(target), x + 230 + 1, y + 34 + 1);
         graphics.centeredText(this.font, Component.translatable("gui.upgrader.value", new Object[]{format(this.targetValue)}), rightCx, y + 60, -7892829);
      }
   }

   private void renderWheel(GuiGraphicsExtractor graphics) {
      float cx = this.leftPos + 144.0F;
      float cy = this.topPos + 70.0F;
      float shown = this.displayedChance();
      float needle = this.needleAngle();
      float sweep = Math.max(shown * 360.0F, 1.2F);
      int face = 100;
      WheelRenderer.cached(graphics, "wheel", Math.round(sweep * 100.0F), Math.round(cx) - face / 2, Math.round(cy) - face / 2, face, face, () -> {
         WheelRenderer.disc(graphics, cx, cy, 49.0F, -15592163);
         WheelRenderer.tickRing(graphics, cx, cy, 43.0F, 47.0F, 0.0F, 60, 5, -13024934, -9734766);
         WheelRenderer.arc(graphics, cx, cy, 30.0F, 41.0F, 0.0F, 360.0F, -14538698);
         WheelRenderer.arc(graphics, cx, cy, 30.0F, 41.0F, 0.0F, sweep, -8090, -1144277);
         WheelRenderer.disc(graphics, cx, cy, 29.0F, -15592163);
      });
      WheelRenderer.movingArc(graphics, cx, cy, 28.0F, 42.0F, needle - 0.8F, 1.6F, -1);
      WheelRenderer.pointer(graphics, cx, cy, 43.0F, 49.0F, needle, 4.5F, -865972);
      Component percent = Component.literal(String.format(Locale.ROOT, "%.2f%%", shown * 100.0F));
      graphics.pose().pushMatrix();
      graphics.pose().translate(cx, cy - 12.0F);
      graphics.pose().scale(1.4F, 1.4F);
      graphics.centeredText(this.font, percent, 0, 0, WheelRenderer.chanceColor(shown));
      graphics.pose().popMatrix();
      long now = System.currentTimeMillis();
      Component caption;
      if (this.spinning) {
         caption = Component.translatable("gui.upgrader.spinning").withStyle(ChatFormatting.YELLOW);
      } else if (this.resultFlashUntil > now) {
         caption = this.lastResultWin
            ? Component.translatable("gui.upgrader.success").withStyle(ChatFormatting.GREEN)
            : Component.translatable("gui.upgrader.failure").withStyle(ChatFormatting.RED);
      } else {
         caption = Component.translatable("gui.upgrader.chance");
      }

      graphics.centeredText(this.font, caption, (int)cx, (int)cy + 4, -7892829);
   }

   private void renderInventoryBg(GuiGraphicsExtractor graphics) {
      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            slot(graphics, this.leftPos + 63 + col * 18, this.topPos + 160 + row * 18);
         }
      }

      for (int col = 0; col < 9; col++) {
         slot(graphics, this.leftPos + 63 + col * 18, this.topPos + 218);
      }
   }

   protected void extractLabels(GuiGraphicsExtractor graphics) {
      graphics.pose().pushMatrix();
      graphics.pose().translate(144.0F, 6.0F);
      graphics.pose().scale(1.5F, 1.5F);
      graphics.centeredText(this.font, this.title, 0, 0, -1643790);
      graphics.pose().popMatrix();
      graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -7892829, false);
   }

   private void renderTargetTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      Item target = ((UpgraderMenu)this.menu).getTarget();
      if (target != null && inBox(mouseX, mouseY, this.leftPos + 230, this.topPos + 34, 18, 18)) {
         graphics.setTooltipForNextFrame(this.font, new ItemStack(target), mouseX, mouseY);
      }
   }

   private void renderPicker(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      WheelRenderer.card(graphics, this.leftPos + 8, this.topPos + 18, this.leftPos + 280, this.topPos + 232, 5, -13024934, -15592163, -15921130);
      this.searchBox.extractRenderState(graphics);
      int first = this.scrollRow * 14;
      ItemStack hovered = null;

      for (int i = 0; i < 126; i++) {
         int index = first + i;
         if (index >= this.filtered.size()) {
            break;
         }

         int cx = this.leftPos + 18 + i % 14 * 18;
         int cy = this.topPos + 44 + i / 14 * 18;
         boolean over = inBox(mouseX, mouseY, cx, cy, 18, 18);
         graphics.fill(cx, cy, cx + 18, cy + 18, over ? -12827296 : -16052974);
         ItemStack stack = this.filtered.get(index);
         graphics.item(stack, cx + 1, cy + 1);
         if (over) {
            hovered = stack;
         }
      }

      int pages = Math.max(1, this.maxScrollRow() + 1);
      graphics.centeredText(
         this.font,
         Component.translatable("gui.upgrader.picker_footer", new Object[]{this.filtered.size(), this.scrollRow + 1, pages}),
         this.leftPos + 144,
         this.topPos + 232 - 14,
         -7892829
      );
      if (hovered != null) {
         List<Component> lines = new ArrayList<>();
         lines.add(hovered.getHoverName());
         long value = Math.round(ClientCatalog.value(hovered.getItem()));
         lines.add(Component.translatable("gui.upgrader.value", new Object[]{format(value)}).withStyle(ChatFormatting.GRAY));
         ItemStack input = ((UpgraderMenu)this.menu).getInputStack();
         if (!input.isEmpty()) {
            double estimate = UpgradeOdds.chance(this.inputValue, ClientCatalog.value(hovered.getItem()));
            lines.add(
               Component.translatable("gui.upgrader.estimate", new Object[]{String.format(Locale.ROOT, "%.2f%%", estimate * 100.0)})
                  .withStyle(ChatFormatting.DARK_GRAY)
            );
         }

         graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
      }
   }

   private void ensureCatalog() {
      List<Item> items = ClientCatalog.items();
      if (!items.isEmpty()) {
         if (this.catalog == null || this.catalog.size() != items.size()) {
            this.catalog = new ArrayList<>(items.size());

            for (Item item : items) {
               this.catalog.add(new ItemStack(item));
            }
         }
      }
   }

   private void openPicker() {
      this.ensureCatalog();
      if (this.catalog != null) {
         this.pickerOpen = true;
         this.scrollRow = 0;
         this.searchBox.setValue("");
         this.searchBox.setFocused(true);
         this.refilter();
      }
   }

   private void closePicker() {
      this.pickerOpen = false;
      this.searchBox.setFocused(false);
   }

   private void refilter() {
      String query = this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
      if (query.isEmpty()) {
         this.filtered = this.catalog;
      } else {
         List<ItemStack> matches = new ArrayList<>();

         for (ItemStack stack : this.catalog) {
            String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            String id = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
            if (name.contains(query) || id.contains(query)) {
               matches.add(stack);
            }
         }

         this.filtered = matches;
      }
   }

   private int maxScrollRow() {
      int rows = (this.filtered.size() + 14 - 1) / 14;
      return Math.max(0, rows - 9);
   }

   private double targetValueFor(double wanted) {
      return wanted;
   }

   private double targetValueForChance(double wantedChance) {
      return UpgraderConfig.houseEdge * this.inputValue / wantedChance;
   }

   private void applyPreset(double wantedValue) {
      this.ensureCatalog();
      if (this.catalog != null && !(wantedValue <= 0.0)) {
         Item best = null;
         double bestDistance = Double.MAX_VALUE;

         for (ItemStack stack : this.catalog) {
            double value = ClientCatalog.value(stack.getItem());
            double distance = Math.abs(value - wantedValue);
            if (distance < bestDistance) {
               bestDistance = distance;
               best = stack.getItem();
            }
         }

         if (best != null) {
            UpgraderNetwork.toServer(ServerboundSetTargetPacket.of(best));
            this.playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F);
         }
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      return this.handleClick(event.x(), event.y(), event.button(), () -> this.searchBox.mouseClicked(event, doubleClick))
         ? true
         : super.mouseClicked(event, doubleClick);
   }

   private boolean handleClick(double mouseX, double mouseY, int button, BooleanSupplier searchBoxClick) {
      if (!this.pickerOpen) {
         if (!this.spinning && this.clickAmount(mouseX, mouseY)) {
            return true;
         }

         if (!this.spinning && inBox((int)mouseX, (int)mouseY, this.leftPos + 230, this.topPos + 34, 18, 18)) {
            if (button == 3) {
               UpgraderNetwork.toServer(ServerboundSetTargetPacket.clear());
            } else {
               this.openPicker();
            }

            this.playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F);
            return true;
         } else {
            return false;
         }
      } else {
         if (searchBoxClick.getAsBoolean()) {
            this.searchBox.setFocused(true);
            return true;
         }

         this.searchBox.setFocused(false);
         int first = this.scrollRow * 14;

         for (int i = 0; i < 126; i++) {
            int index = first + i;
            if (index >= this.filtered.size()) {
               break;
            }

            int cx = this.leftPos + 18 + i % 14 * 18;
            int cy = this.topPos + 44 + i / 14 * 18;
            if (inBox((int)mouseX, (int)mouseY, cx, cy, 18, 18)) {
               UpgraderNetwork.toServer(ServerboundSetTargetPacket.of(this.filtered.get(index).getItem()));
               this.playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F);
               this.closePicker();
               return true;
            }
         }

         if (!inBox((int)mouseX, (int)mouseY, this.leftPos + 8, this.topPos + 18, 272, 214)) {
            this.closePicker();
         }

         return true;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.pickerOpen) {
         this.scrollRow = Math.clamp(this.scrollRow - (int)Math.signum(scrollY), 0, this.maxScrollRow());
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      return this.handleKeyPress(event.key(), () -> this.searchBox.keyPressed(event)) ? true : super.keyPressed(event);
   }

   public boolean charTyped(CharacterEvent event) {
      if (this.pickerOpen) {
         this.searchBox.charTyped(event);
         return true;
      } else {
         return super.charTyped(event);
      }
   }

   private boolean handleKeyPress(int keyCode, BooleanSupplier searchBoxKey) {
      if (!this.pickerOpen) {
         return false;
      } else if (keyCode == 41) {
         this.closePicker();
         return true;
      } else {
         searchBoxKey.getAsBoolean();
         return true;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static void slot(GuiGraphicsExtractor graphics, int x, int y) {
      WheelRenderer.rect(graphics, x - 1, y - 1, x + 19, y + 19, -12761506);
      WheelRenderer.rect(graphics, x, y, x + 18, y + 18, -16052974);
   }

   private static boolean inBox(int mouseX, int mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
   }

   private int wrapped(GuiGraphicsExtractor graphics, Component text, int cx, int y, int width, int color) {
      for (FormattedCharSequence line : this.font.split(text, width)) {
         graphics.text(this.font, line, cx - this.font.width(line) / 2, y, color, false);
         y += 9;
      }

      return y;
   }

   private static String format(long value) {
      if (value >= 1000000L) {
         return String.format(Locale.ROOT, "%.1fM", value / 1000000.0);
      } else {
         return value >= 10000L ? String.format(Locale.ROOT, "%.1fK", value / 1000.0) : Long.toString(value);
      }
   }
}
