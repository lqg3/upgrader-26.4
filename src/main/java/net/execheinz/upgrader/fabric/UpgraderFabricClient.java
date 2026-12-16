package net.execheinz.upgrader.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.execheinz.upgrader.UpgraderRegistry;
import net.execheinz.upgrader.client.UpgraderScreen;
import net.execheinz.upgrader.client.config.ConfigButton;
import net.execheinz.upgrader.client.config.UpgraderConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.WritableRegistry;

public class UpgraderFabricClient implements ClientModInitializer {
   public void onInitializeClient() {
      MenuScreens.register(
         (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN,
         UpgraderRegistry.menuType,
         UpgraderScreen::new
      );
      FabricClientNetwork.register();
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, context) -> dispatcher.register(
               (LiteralArgumentBuilder)ClientCommands.literal("upgraderconfig").executes(command -> {
                  Minecraft client = ((FabricClientCommandSource)command.getSource()).getClient();
                  client.schedule(() -> UpgraderConfigScreen.open(null));
                  return 1;
               })
            )
         );
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
         List<AbstractWidget> buttons = Screens.getWidgets(screen);
         if (screen instanceof TitleScreen) {
            buttons.add(ConfigButton.forTitleScreen(screen, buttons));
         } else if (screen instanceof PauseScreen && !buttons.isEmpty()) {
            buttons.add(ConfigButton.forPauseScreen(screen));
         }
      });
   }
}
