package dev.chunkkeeper.client;

import dev.chunkkeeper.network.RequestForcedChunksPayload;
import dev.chunkkeeper.network.SetForcedChunkPayload;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class ChunkMapScreen extends Screen {
   private static final int MIN_CELL = 12;
   private static final int MAX_CELL = 44;
   private static final int PANEL = -670099676;
   private static final int PANEL_EDGE = -13418155;
   private static final int GRID_EDGE = 1999847765;
   private static final int TEXT_MAIN = -1710101;
   private static final int TEXT_MUTED = -7035976;
   private static final int FORCED = -869964821;
   private static final int SELECTED = -571105781;
   private static final int PLAYER = -299711138;
   private static final int TILE_SAMPLES = 8;
   private static final int MAX_TILE_CACHE = 4096;
   private final Set<Long> selected = new LinkedHashSet<>();
   private final Map<Long, int[]> terrainCache = new LinkedHashMap<Long, int[]>(256, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<Long, int[]> eldest) {
         return this.size() > 4096;
      }
   };
   private int centerChunkX;
   private int centerChunkZ;
   private int cellSize = 24;
   private boolean panning;
   private double lastMouseX;
   private double lastMouseY;

   public ChunkMapScreen() {
      super(Component.translatable("screen.chunkkeeper.title"));
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         ChunkPos pos = mc.player.chunkPosition();
         this.centerChunkX = pos.x();
         this.centerChunkZ = pos.z();
      }
   }

   protected void init() {
      int y = this.height - 30;
      int gap = 7;
      int bw = Math.max(105, Math.min(160, (this.width - 5 * gap) / 4));
      int total = bw * 4 + gap * 3;
      int x = (this.width - total) / 2;
      this.addRenderableWidget(Button.builder(Component.translatable("screen.chunkkeeper.force"), b -> this.applySelection(true)).bounds(x, y, bw, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("screen.chunkkeeper.unforce"), b -> this.applySelection(false)).bounds(x + bw + gap, y, bw, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("screen.chunkkeeper.clear"), b -> this.selected.clear()).bounds(x + 2 * (bw + gap), y, bw, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("screen.chunkkeeper.center"), b -> this.centerOnPlayer()).bounds(x + 3 * (bw + gap), y, bw, 20).build()
      );
      ClientPlayNetworking.send(new RequestForcedChunksPayload(0));
   }

   private void centerOnPlayer() {
      if (this.minecraft != null && this.minecraft.player != null) {
         ChunkPos pos = this.minecraft.player.chunkPosition();
         this.centerChunkX = pos.x();
         this.centerChunkZ = pos.z();
      }
   }

   private void applySelection(boolean forced) {
      for (long packed : this.selected) {
         ClientPlayNetworking.send(new SetForcedChunkPayload(ChunkPos.getX(packed), ChunkPos.getZ(packed), forced));
      }

      this.selected.clear();
      ClientPlayNetworking.send(new RequestForcedChunksPayload(1));
   }

   public void extractRenderState(GuiGraphicsExtractor graphics) {
      super.extractRenderState(graphics);
      int mouseX = graphics.mouseX();
      int mouseY = graphics.mouseY();
      graphics.fill(0, 0, this.width, this.height, 1979711488);
      int outerLeft = 10;
      int outerTop = 10;
      int outerRight = this.width - 10;
      int outerBottom = this.height - 38;
      this.drawPanel(graphics, outerLeft, outerTop, outerRight, outerBottom);
      graphics.text(this.font, "ChunkKeeper Map", outerLeft + 14, outerTop + 10, -1710101, false);
      graphics.text(this.font, "FTB-style chunk selection", outerLeft + 14, outerTop + 21, -7035976, false);
      int sideW = this.width >= 520 ? 122 : 0;
      int top = outerTop + 38;
      int bottom = outerBottom - 10;
      int left = outerLeft + 12;
      int right = outerRight - 12 - sideW;
      int gridW = Math.max(this.cellSize, right - left);
      int gridH = Math.max(this.cellSize, bottom - top);
      int columns = Math.max(1, gridW / this.cellSize);
      int rows = Math.max(1, gridH / this.cellSize);
      int startX = this.centerChunkX - columns / 2;
      int startZ = this.centerChunkZ - rows / 2;
      int drawW = columns * this.cellSize;
      int drawH = rows * this.cellSize;
      int originX = left + Math.max(0, (gridW - drawW) / 2);
      int originY = top + Math.max(0, (gridH - drawH) / 2);
      ChunkPos playerPos = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.chunkPosition() : null;
      graphics.fill(originX - 2, originY - 2, originX + drawW + 2, originY + drawH + 2, -16644585);

      for (int rz = 0; rz < rows; rz++) {
         for (int cx = 0; cx < columns; cx++) {
            int chunkX = startX + cx;
            int chunkZ = startZ + rz;
            long packed = ChunkPos.pack(chunkX, chunkZ);
            boolean isSelected = this.selected.contains(packed);
            boolean isForced = ChunkMapState.isForced(chunkX, chunkZ);
            boolean isPlayer = playerPos != null && playerPos.x() == chunkX && playerPos.z() == chunkZ;
            int x1 = originX + cx * this.cellSize;
            int y1 = originY + rz * this.cellSize;
            int x2 = x1 + this.cellSize - 1;
            int y2 = y1 + this.cellSize - 1;
            this.drawWorldChunk(graphics, chunkX, chunkZ, x1, y1, x2, y2);
            if (isForced) {
               this.drawInset(graphics, x1, y1, x2, y2, -855703297, 2);
            }

            if (isSelected) {
               this.drawInset(graphics, x1, y1, x2, y2, -571105781, 4);
            }

            if (isPlayer) {
               this.drawPlayerMarker(graphics, x1, y1, x2, y2);
            }

            if (this.cellSize >= 36) {
               String label = chunkX + "," + chunkZ;
               int textWidth = this.font.width(label);
               if (textWidth < this.cellSize - 3) {
                  graphics.text(this.font, label, x1 + (this.cellSize - textWidth) / 2, y1 + (this.cellSize - 8) / 2, -419430401, true);
               }
            }
         }
      }

      for (int i = 1; i <= columns; i++) {
         graphics.fill(originX + i * this.cellSize - 1, originY, originX + i * this.cellSize, originY + drawH, 1999847765);
      }

      for (int i = 1; i <= rows; i++) {
         graphics.fill(originX, originY + i * this.cellSize - 1, originX + drawW, originY + i * this.cellSize, 1999847765);
      }

      int hoverChunkX = startX + (mouseX - originX) / this.cellSize;
      int hoverChunkZ = startZ + (mouseY - originY) / this.cellSize;
      if (mouseX >= originX && mouseX < originX + drawW && mouseY >= originY && mouseY < originY + drawH) {
         String status = "Chunk "
            + hoverChunkX
            + ", "
            + hoverChunkZ
            + "  |  Block X "
            + hoverChunkX * 16
            + ".."
            + (hoverChunkX * 16 + 15)
            + "  Z "
            + hoverChunkZ * 16
            + ".."
            + (hoverChunkZ * 16 + 15);
         graphics.fill(originX, originY + drawH - 15, originX + Math.min(drawW, this.font.width(status) + 10), originY + drawH, -1157495273);
         graphics.text(this.font, status, originX + 5, originY + drawH - 12, -1710101, false);
      }

      if (sideW > 0) {
         this.drawSidebar(graphics, outerRight - sideW, top, outerRight - 12, bottom);
      } else {
         String info = "Selected " + this.selected.size() + " | Forced " + ChunkMapState.snapshot().size() + " | Wheel zoom | Right/Middle drag";
         graphics.text(this.font, info, outerLeft + 14, outerBottom - 18, -7035976, false);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubledClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      if (button == InputConstants.MOUSE_BUTTON_RIGHT || button == InputConstants.MOUSE_BUTTON_MIDDLE) {
         this.panning = true;
         this.lastMouseX = mouseX;
         this.lastMouseY = mouseY;
         return true;
      } else {
         return button == InputConstants.MOUSE_BUTTON_LEFT && this.toggleChunkAt(mouseX, mouseY) ? true : super.mouseClicked(event, doubledClick);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      int button = event.button();
      if (button != InputConstants.MOUSE_BUTTON_RIGHT && button != InputConstants.MOUSE_BUTTON_MIDDLE) {
         return super.mouseReleased(event);
      } else {
         this.panning = false;
         return true;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      if (this.panning && (button == InputConstants.MOUSE_BUTTON_RIGHT || button == InputConstants.MOUSE_BUTTON_MIDDLE)) {
         double dx = mouseX - this.lastMouseX;
         double dy = mouseY - this.lastMouseY;
         if (Math.abs(dx) >= this.cellSize) {
            int chunks = (int)(dx / this.cellSize);
            this.centerChunkX -= chunks;
            this.lastMouseX = this.lastMouseX + (double)chunks * this.cellSize;
         }

         if (Math.abs(dy) >= this.cellSize) {
            int chunks = (int)(dy / this.cellSize);
            this.centerChunkZ -= chunks;
            this.lastMouseY = this.lastMouseY + (double)chunks * this.cellSize;
         }

         return true;
      } else {
         return super.mouseDragged(event, dragX, dragY);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (verticalAmount > 0.0) {
         this.cellSize = Math.min(44, this.cellSize + 2);
      }

      if (verticalAmount < 0.0) {
         this.cellSize = Math.max(12, this.cellSize - 2);
      }

      return true;
   }

   private boolean toggleChunkAt(double mouseX, double mouseY) {
      int outerLeft = 10;
      int outerTop = 10;
      int outerRight = this.width - 10;
      int outerBottom = this.height - 38;
      int sideW = this.width >= 520 ? 122 : 0;
      int top = outerTop + 38;
      int bottom = outerBottom - 10;
      int left = outerLeft + 12;
      int right = outerRight - 12 - sideW;
      int gridW = Math.max(this.cellSize, right - left);
      int gridH = Math.max(this.cellSize, bottom - top);
      int columns = Math.max(1, gridW / this.cellSize);
      int rows = Math.max(1, gridH / this.cellSize);
      int startX = this.centerChunkX - columns / 2;
      int startZ = this.centerChunkZ - rows / 2;
      int drawW = columns * this.cellSize;
      int drawH = rows * this.cellSize;
      int originX = left + Math.max(0, (gridW - drawW) / 2);
      int originY = top + Math.max(0, (gridH - drawH) / 2);
      if (!(mouseX < originX) && !(mouseY < originY) && !(mouseX >= originX + drawW) && !(mouseY >= originY + drawH)) {
         int cx = (int)((mouseX - originX) / this.cellSize);
         int rz = (int)((mouseY - originY) / this.cellSize);
         int chunkX = startX + cx;
         int chunkZ = startZ + rz;
         long packed = ChunkPos.pack(chunkX, chunkZ);
         if (!this.selected.add(packed)) {
            this.selected.remove(packed);
         }

         return true;
      } else {
         return false;
      }
   }

   private void drawPanel(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
      graphics.fill(left + 2, top + 2, right + 3, bottom + 3, -1442840576);
      graphics.fill(left, top, right, bottom, -670099676);
      graphics.fill(left, top, right, top + 2, -10193781);
      graphics.fill(left, bottom - 2, right, bottom, -16644585);
      graphics.fill(left, top, left + 2, bottom, -13418155);
      graphics.fill(right - 2, top, right, bottom, -16644585);
   }

   private void drawSidebar(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
      graphics.fill(left, top, right, bottom, -1726932953);
      graphics.fill(left, top, left + 1, bottom, -13418155);
      graphics.text(this.font, "Status", left + 10, top + 10, -1710101, false);
      this.legend(graphics, left + 10, top + 28, -299711138, "Player");
      this.legend(graphics, left + 10, top + 43, -855703297, "Loaded");
      this.legend(graphics, left + 10, top + 58, -571105781, "Selected");
      this.legend(graphics, left + 10, top + 73, -868719039, "Terrain");
      int y = top + 98;
      graphics.text(this.font, "Selected", left + 10, y, -7035976, false);
      graphics.text(this.font, Integer.toString(this.selected.size()), right - 20, y, -1710101, false);
      y += 14;
      graphics.text(this.font, "Loaded", left + 10, y, -7035976, false);
      graphics.text(this.font, Integer.toString(ChunkMapState.snapshot().size()), right - 20, y, -1710101, false);
      y += 14;
      graphics.text(this.font, "Zoom", left + 10, y, -7035976, false);
      graphics.text(this.font, this.cellSize + "px", right - 34, y, -1710101, false);
      int hintY = bottom - 48;
      graphics.text(this.font, "Left: select", left + 10, hintY, -7035976, false);
      graphics.text(this.font, "Drag: move", left + 10, hintY + 12, -7035976, false);
      graphics.text(this.font, "Wheel: zoom", left + 10, hintY + 24, -7035976, false);
   }

   private void legend(GuiGraphicsExtractor graphics, int x, int y, int color, String label) {
      graphics.fill(x, y, x + 9, y + 9, color);
      graphics.fill(x, y, x + 9, y + 1, 1728053247);
      graphics.text(this.font, label, x + 14, y + 1, -7035976, false);
   }

   private void drawInset(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color, int inset) {
      int ix1 = x1 + Math.min(inset, Math.max(1, this.cellSize / 5));
      int iy1 = y1 + Math.min(inset, Math.max(1, this.cellSize / 5));
      int ix2 = x2 - Math.min(inset, Math.max(1, this.cellSize / 5));
      int iy2 = y2 - Math.min(inset, Math.max(1, this.cellSize / 5));
      graphics.fill(ix1, iy1, ix2, iy2, color);
      graphics.fill(ix1, iy1, ix2, iy1 + 1, -1426063361);
      graphics.fill(ix1, iy2, ix2, iy2 + 1, -1728053248);
   }

   private void drawPlayerMarker(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2) {
      int cx = (x1 + x2) / 2;
      int cy = (y1 + y2) / 2;
      int r = Math.max(3, this.cellSize / 5);
      graphics.fill(cx - r, cy - r, cx + r, cy + r, -299711138);
      graphics.fill(cx - 1, y1 + 3, cx + 2, y2 - 3, -1);
      graphics.fill(x1 + 3, cy - 1, x2 - 3, cy + 2, -1);
   }

   private void drawWorldChunk(GuiGraphicsExtractor graphics, int chunkX, int chunkZ, int x1, int y1, int x2, int y2) {
      int[] colors = this.terrainTile(chunkX, chunkZ);
      int w = x2 - x1 + 1;
      int h = y2 - y1 + 1;
      boolean uniform = true;

      for (int color : colors) {
         if (color != colors[0]) {
            uniform = false;
            break;
         }
      }

      if (uniform) {
         graphics.fill(x1, y1, x2 + 1, y2 + 1, colors[0]);
         return;
      }

      // 4x4 preview taken from the 8x8 tile, merging equal neighbours into one fill
      for (int row = 0; row < 4; row++) {
         int start = 0;

         for (int col = 1; col <= 4; col++) {
            if (col == 4 || colors[row * 16 + col * 2] != colors[row * 16 + start * 2]) {
               graphics.fill(x1 + start * w / 4, y1 + row * h / 4, x1 + col * w / 4, y1 + (row + 1) * h / 4, colors[row * 16 + start * 2]);
               start = col;
            }
         }
      }
   }

   private int[] terrainTile(int chunkX, int chunkZ) {
      long packed = ChunkPos.pack(chunkX, chunkZ);
      int[] cached = this.terrainCache.get(packed);
      if (cached != null) {
         return cached;
      } else {
         int[] colors = new int[64];
         ClientLevel level = this.minecraft != null ? this.minecraft.level : null;
         if (level != null && level.hasChunk(chunkX, chunkZ)) {
            MutableBlockPos pos = new MutableBlockPos();

            for (int sz = 0; sz < 8; sz++) {
               for (int sx = 0; sx < 8; sx++) {
                  int blockX = chunkX * 16 + sx * 2 + 1;
                  int blockZ = chunkZ * 16 + sz * 2 + 1;
                  int y = level.getHeight(Types.WORLD_SURFACE, blockX, blockZ);
                  pos.set(blockX, Math.max(level.getMinY(), y - 1), blockZ);
                  BlockState state = level.getBlockState(pos);
                  colors[sz * 8 + sx] = this.shadeForHeight(this.blockColor(state), y);
               }
            }

            this.terrainCache.put(packed, colors);
            return colors;
         } else {
            for (int i = 0; i < colors.length; i++) {
               colors[i] = -871294937;
            }

            this.terrainCache.put(packed, colors);
            return colors;
         }
      }
   }

   private int blockColor(BlockState state) {
      Block block = state.getBlock();
      if (!state.getFluidState().isEmpty() || block == Blocks.WATER) {
         return -869964821;
      } else if (block == Blocks.GRASS_BLOCK || block == Blocks.SHORT_GRASS || block == Blocks.TALL_GRASS) {
         return -868249798;
      } else if (block == Blocks.DIRT || block == Blocks.COARSE_DIRT || block == Blocks.ROOTED_DIRT || block == Blocks.DIRT_PATH) {
         return -864398800;
      } else if (block == Blocks.SAND || block == Blocks.SANDSTONE || block == Blocks.SMOOTH_SANDSTONE || block == Blocks.CUT_SANDSTONE) {
         return -858274451;
      } else if (block == Blocks.RED_SAND || block == Blocks.RED_SANDSTONE || block == Blocks.SMOOTH_RED_SANDSTONE) {
         return -860396235;
      } else if (block == Blocks.SNOW || block == Blocks.SNOW_BLOCK || block == Blocks.POWDER_SNOW) {
         return -857346315;
      } else if (block == Blocks.STONE || block == Blocks.COBBLESTONE || block == Blocks.STONE_BRICKS || block == Blocks.SMOOTH_STONE) {
         return -864781437;
      } else if (block == Blocks.DEEPSLATE || block == Blocks.BLACKSTONE || block == Blocks.POLISHED_BLACKSTONE) {
         return -869125062;
      } else if (block == Blocks.OAK_LEAVES
         || block == Blocks.SPRUCE_LEAVES
         || block == Blocks.BIRCH_LEAVES
         || block == Blocks.JUNGLE_LEAVES
         || block == Blocks.ACACIA_LEAVES
         || block == Blocks.DARK_OAK_LEAVES
         || block == Blocks.MANGROVE_LEAVES
         || block == Blocks.AZALEA_LEAVES
         || block == Blocks.FLOWERING_AZALEA_LEAVES) {
         return -870352331;
      } else if (block == Blocks.CHERRY_LEAVES) {
         return -858160472;
      } else if (block == Blocks.NETHERRACK) {
         return -864080595;
      } else if (block == Blocks.END_STONE) {
         return -859257733;
      } else {
         return state.isAir() ? -871294937 : -866292907;
      }
   }

   private int shadeForHeight(int argb, int y) {
      double shade = 0.82 + Math.max(-0.18, Math.min(0.22, (y - 64) / 320.0));
      int a = argb >>> 24 & 0xFF;
      int r = (int)Math.max(0.0, Math.min(255.0, (argb >>> 16 & 0xFF) * shade));
      int g = (int)Math.max(0.0, Math.min(255.0, (argb >>> 8 & 0xFF) * shade));
      int b = (int)Math.max(0.0, Math.min(255.0, (argb & 0xFF) * shade));
      return a << 24 | r << 16 | g << 8 | b;
   }

   public boolean isPauseScreen() {
      return false;
   }
}
