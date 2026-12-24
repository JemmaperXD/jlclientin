package jldlc.internal;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;

public final class MineGrid {
   public static final byte PASS = 1;
   public static final byte SOLID = 2;
   public static final byte STAND = 4;
   public static final byte BREAK = 8;
   public static final byte DANGER = 16;
   public static final byte LIQUID = 32;
   public static final byte TARGET = 64;
   static final float INF = Float.POSITIVE_INFINITY;
   static final float JUMP = 3.0F;
   static final float FALL = 1.0F;
   static final float DIG_DOWN = 3.0F;
   static final double REACH = 4.2;
   static final double EYE = 1.62;
   static final double LOW = 0.25;
   private static final Set<Block> DANGER_BLOCKS = Set.of(
      Blocks.FIRE,
      Blocks.SOUL_FIRE,
      Blocks.MAGMA_BLOCK,
      Blocks.CACTUS,
      Blocks.SWEET_BERRY_BUSH,
      Blocks.COBWEB,
      Blocks.POWDER_SNOW,
      Blocks.CAMPFIRE,
      Blocks.SOUL_CAMPFIRE,
      Blocks.WITHER_ROSE,
      Blocks.POINTED_DRIPSTONE,
      Blocks.LAVA
   );
   public int x0;
   public int y0;
   public int z0;
   public int sx;
   public int sy;
   public int sz;
   private byte[] flagGrid = new byte[0];
   private short[] breakTicks = new short[0];
   private float[] distances = new float[0];
   private int[] parents = new int[0];
   private int[] targetIndices = new int[0];
   private float[] targetValues = new float[0];
   private int targetTotal;
   private MineBounds bounds;
   private final FloatMinHeap openSet = new FloatMinHeap();
   private List<Vec3> avoidSpots = List.of();
   private float stepCost = 4.6F;
   private float breakOverhead = 4.0F;
   private double angleScale = 22.0;
   private float clusterWeight;
   private static final int[] CARDINAL_DX = new int[]{1, -1, 0, 0};
   private static final int[] CARDINAL_DZ = new int[]{0, 0, 1, -1};
   private static final int[] DIAGONAL_DX = new int[]{1, 1, -1, -1};
   private static final int[] DIAGONAL_DZ = new int[]{1, -1, 1, -1};

   public void tune(float f, float g, double d, float h) {
      this.stepCost = f;
      this.breakOverhead = g;
      this.angleScale = d;
      this.clusterWeight = h;
   }

   public void build(Level arg, LocalPlayer arg2, MineBounds arg3, Predicate<BlockState> predicate, LongSet longSet, List<Vec3> list) {
      this.build(arg, arg2, arg3, predicate, longSet, list, null);
   }

   public void build(Level arg, LocalPlayer arg2, MineBounds arg3, Predicate<BlockState> predicate, LongSet longSet, List<Vec3> list, BlockPos arg4) {
      this.bounds = arg3;
      this.avoidSpots = list;
      BlockPos pos = arg2.blockPosition();
      int i = Math.min(arg3.minX - 4, pos.getX() - 3);
      int i2 = Math.max(arg3.maxX + 4, pos.getX() + 3);
      int i3 = Math.min(arg3.minZ - 4, pos.getZ() - 3);
      int i4 = Math.max(arg3.maxZ + 4, pos.getZ() + 3);
      int i5 = Math.min(arg3.minY - 1, pos.getY() - 4);
      int i6 = Math.max(arg3.maxY + 4, pos.getY() + 3);
      if (arg4 != null) {
         i = Math.min(i, arg4.getX() - 3);
         i2 = Math.max(i2, arg4.getX() + 3);
         i3 = Math.min(i3, arg4.getZ() - 3);
         i4 = Math.max(i4, arg4.getZ() + 3);
         i5 = Math.min(i5, arg4.getY() - 2);
         i6 = Math.max(i6, arg4.getY() + 3);
      }

      this.x0 = i;
      this.y0 = i5;
      this.z0 = i3;
      this.sx = Math.min(128, i2 - i + 1);
      this.sy = Math.min(56, i6 - i5 + 1);
      this.sz = Math.min(128, i4 - i3 + 1);
      int i7 = this.sx * this.sy * this.sz;
      if (this.flagGrid.length < i7) {
         this.flagGrid = new byte[i7];
         this.breakTicks = new short[i7];
         this.distances = new float[i7];
         this.parents = new int[i7];
      }

      Arrays.fill(this.flagGrid, 0, i7, (byte)0);
      this.targetTotal = 0;
      MutableBlockPos obj = new MutableBlockPos();

      for (int i8 = 0; i8 < this.sx; i8++) {
         for (int i9 = 0; i9 < this.sz; i9++) {
            int i10 = this.x0 + i8;
            int i11 = this.z0 + i9;
            boolean flag = arg.hasChunk(i10 >> 4, i11 >> 4);

            for (int i12 = 0; i12 < this.sy; i12++) {
               int i13 = (i12 * this.sz + i9) * this.sx + i8;
               if (!flag) {
                  this.flagGrid[i13] = 2;
               } else {
                  int i14 = this.y0 + i12;
                  obj.set(i10, i14, i11);
                  BlockState state = arg.getBlockState(obj);
                  byte b = 0;
                  boolean flag2 = DANGER_BLOCKS.contains(state.getBlock());
                  if (!state.getFluidState().isEmpty()) {
                     b = (byte)(b | 32);
                  } else {
                     VoxelShape voxelShape = state.getCollisionShape(arg, obj);
                     if (!voxelShape.isEmpty() && !(voxelShape.max(Axis.Y) <= 0.25)) {
                        b = (byte)(b | 2);
                        double d = voxelShape.max(Axis.Y);
                        if (flag2) {
                           b = (byte)(b | 16);
                        } else if (d > 0.49 && d <= 1.01) {
                           b = (byte)(b | 4);
                        }
                     } else {
                        b = (byte)(b | (flag2 ? 16 : 1));
                     }
                  }

                  if (!state.isAir()
                     && (b & 32) == 0
                     && arg3.contains(i10, i14, i11)
                     && !longSet.contains(BlockPos.asLong(i10, i14, i11))) {
                     float f = state.getDestroySpeed(arg, obj);
                     float f2 = f < 0.0F ? 0.0F : state.getDestroyProgress(arg2, arg, obj);
                     if (f2 > 0.0F) {
                        b = (byte)(b | 8);
                        this.breakTicks[i13] = (short)Math.min(600, Math.max(1, (int)Math.ceil(1.0F / f2)));
                        if (predicate.test(state)) {
                           b = (byte)(b | 64);
                           if (this.targetTotal == this.targetIndices.length) {
                              this.targetIndices = Arrays.copyOf(this.targetIndices, Math.max(64, this.targetTotal * 2));
                              this.targetValues = Arrays.copyOf(this.targetValues, this.targetIndices.length);
                           }

                           this.targetValues[this.targetTotal] = value(state);
                           this.targetIndices[this.targetTotal++] = i13;
                        }
                     }
                  }

                  this.flagGrid[i13] = b;
               }
            }
         }
      }
   }

   public int targetCount() {
      return this.targetTotal;
   }

   public boolean inside(int i, int j, int k) {
      return i >= this.x0 && j >= this.y0 && k >= this.z0 && i < this.x0 + this.sx && j < this.y0 + this.sy && k < this.z0 + this.sz;
   }

   public int index(int i, int j, int k) {
      return ((j - this.y0) * this.sz + (k - this.z0)) * this.sx + (i - this.x0);
   }

   public int flags(int i, int j, int k) {
      return this.inside(i, j, k) ? this.flagGrid[this.index(i, j, k)] : 2;
   }

   public int ticks(int i, int j, int k) {
      return this.inside(i, j, k) ? this.breakTicks[this.index(i, j, k)] : 0;
   }

   public int wx(int i) {
      return this.x0 + i % this.sx;
   }

   public int wz(int i) {
      return this.z0 + i / this.sx % this.sz;
   }

   public int wy(int i) {
      return this.y0 + i / (this.sx * this.sz);
   }

   float clear(int i, int j, int k) {
      int i2 = this.flags(i, j, k);
      if ((i2 & 48) != 0) {
         return Float.POSITIVE_INFINITY;
      } else if ((i2 & 1) != 0) {
         return 0.0F;
      } else {
         return (i2 & 8) != 0 ? this.ticks(i, j, k) + this.breakOverhead : Float.POSITIVE_INFINITY;
      }
   }

   boolean pass(int i, int j, int k) {
      int i2 = this.flags(i, j, k);
      return (i2 & 1) != 0 && (i2 & 48) == 0;
   }

   boolean stand(int i, int j, int k) {
      int i2 = this.flags(i, j, k);
      return (i2 & 4) != 0 && (i2 & 16) == 0;
   }

   public void search(BlockPos arg) {
      int i = this.sx * this.sy * this.sz;
      Arrays.fill(this.distances, 0, i, Float.POSITIVE_INFINITY);
      Arrays.fill(this.parents, 0, i, -1);
      this.openSet.clear();
      if (this.inside(arg.getX(), arg.getY(), arg.getZ())) {
         int i2 = this.index(arg.getX(), arg.getY(), arg.getZ());
         this.distances[i2] = 0.0F;
         this.openSet.push(0.0F, i2);

         while (!this.openSet.isEmpty()) {
            float f = this.openSet.topKey();
            int i3 = this.openSet.pop();
            if (!(f > this.distances[i3])) {
               int i4 = this.wx(i3);
               int i5 = this.wy(i3);
               int i6 = this.wz(i3);

               for (int i7 = 0; i7 < 4; i7++) {
                  int i8 = CARDINAL_DX[i7];
                  int i9 = CARDINAL_DZ[i7];
                  int i10 = i4 + i8;
                  int i11 = i6 + i9;
                  float f2 = this.clear(i10, i5, i11) + this.clear(i10, i5 + 1, i11);
                  if (this.stand(i10, i5 - 1, i11)) {
                     this.relax(i3, i10, i5, i11, f + this.stepCost + f2);
                  } else if (this.pass(i10, i5 - 1, i11) && f2 < Float.POSITIVE_INFINITY) {
                     for (int i12 = 1; i12 <= 3 && this.pass(i10, i5 - i12, i11); i12++) {
                        if (this.stand(i10, i5 - i12 - 1, i11)) {
                           this.relax(i3, i10, i5 - i12, i11, f + this.stepCost + i12 * 1.0F + f2);
                           break;
                        }
                     }
                  }

                  if (this.stand(i10, i5, i11)) {
                     float f4 = this.clear(i4, i5 + 2, i6) + this.clear(i10, i5 + 1, i11) + this.clear(i10, i5 + 2, i11);
                     this.relax(i3, i10, i5 + 1, i11, f + this.stepCost + 3.0F + f4);
                  }
               }

               for (int i13 = 0; i13 < 4; i13++) {
                  int i15 = DIAGONAL_DX[i13];
                  int i16 = DIAGONAL_DZ[i13];
                  int i18 = i4 + i15;
                  int i19 = i6 + i16;
                  if (this.pass(i18, i5, i19)
                     && this.pass(i18, i5 + 1, i19)
                     && this.pass(i4 + i15, i5, i6)
                     && this.pass(i4 + i15, i5 + 1, i6)
                     && this.pass(i4, i5, i6 + i16)
                     && this.pass(i4, i5 + 1, i6 + i16)
                     && this.stand(i18, i5 - 1, i19)) {
                     this.relax(i3, i18, i5, i19, f + this.stepCost * 1.414F);
                  }
               }

               int i14 = this.flags(i4, i5 - 1, i6);
               if ((i14 & 8) != 0 && (i14 & 16) == 0) {
                  float f3 = this.ticks(i4, i5 - 1, i6) + this.breakOverhead + 3.0F;
                  if ((this.flags(i4, i5 - 2, i6) & 2) == 0) {
                     for (int i17 = 2; i17 <= 4 && this.pass(i4, i5 - i17, i6); i17++) {
                        if (this.stand(i4, i5 - i17 - 1, i6)) {
                           this.relax(i3, i4, i5 - i17, i6, f + f3 + (i17 - 1) * 1.0F);
                           break;
                        }
                     }
                  } else if (this.stand(i4, i5 - 2, i6) || (this.flags(i4, i5 - 2, i6) & 8) != 0) {
                     this.relax(i3, i4, i5 - 1, i6, f + f3);
                  }
               }
            }
         }
      }
   }

   private void relax(int i, int j, int k, int l, float f) {
      if (f != Float.POSITIVE_INFINITY && this.inside(j, k, l) && this.inside(j, k + 1, l)) {
         for (Vec3 vec : this.avoidSpots) {
            double d = j + 0.5 - vec.x;
            double d2 = l + 0.5 - vec.z;
            double d3 = k - vec.y;
            if (d * d + d2 * d2 < 4.0 && Math.abs(d3) < 2.5) {
               f += 25.0F;
               break;
            }
         }

         int i2 = this.index(j, k, l);
         if (f < this.distances[i2]) {
            this.distances[i2] = f;
            this.parents[i2] = i;
            this.openSet.push(f, i2);
         }
      }
   }

   public long targetKey(int i) {
      int i2 = this.targetIndices[i];
      return BlockPos.asLong(this.wx(i2), this.wy(i2), this.wz(i2));
   }

   public MinePath best(Vec3 arg, Vec3 arg2, LongSet longSet) {
      return this.best(arg, arg2, longSet, null);
   }

   public MinePath best(Vec3 arg, Vec3 arg2, LongSet longSet, LongSet longSet2) {
      double[] ds = new double[this.targetTotal];
      ArrayList list = new ArrayList();

      for (int i = 0; i < this.targetTotal; i++) {
         int i2 = this.targetIndices[i];
         if (longSet2 == null || longSet2.contains(BlockPos.asLong(this.wx(i2), this.wy(i2), this.wz(i2)))) {
            double d = this.wx(i2) + 0.5 - arg.x;
            double d2 = this.wy(i2) + 0.5 - arg.y;
            double d3 = this.wz(i2) + 0.5 - arg.z;
            ds[i] = d * d + d2 * d2 + d3 * d3;
            list.add(i);
         }
      }

      Integer[] nums = (Integer[])list.toArray(new Integer[0]);
      Arrays.sort(nums, (integer, integer2) -> Double.compare(ds[integer], ds[integer2]));
      int i11 = Math.min(nums.length, 160);
      float f8 = Float.POSITIVE_INFINITY;
      int i3 = -1;
      int i12 = -1;
      float f = Float.POSITIVE_INFINITY;

      for (int i13 = 0; i13 < i11; i13++) {
         int i4 = this.targetIndices[nums[i13]];
         float f2 = this.targetValues[nums[i13]];
         int i5 = this.wx(i4);
         int i6 = this.wy(i4);
         int i7 = this.wz(i4);
         if (!longSet.contains(BlockPos.asLong(i5, i6, i7))) {
            double d4 = i5 + 0.5 - arg.x;
            double d5 = i6 + 0.5 - arg.y;
            double d6 = i7 + 0.5 - arg.z;
            double d7 = Math.sqrt(d4 * d4 + d5 * d5 + d6 * d6);
            double d8 = d7 < 0.001 ? 1.0 : (d4 * arg2.x + d5 * arg2.y + d6 * arg2.z) / d7;
            f2 -= (float)(Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, d8)))) / this.angleScale);
            if (this.clusterWeight > 0.0F) {
               f2 += this.clusterWeight * this.neighborTargetCount(i5, i6, i7);
            }

            float f3 = this.breakTicks[i4] + this.breakOverhead;

            for (int i8 = i6 - 5; i8 <= i6 + 3; i8++) {
               for (int i9 = i5 - 4; i9 <= i5 + 4; i9++) {
                  for (int i10 = i7 - 4; i10 <= i7 + 4; i10++) {
                     if (this.inside(i9, i8, i10)) {
                        float f4 = this.distances[this.index(i9, i8, i10)];
                        if (f4 != Float.POSITIVE_INFINITY && !(f4 + f3 - f2 >= f8)) {
                           double d9 = i9 + 0.5;
                           double d10 = i8 + 1.62;
                           double d11 = i10 + 0.5;
                           double d12 = i5 + 0.5 - d9;
                           double d13 = i6 + 0.5 - d10;
                           double d14 = i7 + 0.5 - d11;
                           if (!(d12 * d12 + d13 * d13 + d14 * d14 > 17.64)) {
                              float f5 = this.rayCost(d9, d10, d11, i5, i6, i7);
                              if (f5 != Float.POSITIVE_INFINITY) {
                                 float f6 = f4 + f3 + f5;
                                 float f7 = f6 - f2;
                                 if (f7 < f8) {
                                    f8 = f7;
                                    f = f6;
                                    i3 = i4;
                                    i12 = this.index(i9, i8, i10);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return i3 < 0 ? null : new MinePath(new BlockPos(this.wx(i3), this.wy(i3), this.wz(i3)), this.rebuildPath(i12), f);
   }

   float rayCost(double d, double e, double f, int i, int j, int k) {
      double d2 = i + 0.5;
      double d3 = j + 0.5;
      double d4 = k + 0.5;
      double d5 = d2 - d;
      double d6 = d3 - e;
      double d7 = d4 - f;
      int i2 = (int)Math.floor(d);
      int i3 = (int)Math.floor(e);
      int i4 = (int)Math.floor(f);
      int i5 = d5 > 0.0 ? 1 : -1;
      int i6 = d6 > 0.0 ? 1 : -1;
      int i7 = d7 > 0.0 ? 1 : -1;
      double d8 = d5 != 0.0 ? (d5 > 0.0 ? i2 + 1 - d : d - i2) / Math.abs(d5) : Double.MAX_VALUE;
      double d9 = d6 != 0.0 ? (d6 > 0.0 ? i3 + 1 - e : e - i3) / Math.abs(d6) : Double.MAX_VALUE;
      double d10 = d7 != 0.0 ? (d7 > 0.0 ? i4 + 1 - f : f - i4) / Math.abs(d7) : Double.MAX_VALUE;
      double d11 = d5 != 0.0 ? 1.0 / Math.abs(d5) : Double.MAX_VALUE;
      double d12 = d6 != 0.0 ? 1.0 / Math.abs(d6) : Double.MAX_VALUE;
      double d13 = d7 != 0.0 ? 1.0 / Math.abs(d7) : Double.MAX_VALUE;
      float f2 = 0.0F;

      for (int i8 = 0; i8 < 24; i8++) {
         if (d8 < d9 && d8 < d10) {
            i2 += i5;
            d8 += d11;
         } else if (d9 < d10) {
            i3 += i6;
            d9 += d12;
         } else {
            i4 += i7;
            d10 += d13;
         }

         if (i2 == i && i3 == j && i4 == k) {
            return f2;
         }

         int i9 = this.flags(i2, i3, i4);
         if ((i9 & 1) == 0) {
            if ((i9 & 8) == 0 || (i9 & 48) != 0) {
               return Float.POSITIVE_INFINITY;
            }

            f2 += this.ticks(i2, i3, i4) + this.breakOverhead;
         }
      }

      return Float.POSITIVE_INFINITY;
   }

   private int neighborTargetCount(int i, int j, int k) {
      int i2 = 0;

      for (int i3 = -1; i3 <= 1; i3++) {
         for (int i4 = -1; i4 <= 1; i4++) {
            for (int i5 = -1; i5 <= 1; i5++) {
               if ((i3 != 0 || i4 != 0 || i5 != 0) && (this.flags(i + i3, j + i4, k + i5) & 64) != 0) {
                  i2++;
               }
            }
         }
      }

      return i2;
   }

   public List<BlockPos> targetsNear(Vec3 arg, double d) {
      ArrayList list = new ArrayList();

      for (int i = 0; i < this.targetTotal; i++) {
         int i2 = this.targetIndices[i];
         double d2 = this.wx(i2) + 0.5 - arg.x;
         double d3 = this.wy(i2) + 0.5 - arg.y;
         double d4 = this.wz(i2) + 0.5 - arg.z;
         if (d2 * d2 + d3 * d3 + d4 * d4 <= d * d) {
            list.add(new BlockPos(this.wx(i2), this.wy(i2), this.wz(i2)));
         }
      }

      return list;
   }

   private int[] rebuildPath(int i) {
      ArrayList list = new ArrayList();
      int i2 = i;

      while (i2 >= 0 && list.size() < 4096) {
         list.add(i2);
         i2 = this.parents[i2];
      }

      int[] is = new int[list.size() * 3];

      for (int i3 = 0; i3 < list.size(); i3++) {
         int i4 = (Integer)list.get(list.size() - 1 - i3);
         is[i3 * 3] = this.wx(i4);
         is[i3 * 3 + 1] = this.wy(i4);
         is[i3 * 3 + 2] = this.wz(i4);
      }

      return is;
   }

   public MinePath toward(BlockPos arg, int i) {
      int i2 = -1;
      double d = Double.MAX_VALUE;

      for (int i3 = arg.getY() - i; i3 <= arg.getY() + i; i3++) {
         for (int i4 = arg.getX() - i; i4 <= arg.getX() + i; i4++) {
            for (int i5 = arg.getZ() - i; i5 <= arg.getZ() + i; i5++) {
               if (this.inside(i4, i3, i5)) {
                  int i6 = this.index(i4, i3, i5);
                  if (this.distances[i6] != Float.POSITIVE_INFINITY) {
                     double d2 = i4 - arg.getX();
                     double d3 = i3 - arg.getY();
                     double d4 = i5 - arg.getZ();
                     double d5 = (d2 * d2 + d3 * d3 * 2.0 + d4 * d4) * 40.0 + this.distances[i6];
                     if (d5 < d) {
                        d = d5;
                        i2 = i6;
                     }
                  }
               }
            }
         }
      }

      return i2 < 0 ? null : new MinePath(arg, this.rebuildPath(i2), this.distances[i2]);
   }

   public float distTo(int i, int j, int k) {
      return this.inside(i, j, k) ? this.distances[this.index(i, j, k)] : Float.POSITIVE_INFINITY;
   }

   public static float value(BlockState arg) {
      String text = BuiltInRegistries.BLOCK.getKey(arg.getBlock()).getPath();
      if (text.contains("diamond")
         || text.contains("emerald")
         || text.contains("ancient_debris")) {
         return 30.0F;
      } else if (text.contains("gold")) {
         return 12.0F;
      } else {
         return !text.contains("lapis")
               && !text.contains("redstone")
               && !text.contains("iron")
            ? 0.0F
            : 4.0F;
      }
   }
}
