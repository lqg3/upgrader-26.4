package net.execheinz.upgrader;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

public final class Ids {
   public static String of(Item item) {
      Identifier key = BuiltInRegistries.ITEM.getKey(item);
      return key == null ? "" : key.toString();
   }

   @Nullable
   public static Item item(String id) {
      if (id != null && !id.isEmpty()) {
         Identifier key = Identifier.tryParse(id);
         return key == null ? null : (Item)BuiltInRegistries.ITEM.getValue(key);
      } else {
         return null;
      }
   }

   private Ids() {
   }
}
