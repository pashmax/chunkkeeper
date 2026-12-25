package dev.chunkkeeper.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.chunkkeeper.network.ForcedChunksSnapshotPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.resources.Identifier;

public final class ChunkKeeperClient implements ClientModInitializer {
   private static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath("chunkkeeper", "controls"));
   private static KeyMapping openMapKey;

   public void onInitializeClient() {
      openMapKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.chunkkeeper.open_map", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, CATEGORY));
      ClientPlayNetworking.registerGlobalReceiver(
         ForcedChunksSnapshotPayload.TYPE, (payload, context) -> context.client().execute(() -> ChunkMapState.applySnapshot(payload.encoded()))
      );
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (openMapKey.consumeClick()) {
            if (client.player != null) {
               client.gui.setScreen(new ChunkMapScreen());
            }
         }
      });
   }
}
