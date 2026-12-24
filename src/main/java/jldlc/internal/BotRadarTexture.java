package jldlc.internal;

import java.util.Arrays;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor.Brightness;

public final class BotRadarTexture {
   public static final int SIZE = 96;
   private static final int eiq = 12;
   private static final Minecraft mc = Minecraft.getInstance();
   private final BotClient bot;
   private final int[] pixels = new int[9216];
   private final MutableBlockPos mutablePos = new MutableBlockPos();
   private BotRenderTexture radarTexture;
   private boolean dirty;
   private int scanRow;
   private int scanX;
   private int scanZ;
   private int centerX;
   private int centerZ;
   private boolean scanComplete;
   private long refreshDeadline;
   private MapId mapId;
   private long mapTime;
   private BotRenderTexture mapItemTexture;
   private boolean mapDirty;

   BotRadarTexture(BotClient arg) {
      this.bot = arg;
   }

   public void demand() {
      this.refreshDeadline = System.currentTimeMillis() + 1000L;
   }

   void reset() {
      this.scanRow = 0;
      this.scanComplete = false;
      Arrays.fill(this.pixels, 0);
      this.dirty = true;
      this.mapId = null;
   }

   void onChunk(LevelChunk arg) {
   }

   void onMap(MapId arg) {
      this.mapId = arg;
      this.mapTime = System.currentTimeMillis();
      this.mapDirty = true;
   }

   void tick() {
      if (System.currentTimeMillis() <= this.refreshDeadline) {
         LocalPlayer player = mc.player;
         ClientLevel world = mc.level;
         if (player != null && world != null) {
            if (this.scanRow == 0) {
               this.scanX = player.getBlockX();
               this.scanZ = player.getBlockZ();
            }

            int i = player.getBlockY();
            int i2 = world.getMinY();
            int i3 = Math.min(96, this.scanRow + 12);

            for (int i4 = this.scanRow; i4 < i3; i4++) {
               int i5 = this.scanZ + i4 - 48;

               for (int i6 = 0; i6 < 96; i6++) {
                  int i7 = this.scanX + i6 - 48;
                  this.pixels[i4 * 96 + i6] = this.sampleColor(world, i7, i5, i, i2);
               }
            }

            this.scanRow = i3;
            if (this.scanRow >= 96) {
               this.scanRow = 0;
               this.centerX = this.scanX;
               this.centerZ = this.scanZ;
               this.scanComplete = true;
               this.dirty = true;
            }
         }
      }
   }

   private int sampleColor(ClientLevel arg, int i, int j, int k, int l) {
      LevelChunk worldChunk = arg.getChunkSource().getChunk(i >> 4, j >> 4, false);
      if (worldChunk == null) {
         return 0;
      } else {
         int i2 = worldChunk.getHeight(Types.WORLD_SURFACE, i & 15, j & 15);
         int i3 = Math.min(i2, k + 6);
         int i4 = Math.max(l, i3 - 40);

         for (int i5 = i3; i5 >= i4; i5--) {
            this.mutablePos.set(i, i5, j);
            BlockState state = worldChunk.getBlockState(this.mutablePos);
            if (!state.isAir()) {
               MapColor mapColor = state.getMapColor(arg, this.mutablePos);
               if (mapColor != MapColor.NONE) {
                  int i6 = i5 - k;
                  Brightness obj = i6 > 1
                     ? Brightness.HIGH
                     : (i6 >= -2 ? Brightness.NORMAL : (i6 >= -8 ? Brightness.LOW : Brightness.LOWEST));
                  return mapColor.calculateARGBColor(obj);
               }
            }
         }

         return 0;
      }
   }

   public BotRenderTexture texture() {
      if (!this.scanComplete) {
         return null;
      } else {
         if (this.radarTexture == null) {
            this.radarTexture = new BotRenderTexture("radar", 96, 96);
            this.dirty = true;
         }

         if (this.dirty) {
            for (int i = 0; i < 96; i++) {
               for (int i2 = 0; i2 < 96; i2++) {
                  this.radarTexture.set(i2, i, this.pixels[i * 96 + i2]);
               }
            }

            this.radarTexture.upload();
            this.dirty = false;
         }

         return this.radarTexture;
      }
   }

   public int getCenterX() {
      return this.centerX;
   }

   public int getCenterZ() {
      return this.centerZ;
   }

   public BotRenderTexture mapTexture() {
      ClientLevel world = this.bot.getWorld();
      if (this.mapId != null && world != null && System.currentTimeMillis() - this.mapTime <= 120000L) {
         MapItemSavedData mapState = world.getMapData(this.mapId);
         if (mapState == null) {
            return null;
         } else {
            if (this.mapItemTexture == null) {
               this.mapItemTexture = new BotRenderTexture("map", 128, 128);
               this.mapDirty = true;
            }

            if (this.mapDirty) {
               for (int i = 0; i < 16384; i++) {
                  this.mapItemTexture.set(i % 128, i / 128, MapColor.getColorFromPackedId(mapState.colors[i]));
               }

               this.mapItemTexture.upload();
               this.mapDirty = false;
            }

            return this.mapItemTexture;
         }
      } else {
         return null;
      }
   }

   void close() {
      if (this.radarTexture != null) {
         this.radarTexture.close();
         this.radarTexture = null;
      }

      if (this.mapItemTexture != null) {
         this.mapItemTexture.close();
         this.mapItemTexture = null;
      }
   }
}
