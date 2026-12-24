package jldlc.internal;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class SceneSnapshot {
   final ClientLevel world;
   final int bottomY;
   final int topY;
   final boolean skyLight;
   final double daylight;
   final int skyTop;
   final int skyHorizon;
   final BlockPos target;
   final int waterTint;
   final Map<Long, Integer> tops = new ConcurrentHashMap<>();

   int top(long l, LevelChunk arg) {
      Integer num = this.tops.get(l);
      if (num != null) {
         return num;
      } else {
         int i = this.bottomY;

         try {
            for (int i2 = 0; i2 < 16; i2++) {
               for (int i3 = 0; i3 < 16; i3++) {
                  i = Math.max(i, arg.getHeight(Types.WORLD_SURFACE, i2, i3) + 1);
               }
            }
         } catch (Throwable throwable) {
            i = this.topY + 1;
         }

         this.tops.put(l, i);
         return i;
      }
   }

   SceneSnapshot(ClientLevel arg, LocalPlayer arg2, HitResult arg3) {
      this.world = arg;
      this.bottomY = arg.getMinY();
      this.topY = arg.getMaxY();
      this.skyLight = arg.dimensionType().hasSkyLight();
      double d = arg.getSkyDarken() / 11.0;
      this.daylight = Math.max(0.25, 1.0 - d);
      String text = arg.dimension().identifier().getPath();
      if (text.contains("nether")) {
         this.skyTop = -12972530;
         this.skyHorizon = -11922416;
      } else if (text.contains("end")) {
         this.skyTop = -15593960;
         this.skyHorizon = -14804952;
      } else {
         this.skyTop = BotCameraRenderer.scale(-8674049, 0.25 + 0.75 * this.daylight);
         this.skyHorizon = BotCameraRenderer.scale(-3942401, 0.25 + 0.75 * this.daylight);
      }

      this.target = arg3 instanceof BlockHitResult hit && hit.getType() == Type.BLOCK ? hit.getBlockPos() : null;

      int i;
      try {
         i = BotCameraRenderer.CLIENT.getBlockColors().getColor(Blocks.WATER.defaultBlockState(), arg, arg2.blockPosition(), 0);
      } catch (Throwable throwable) {
         i = 4159204;
      }

      this.waterTint = 0xFF000000 | (i == -1 ? 4159204 : i);
   }
}
