package dev.chunkkeeper.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record RequestForcedChunksPayload(int nonce) implements CustomPacketPayload {
   public static final Type<RequestForcedChunksPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("chunkkeeper", "request_forced_chunks"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RequestForcedChunksPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, RequestForcedChunksPayload::nonce, RequestForcedChunksPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
