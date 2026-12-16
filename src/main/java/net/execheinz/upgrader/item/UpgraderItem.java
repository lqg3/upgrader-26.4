package net.execheinz.upgrader.item;

import java.util.function.Consumer;
import net.execheinz.upgrader.UpgraderRegistry;
import net.execheinz.upgrader.menu.UpgraderMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class UpgraderItem extends Item {
   public UpgraderItem(Properties properties) {
      super(properties);
   }

   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      openFor(player);
      return InteractionResult.SUCCESS;
   }

   private static void openFor(Player player) {
      if (player instanceof ServerPlayer serverPlayer) {
         UpgraderRegistry.menuOpener
            .open(
               serverPlayer,
               new SimpleMenuProvider((windowId, inventory, p) -> new UpgraderMenu(windowId, inventory), Component.translatable("menu.upgrader.title"))
            );
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
      tooltip.accept(Component.translatable("item.upgrader.upgrader.desc").withStyle(ChatFormatting.GRAY));
   }
}
