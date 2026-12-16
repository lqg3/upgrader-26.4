package net.execheinz.upgrader;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class AttemptLimiter {
   private static final Map<UUID, Deque<Long>> ATTEMPTS = new HashMap<>();

   public static int cooldownRemaining(ServerPlayer player) {
      int limit = UpgraderConfig.attemptLimit;
      int window = UpgraderConfig.attemptWindowSeconds;
      if (limit > 0 && window > 0) {
         Deque<Long> recent = ATTEMPTS.get(player.getUUID());
         if (recent == null) {
            return 0;
         }

         long windowMs = window * 1000L;
         prune(recent, windowMs);
         if (recent.isEmpty()) {
            ATTEMPTS.remove(player.getUUID());
            return 0;
         }

         if (recent.size() < limit) {
            return 0;
         }

         long freeAt = recent.peekFirst() + windowMs;
         return (int)Math.max(1L, (freeAt - System.currentTimeMillis() + 999L) / 1000L);
      } else {
         return 0;
      }
   }

   public static void record(ServerPlayer player) {
      if (UpgraderConfig.attemptLimit > 0 && UpgraderConfig.attemptWindowSeconds > 0) {
         Deque<Long> recent = ATTEMPTS.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
         prune(recent, UpgraderConfig.attemptWindowSeconds * 1000L);
         recent.addLast(System.currentTimeMillis());
      }
   }

   public static void forget(UUID playerId) {
      ATTEMPTS.remove(playerId);
   }

   private static void prune(Deque<Long> recent, long windowMs) {
      long cutoff = System.currentTimeMillis() - windowMs;

      while (!recent.isEmpty() && recent.peekFirst() <= cutoff) {
         recent.removeFirst();
      }
   }

   private AttemptLimiter() {
   }
}
