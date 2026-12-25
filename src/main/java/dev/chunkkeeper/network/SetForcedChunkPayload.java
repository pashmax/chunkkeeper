package dev.chunkkeeper.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record SetForcedChunkPayload(int chunkX, int chunkZ, boolean forced) implements CustomPacketPayload {
   public static final Type<SetForcedChunkPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("chunkkeeper", "set_forced_chunk"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SetForcedChunkPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      SetForcedChunkPayload::chunkX,
      ByteBufCodecs.VAR_INT,
      SetForcedChunkPayload::chunkZ,
      ByteBufCodecs.BOOL,
      SetForcedChunkPayload::forced,
      SetForcedChunkPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
