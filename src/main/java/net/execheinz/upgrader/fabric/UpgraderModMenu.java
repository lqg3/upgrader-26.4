package net.execheinz.upgrader.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.execheinz.upgrader.client.config.UpgraderConfigScreen;

public class UpgraderModMenu implements ModMenuApi {
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return UpgraderConfigScreen::new;
   }
}
