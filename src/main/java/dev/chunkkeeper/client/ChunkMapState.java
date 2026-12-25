package dev.chunkkeeper.client;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.level.ChunkPos;

public final class ChunkMapState {
   private static final Set<Long> FORCED = new HashSet<>();

   private ChunkMapState() {
   }

   public static synchronized void applySnapshot(String encoded) {
      FORCED.clear();
      if (encoded != null && !encoded.isBlank()) {
         for (String token : encoded.split(";")) {
            String[] parts = token.split(",", 2);
            if (parts.length == 2) {
               try {
                  int x = Integer.parseInt(parts[0]);
                  int z = Integer.parseInt(parts[1]);
                  FORCED.add(ChunkPos.pack(x, z));
               } catch (NumberFormatException var8) {
               }
            }
         }
      }
   }

   public static synchronized boolean isForced(int x, int z) {
      return FORCED.contains(ChunkPos.pack(x, z));
   }

   public static synchronized Set<Long> snapshot() {
      return Collections.unmodifiableSet(new HashSet<>(FORCED));
   }
}
