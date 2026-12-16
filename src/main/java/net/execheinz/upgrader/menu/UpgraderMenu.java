package net.execheinz.upgrader.menu;

import java.util.ArrayList;
import java.util.List;
import net.execheinz.upgrader.AttemptLimiter;
import net.execheinz.upgrader.Ids;
import net.execheinz.upgrader.UpgraderConfig;
import net.execheinz.upgrader.UpgraderRegistry;
import net.execheinz.upgrader.network.ClientboundCatalogPacket;
import net.execheinz.upgrader.network.ClientboundUpgradeResultPacket;
import net.execheinz.upgrader.network.ClientboundUpgraderSyncPacket;
import net.execheinz.upgrader.network.UpgraderNetwork;
import net.execheinz.upgrader.value.ItemValues;
import net.execheinz.upgrader.value.UpgradeOdds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class UpgraderMenu extends AbstractContainerMenu {
   public static final int INPUT_SLOT = 0;
   private static final int INV_START = 1;
   private static final int INV_END = 37;
   private final Container input = new SimpleContainer(1) {
      public void setChanged() {
         super.setChanged();
         UpgraderMenu.this.slotsChanged(this);
      }
   };
   private final Player player;
   @Nullable
   private Item target;
   private int spinTicksLeft;
   private boolean pendingWin;
   private boolean catalogSent;
   private int targetCount = 1;
   private String lastSyncedTargetId = null;
   private long lastSyncedInputValue = -1L;
   private long lastSyncedTargetValue = -1L;
   private int lastSyncedCount = -1;
   private int lastSyncedCooldown = -1;

   public UpgraderMenu(int windowId, Inventory playerInventory) {
      super(UpgraderRegistry.menuType, windowId);
      this.player = playerInventory.player;
      this.addSlot(new Slot(this.input, 0, 40, 34, Slot.Section.INPUT) {
         public boolean mayPlace(ItemStack stack) {
            return !UpgraderMenu.this.isSpinning() && !ItemValues.isBlacklisted(stack.getItem());
         }

         public boolean mayPickup(Player p) {
            return !UpgraderMenu.this.isSpinning();
         }
      });

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 63 + col * 18, 160 + row * 18, Slot.Section.INVENTORY));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(playerInventory, col, 63 + col * 18, 218, Slot.Section.HOTBAR));
      }
   }

   public boolean isSpinning() {
      return this.spinTicksLeft > 0;
   }

   public ItemStack getInputStack() {
      return this.input.getItem(0);
   }

   @Nullable
   public Item getTarget() {
      return this.target;
   }

   public void setTargetClient(@Nullable Item item) {
      this.target = item;
   }

   public void setTarget(ServerPlayer serverPlayer, @Nullable Item item) {
      if (!this.isSpinning()) {
         if (item == null || !ItemValues.isBlacklisted(item)) {
            this.target = item;
            this.targetCount = 1;
            this.syncToClient(serverPlayer, true);
         }
      }
   }

   public void setCount(ServerPlayer serverPlayer, int count) {
      if (!this.isSpinning()) {
         this.targetCount = this.clampCount(count);
         this.syncToClient(serverPlayer, true);
      }
   }

   private int clampCount(int count) {
      int ceiling = UpgraderConfig.maxTargetCount;
      if (this.target != null) {
         ceiling = Math.min(ceiling, new ItemStack(this.target).getMaxStackSize());
      }

      return Math.max(1, Math.min(ceiling, count));
   }

   public void startUpgrade(ServerPlayer serverPlayer) {
      if (!this.isSpinning()) {
         ItemStack stack = this.getInputStack();
         if (!stack.isEmpty() && this.target != null) {
            if (!ItemValues.isBlacklisted(stack.getItem())) {
               if (AttemptLimiter.cooldownRemaining(serverPlayer) > 0) {
                  this.syncToClient(serverPlayer, true);
               } else {
                  AttemptLimiter.record(serverPlayer);
                  int count = this.clampCount(this.targetCount);
                  double chance = UpgradeOdds.chance(serverPlayer.level(), stack, this.target, count);
                  RandomSource random = serverPlayer.getRandom();
                  this.pendingWin = random.nextDouble() < chance;
                  this.spinTicksLeft = UpgraderConfig.spinTicks;
                  UpgraderNetwork.toClient(
                     serverPlayer,
                     new ClientboundUpgradeResultPacket(this.pendingWin, landingAngle(random, chance, this.pendingWin), this.spinTicksLeft, (float)chance)
                  );
               }
            }
         }
      }
   }

   private static float landingAngle(RandomSource random, double chance, boolean win) {
      float zone = (float)(chance * 360.0);
      float span = win ? zone : 360.0F - zone;
      float margin = Math.min(1.5F, span * 0.2F);
      float usable = Math.max(0.01F, span - margin * 2.0F);
      float offset = margin + random.nextFloat() * usable;
      return win ? offset : (zone + offset) % 360.0F;
   }

   private void applyResult() {
      ItemStack stack = this.getInputStack();
      if (!stack.isEmpty()) {
         if (this.pendingWin && this.target != null) {
            this.input.setItem(0, new ItemStack(this.target, this.clampCount(this.targetCount)));
         } else {
            this.input.setItem(0, ItemStack.EMPTY);
         }

         this.input.setChanged();
         if (this.player instanceof ServerPlayer serverPlayer) {
            serverPlayer.level()
               .playSound(
                  null,
                  serverPlayer.blockPosition(),
                  this.pendingWin ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ANVIL_LAND,
                  SoundSource.PLAYERS,
                  0.7F,
                  this.pendingWin ? 1.4F : 0.8F
               );
         }
      }
   }

   public void broadcastChanges() {
      if (this.player instanceof ServerPlayer serverPlayer) {
         if (!this.catalogSent) {
            this.catalogSent = true;
            this.sendCatalog(serverPlayer);
         }

         if (this.spinTicksLeft > 0 && --this.spinTicksLeft == 0) {
            this.applyResult();
         }

         this.syncToClient(serverPlayer, false);
      }

      super.broadcastChanges();
   }

   private void sendCatalog(ServerPlayer serverPlayer) {
      List<Item> catalog = ItemValues.catalog(serverPlayer.level());
      List<String> ids = new ArrayList<>(catalog.size());
      List<Long> values = new ArrayList<>(catalog.size());

      for (Item item : catalog) {
         ids.add(Ids.of(item));
         values.add(Math.round(ItemValues.unitValue(serverPlayer.level(), item)));
      }

      UpgraderNetwork.toClient(serverPlayer, new ClientboundCatalogPacket(ids, values));
   }

   private void syncToClient(ServerPlayer serverPlayer, boolean force) {
      String targetId = this.target == null ? "" : Ids.of(this.target);
      long inputValue = Math.round(ItemValues.stackValue(serverPlayer.level(), this.getInputStack()));
      long targetValue = this.target == null ? 0L : Math.round(ItemValues.unitValue(serverPlayer.level(), this.target));
      int count = this.clampCount(this.targetCount);
      int cooldown = AttemptLimiter.cooldownRemaining(serverPlayer);
      if (force
         || !targetId.equals(this.lastSyncedTargetId)
         || inputValue != this.lastSyncedInputValue
         || targetValue != this.lastSyncedTargetValue
         || count != this.lastSyncedCount
         || cooldown != this.lastSyncedCooldown) {
         this.lastSyncedTargetId = targetId;
         this.lastSyncedInputValue = inputValue;
         this.lastSyncedTargetValue = targetValue;
         this.lastSyncedCount = count;
         this.lastSyncedCooldown = cooldown;
         float chance = (float)UpgradeOdds.chance(inputValue, (double)targetValue * count);
         UpgraderNetwork.toClient(serverPlayer, new ClientboundUpgraderSyncPacket(targetId, count, inputValue, targetValue, chance, cooldown));
      }
   }

   public void clicked(int slotId, int button, ContainerInput clickType, Player p) {
      if (!this.isSpinning()) {
         super.clicked(slotId, button, clickType, p);
      }
   }

   public ItemStack quickMoveStack(Player p, int index) {
      if (this.isSpinning()) {
         return ItemStack.EMPTY;
      }

      Slot slot = (Slot)this.slots.get(index);
      if (slot != null && slot.hasItem()) {
         ItemStack stack = slot.getItem();
         ItemStack original = stack.copy();
         if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, 37, true)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
         }

         if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         return original;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public void removed(Player p) {
      if (this.spinTicksLeft > 0) {
         this.spinTicksLeft = 0;
         this.applyResult();
      }

      super.removed(p);
      this.clearContainer(p, this.input);
   }

   public boolean stillValid(Player p) {
      return p.isAlive();
   }
}
