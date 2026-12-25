package dev.chunkkeeper.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record ForcedChunksSnapshotPayload(String encoded) implements CustomPacketPayload {
   public static final Type<ForcedChunksSnapshotPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("chunkkeeper", "forced_chunks_snapshot"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ForcedChunksSnapshotPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ForcedChunksSnapshotPayload::encoded, ForcedChunksSnapshotPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
