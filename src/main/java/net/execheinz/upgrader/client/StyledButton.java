package net.execheinz.upgrader.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;

public class StyledButton extends Button {
   private static final int DISABLED_BORDER = -14012612;
   private static final int DISABLED_TOP = -14209992;
   private static final int DISABLED_BOTTOM = -14670802;
   private static final int DISABLED_TEXT = -10854030;
   private final int border;
   private final int top;
   private final int bottom;
   private final int textColor;
   private final int chevronColor;

   public StyledButton(
      int x, int y, int width, int height, Component message, int border, int top, int bottom, int textColor, int chevronColor, OnPress onPress
   ) {
      super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
      this.border = border;
      this.top = top;
      this.bottom = bottom;
      this.textColor = textColor;
      this.chevronColor = chevronColor;
   }

   public static StyledButton gold(int x, int y, int width, int height, Component message, OnPress onPress) {
      return new StyledButton(x, y, width, height, message, -9546730, -2049979, -5209569, -14411261, -14411261, onPress);
   }

   public static StyledButton chip(int x, int y, int width, int height, Component message, int textColor, OnPress onPress) {
      return new StyledButton(x, y, width, height, message, -13024934, -14275526, -14802130, textColor, 0, onPress);
   }

   protected void extractContents(GuiGraphicsExtractor graphics) {
      int x1 = this.getX();
      int y1 = this.getY();
      int x2 = x1 + this.width;
      int y2 = y1 + this.height;
      boolean lit = this.active && this.isHovered();
      int borderColor = this.active ? (lit ? WheelRenderer.lerpColor(this.border, -1, 0.35F) : this.border) : -14012612;
      int topColor = this.active ? (lit ? WheelRenderer.lerpColor(this.top, -1, 0.18F) : this.top) : -14209992;
      int bottomColor = this.active ? (lit ? WheelRenderer.lerpColor(this.bottom, -1, 0.18F) : this.bottom) : -14670802;
      WheelRenderer.card(graphics, x1, y1, x2, y2, 4, borderColor, topColor, bottomColor);
      Font font = Minecraft.getInstance().font;
      int labelColor = this.active ? this.textColor : -10854030;
      int textWidth = font.width(this.getMessage());
      int chevronSpace = this.chevronColor != 0 ? 12 : 0;
      int textX = x1 + (this.width - textWidth + chevronSpace) / 2;
      int textY = y1 + (this.height - 8) / 2;
      if (this.chevronColor != 0) {
         drawChevron(graphics, textX - 11, textY + 1, this.active ? this.chevronColor : -10854030);
      }

      graphics.text(font, this.getMessage(), textX, textY, labelColor, false);
   }

   private static void drawChevron(GuiGraphicsExtractor graphics, int x, int y, int color) {
      for (int row = 0; row < 3; row++) {
         graphics.fill(x + 3 - row, y + row, x + 4 - row, y + row + 1, color);
         graphics.fill(x + 3 + row, y + row, x + 4 + row, y + row + 1, color);
         graphics.fill(x + 3 - row, y + row + 3, x + 4 - row, y + row + 4, color);
         graphics.fill(x + 3 + row, y + row + 3, x + 4 + row, y + row + 4, color);
      }
   }
}
