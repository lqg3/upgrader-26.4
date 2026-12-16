package net.execheinz.upgrader.client.config;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList.Entry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class ConfigWidgets {
   static boolean itemsUsable() {
      return Items.STONE.builtInRegistryHolder().areComponentsBound();
   }

   static void open(Screen screen) {
      Minecraft.getInstance().gui.setScreen(screen);
   }

   static void numericInput(EditBox box, boolean whole, Consumer<String> responder) {
      String[] last = new String[]{box.getValue()};
      box.setResponder(text -> {
         if (!UpgraderConfigScreen.numeric(text, whole)) {
            box.setValue(last[0]);
         } else {
            last[0] = text;
            responder.accept(text);
         }
      });
   }

   static void draw(AbstractWidget widget, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      widget.extractRenderState(graphics);
   }

   static void tooltip(Screen screen, GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int mouseX, int mouseY) {
      graphics.setTooltipForNextFrame(lines, mouseX, mouseY);
   }

   static void itemTooltip(GuiGraphicsExtractor graphics, ItemStack stack, int mouseX, int mouseY) {
      Font font = Minecraft.getInstance().font;
      graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
   }

   private ConfigWidgets() {
   }

   abstract static class Row<E extends ConfigWidgets.Row<E>> extends Entry<E> {
      abstract void drawRow(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8);

      public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
         this.drawRow(graphics, this.getContentX(), this.getContentY(), this.getContentWidth(), this.getContentHeight(), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
      }
   }

   abstract static class RowList<E extends ConfigWidgets.Row<E>> extends ContainerObjectSelectionList<E> {
      private final int maxRowWidth;

      RowList(Minecraft minecraft, int width, int height, int y, int itemHeight, int maxRowWidth) {
         super(minecraft, width, height, y, itemHeight);
         this.maxRowWidth = maxRowWidth;
      }

      public int getRowWidth() {
         return Math.min(this.width - 24, this.maxRowWidth);
      }

      int contentRight() {
         return this.getRowRight() - 2;
      }

      int contentLeft() {
         return this.getRowLeft() + 2;
      }
   }
}
