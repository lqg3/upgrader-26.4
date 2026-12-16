package net.execheinz.upgrader.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.execheinz.upgrader.Ids;
import net.execheinz.upgrader.network.ClientboundCatalogPacket;
import net.minecraft.world.item.Item;

public final class ClientCatalog {
   private static List<Item> items = List.of();
   private static Map<Item, Double> values = Map.of();

   public static void accept(ClientboundCatalogPacket packet) {
      List<Item> newItems = new ArrayList<>(packet.itemIds().size());
      Map<Item, Double> newValues = new HashMap<>(packet.itemIds().size());

      for (int i = 0; i < packet.itemIds().size(); i++) {
         Item item = Ids.item(packet.itemIds().get(i));
         if (item != null) {
            newItems.add(item);
            newValues.put(item, (double)packet.values().get(i).longValue());
         }
      }

      items = List.copyOf(newItems);
      values = Map.copyOf(newValues);
   }

   public static List<Item> items() {
      return items;
   }

   public static double value(Item item) {
      Double value = values.get(item);
      return value == null ? 0.0 : value;
   }

   public static boolean isReady() {
      return !items.isEmpty();
   }

   private ClientCatalog() {
   }
}
