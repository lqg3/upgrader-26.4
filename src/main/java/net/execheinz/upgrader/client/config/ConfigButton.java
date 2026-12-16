package net.execheinz.upgrader.client.config;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

public class ConfigButton extends Button {
   public static final int SIZE = 20;
   private static final Identifier ICON = Identifier.fromNamespaceAndPath("upgrader", "textures/item/upgrader.png");

   public ConfigButton(int x, int y, Screen parent) {
      super(x, y, 20, 20, Component.translatable("config.upgrader.title"), button -> ConfigWidgets.open(new UpgraderConfigScreen(parent)), DEFAULT_NARRATION);
      this.setTooltip(Tooltip.create(Component.translatable("config.upgrader.title")));
   }

   public static ConfigButton forTitleScreen(Screen screen, List<? extends GuiEventListener> widgets) {
      int x = screen.width / 2 - 124 - 20 - 4;
      int y = screen.height / 4 + 48 + 84;

      for (GuiEventListener listener : widgets) {
         if (listener instanceof AbstractWidget widget
            && widget.getMessage().getContents() instanceof TranslatableContents text
            && text.getKey().equals("options.language")) {
            x = widget.getX() - 20 - 4;
            y = widget.getY();
            break;
         }
      }

      while (x >= 0 && overlapsAny(x, y, widgets)) {
         x -= 24;
      }

      return new ConfigButton(Math.max(x, 0), y, screen);
   }

   private static boolean overlapsAny(int x, int y, List<? extends GuiEventListener> widgets) {
      for (GuiEventListener listener : widgets) {
         if (listener instanceof AbstractWidget widget
            && widget.isVisible()
            && x < widget.getX() + widget.getWidth()
            && widget.getX() < x + 20
            && y < widget.getY() + widget.getHeight()
            && widget.getY() < y + 20) {
            return true;
         }
      }

      return false;
   }

   public static ConfigButton forPauseScreen(Screen screen) {
      return new ConfigButton(4, screen.height - 20 - 4, screen);
   }

   protected void extractContents(GuiGraphicsExtractor graphics) {
      this.extractDefaultSprite(graphics);
      this.drawIcon(graphics);
   }

   private void drawIcon(GuiGraphicsExtractor graphics) {
      graphics.blit(GuiPipeline.TEXTURED, ICON, this.getX() + 2, this.getY() + 2, 0.0F, 0.0F, 16, 16, 16, 16);
   }
}
