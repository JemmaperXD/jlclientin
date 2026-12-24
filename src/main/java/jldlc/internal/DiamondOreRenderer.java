package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.BlockPos.MutableBlockPos;

public final class DiamondOreRenderer {
   private static final int qwp = -11541505;
   private static final int qwq = -1;
   private static final int qwr = 600;
   private static final int[][] FACE_CORNERS = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};
   private static final int[][] NEIGHBOR_OFFSETS = new int[][]{{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
   private static final int[][] EDGES = new int[][]{
      {0, 1, 0, 2},
      {2, 3, 1, 2},
      {4, 5, 0, 3},
      {6, 7, 1, 3},
      {0, 2, 2, 4},
      {1, 3, 2, 5},
      {4, 6, 3, 4},
      {5, 7, 3, 5},
      {0, 4, 0, 4},
      {1, 5, 0, 5},
      {2, 6, 1, 4},
      {3, 7, 1, 5}
   };
   private static volatile long[] positions = new long[0];
   private static volatile LongOpenHashSet positionSet = new LongOpenHashSet();
   private static volatile long focusedPos = Long.MIN_VALUE;
   private static long lastFrame = -1L;
   private static final double[][] corners = new double[8][3];
   private static final float[][] cornerXY = new float[8][2];
   private static final boolean[] cornerVisible = new boolean[8];
   private static final boolean[] faceVisible = new boolean[6];
   private static final float[] lineXY = new float[4];
   private static final float[] scratch = new float[2];

   private DiamondOreRenderer() {
   }

   public static boolean isDiamond(BlockState arg) {
      return arg.is(Blocks.DIAMOND_ORE) || arg.is(Blocks.DEEPSLATE_DIAMOND_ORE);
   }

   public static void scan(Level arg, MineBounds arg2, Vec3 arg3) {
      if (arg != null && arg2 != null && arg2.maxX >= arg2.minX) {
         LongArrayList longArrayList = new LongArrayList();
         MutableBlockPos obj = new MutableBlockPos();

         for (int i = arg2.minY; i <= arg2.maxY; i++) {
            for (int i2 = arg2.minX; i2 <= arg2.maxX; i2++) {
               for (int i3 = arg2.minZ; i3 <= arg2.maxZ; i3++) {
                  if (isDiamond(arg.getBlockState(obj.set(i2, i, i3)))) {
                     longArrayList.add(obj.asLong());
                  }
               }
            }
         }

         if (longArrayList.size() > 600) {
            longArrayList.sort((l, m) -> Double.compare(distSqTo(l, arg3), distSqTo(m, arg3)));
            longArrayList.size(600);
         }

         positions = longArrayList.toLongArray();
         positionSet = new LongOpenHashSet(longArrayList);
      } else {
         clear();
      }
   }

   private static double distSqTo(long l, Vec3 arg) {
      double d = BlockPos.getX(l) + 0.5 - arg.x;
      double d2 = BlockPos.getY(l) + 0.5 - arg.y;
      double d3 = BlockPos.getZ(l) + 0.5 - arg.z;
      return d * d + d2 * d2 + d3 * d3;
   }

   public static void focus(BlockPos arg) {
      focusedPos = arg == null ? Long.MIN_VALUE : arg.asLong();
   }

   public static void clear() {
      if (positions.length > 0) {
         positions = new long[0];
         positionSet = new LongOpenHashSet();
      }

      focusedPos = Long.MIN_VALUE;
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      long[] ls = positions;
      Minecraft client = Minecraft.getInstance();
      if (ls.length != 0 && client.level != null && client.player != null && !client.options.hideGui && !(client.screen instanceof ClickGuiScreen)
         )
       {
         FrameClock.observe(arg);
         if (FrameClock.frame() != lastFrame) {
            lastFrame = FrameClock.frame();

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            LongOpenHashSet longOpenHashSet = positionSet;
            long l = focusedPos;
            Vec3 vec = usn2.camera();
            float f = usn2.width();
            float f2 = usn2.height();
            Draw2D.beginBatch();

            try {
               for (long l2 : ls) {
                  double d = BlockPos.getX(l2);
                  double d2 = BlockPos.getY(l2);
                  double d3 = BlockPos.getZ(l2);
                  if (!(usn2.depth(d + 0.5, d2 + 0.5, d3 + 0.5) < -1.0F)) {
                     if (usn2.depth(d + 0.5, d2 + 0.5, d3 + 0.5) > 2.0F && usn2.project(d + 0.5, d2 + 0.5, d3 + 0.5, scratch)) {
                        float f3 = usn2.unitsPerBlock(d + 0.5, d2 + 0.5, d3 + 0.5) * 0.9F;
                        if (scratch[0] < -f3 || scratch[1] < -f3 || scratch[0] > f + f3 || scratch[1] > f2 + f3) {
                           continue;
                        }
                     }

                     boolean flag = l2 == l;
                     int i = 0;
                     if (!flag) {
                        for (int i2 = 0; i2 < 6; i2++) {
                           long l3 = BlockPos.offset(l2, NEIGHBOR_OFFSETS[i2][0], NEIGHBOR_OFFSETS[i2][1], NEIGHBOR_OFFSETS[i2][2]);
                           if (l3 != l && longOpenHashSet.contains(l3)) {
                              i |= 1 << i2;
                           }
                        }
                     }

                     cube(arg, usn2, vec, d, d2, d3, flag ? -1 : -11541505, i, flag ? 1.6F : 1.0F, flag ? 0.28F : 0.16F);
                  }
               }
            } finally {
               Draw2D.endBatch();
            }
         }
      }
   }

   public static void cube(GuiGraphics arg, CameraProjection arg2, Vec3 arg3, double d, double e, double f, int i, int j, float g, float h) {
      double d2 = 0.004;
      double d3 = d - d2;
      double d4 = e - d2;
      double d5 = f - d2;
      double d6 = d + 1.0 + d2;
      double d7 = e + 1.0 + d2;
      double d8 = f + 1.0 + d2;

      for (int i2 = 0; i2 < 8; i2++) {
         corners[i2][0] = (i2 & 1) == 0 ? d3 : d6;
         corners[i2][1] = (i2 & 2) == 0 ? d4 : d7;
         corners[i2][2] = (i2 & 4) == 0 ? d5 : d8;
         cornerVisible[i2] = arg2.depth(corners[i2][0], corners[i2][1], corners[i2][2]) > 0.05F && arg2.project(corners[i2][0], corners[i2][1], corners[i2][2], cornerXY[i2]);
      }

      faceVisible[0] = arg3.y < d4;
      faceVisible[1] = arg3.y > d7;
      faceVisible[2] = arg3.z < d5;
      faceVisible[3] = arg3.z > d8;
      faceVisible[4] = arg3.x < d3;
      faceVisible[5] = arg3.x > d6;
      int i4 = Colors.withAlpha(i, Math.round(255.0F * h));

      for (int i3 = 0; i3 < 6; i3++) {
         int[] is = FACE_CORNERS[i3];
         if (faceVisible[i3] && (j & 1 << i3) == 0 && cornerVisible[is[0]] && cornerVisible[is[1]] && cornerVisible[is[2]] && cornerVisible[is[3]]) {
            Draw2D.quad(
               arg,
               cornerXY[is[0]][0],
               cornerXY[is[0]][1],
               i4,
               cornerXY[is[1]][0],
               cornerXY[is[1]][1],
               i4,
               cornerXY[is[2]][0],
               cornerXY[is[2]][1],
               i4,
               cornerXY[is[3]][0],
               cornerXY[is[3]][1],
               i4
            );
         }
      }

      int i5 = Colors.withAlpha(i, 235);

      for (int[] is2 : EDGES) {
         if ((j & (1 << is2[2] | 1 << is2[3])) == 0 && (faceVisible[is2[2]] || faceVisible[is2[3]])) {
            double[] ds = corners[is2[0]];
            double[] ds2 = corners[is2[1]];
            if (arg2.projectSegment(ds[0], ds[1], ds[2], ds2[0], ds2[1], ds2[2], 0.05F, lineXY, scratch)) {
               Draw2D.line(arg, lineXY[0], lineXY[1], lineXY[2], lineXY[3], g, i5);
            }
         }
      }
   }
}
