package dev.chunkkeeper;

import dev.chunkkeeper.network.ForcedChunksSnapshotPayload;
import dev.chunkkeeper.network.RequestForcedChunksPayload;
import dev.chunkkeeper.network.SetForcedChunkPayload;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

public final class ChunkKeeper implements ModInitializer {
   public static final String MOD_ID = "chunkkeeper";
   public static final int MAX_FORCED_CHUNKS = 64;

   public void onInitialize() {
      PayloadTypeRegistry.serverboundPlay().register(SetForcedChunkPayload.TYPE, SetForcedChunkPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(RequestForcedChunksPayload.TYPE, RequestForcedChunksPayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ForcedChunksSnapshotPayload.TYPE, ForcedChunksSnapshotPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         SetForcedChunkPayload.TYPE, (payload, context) -> context.server().execute(() -> handleSetForced(context.player(), payload))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         RequestForcedChunksPayload.TYPE, (payload, context) -> context.server().execute(() -> sendSnapshot(context.player()))
      );
   }

   private static void handleSetForced(ServerPlayer player, SetForcedChunkPayload payload) {
      ServerLevel level = player.level();
      ChunkPos pos = new ChunkPos(payload.chunkX(), payload.chunkZ());
      long packed = pos.pack();
      boolean alreadyForced = level.getForceLoadedChunks().contains(packed);
      if (payload.forced() && !alreadyForced && level.getForceLoadedChunks().size() >= 64) {
         sendSnapshot(player);
      } else {
         level.setChunkForced(payload.chunkX(), payload.chunkZ(), payload.forced());
         sendSnapshot(player);
      }
   }

   private static void sendSnapshot(ServerPlayer player) {
      ServerLevel level = player.level();
      StringBuilder out = new StringBuilder();
      LongIterator iterator = level.getForceLoadedChunks().iterator();
      int written = 0;

      while (iterator.hasNext() && written < 64) {
         long packed = iterator.nextLong();
         if (written++ > 0) {
            out.append(';');
         }

         out.append(ChunkPos.getX(packed)).append(',').append(ChunkPos.getZ(packed));
      }

      ServerPlayNetworking.send(player, new ForcedChunksSnapshotPayload(out.toString()));
   }
}
