package jldlc.internal;

import java.util.Arrays;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class VoxelRaytracer {
   SceneSnapshot scene;
   ClientLevel world;
   final MutableBlockPos pos = new MutableBlockPos();
   final MutableBlockPos light = new MutableBlockPos();
   long chunkKey = Long.MIN_VALUE;
   LevelChunk chunk;
   int chunkTop;
   LevelChunkSection[] sections;
   int sectionBase;
   double hitDistance;
   final long[] lightKeys = new long[2048];
   final int[] lightValues = new int[2048];
   final long[] tintKeys = new long[1024];
   final int[] tintValues = new int[1024];
   final Object[] tintStates = new Object[1024];
   BlockState lastState;
   BlockVisualInfo lastLook;

   public VoxelRaytracer() {
   }

   void begin(SceneSnapshot arg, boolean bl) {
      if (this.world != arg.world || bl) {
         Arrays.fill(this.lightKeys, 0L);
         Arrays.fill(this.tintKeys, 0L);
         Arrays.fill(this.tintStates, null);
      }

      this.scene = arg;
      this.world = arg.world;
      this.chunkKey = Long.MIN_VALUE;
      this.chunk = null;
      this.sections = null;
      this.lastState = null;
      this.lastLook = null;
   }

   LevelChunkSection section(int i, int j, int k) {
      if (j >= this.scene.bottomY && j <= this.scene.topY) {
         int i2 = i >> 4;
         int i3 = k >> 4;
         long l = (long)i2 << 32 ^ i3 & 4294967295L;
         if (l != this.chunkKey) {
            this.chunkKey = l;
            this.chunk = this.world.getChunkSource().getChunk(i2, i3, false);
            this.sections = this.chunk == null ? null : this.chunk.getSections();
            this.chunkTop = this.chunk == null ? this.scene.topY + 1 : this.scene.top(l, this.chunk);
            this.sectionBase = this.world.getMinSectionY();
         }

         if (this.sections == null) {
            return null;
         } else {
            int i4 = (j >> 4) - this.sectionBase;
            return i4 >= 0 && i4 < this.sections.length ? this.sections[i4] : null;
         }
      } else {
         return null;
      }
   }

   int sky(double d) {
      double d2 = Mth.clamp(d * 1.6 + 0.15, 0.0, 1.0);
      return BotCameraRenderer.mix(this.scene.skyHorizon, this.scene.skyTop, d2);
   }

   int trace(double d, double e, double f, double g, double h, double i) {
      double d2 = 0.0;
      double d3 = 0.0;
      double d4 = 0.0;
      double d5 = 1.0;
      boolean flag = false;
      double d6 = 0.0;
      int i2 = Mth.floor(d);
      int i3 = Mth.floor(e);
      int i4 = Mth.floor(f);
      int i5 = g > 0.0 ? 1 : -1;
      int i6 = h > 0.0 ? 1 : -1;
      int i7 = i > 0.0 ? 1 : -1;
      double d7 = Math.abs(1.0 / g);
      double d8 = Math.abs(1.0 / h);
      double d9 = Math.abs(1.0 / i);
      double d10 = (g > 0.0 ? i2 + 1 - d : d - i2) * d7;
      double d11 = (h > 0.0 ? i3 + 1 - e : e - i3) * d8;
      double d12 = (i > 0.0 ? i4 + 1 - f : f - i4) * d9;
      int i8 = -1;
      this.hitDistance = 56.0;

      while (d6 < 56.0 && (i3 >= this.scene.bottomY || !(h <= 0.0)) && (i3 <= this.scene.topY || !(h >= 0.0))) {
         LevelChunkSection chunkSection = this.section(i2, i3, i4);
         double d13 = -1.0;
         if (chunkSection != null && !chunkSection.hasOnlyAir()) {
            if (i3 >= this.chunkTop) {
               double d14 = this.columnExit(i2, i4, d, f, g, i);
               if (h < 0.0) {
                  d14 = Math.min(d14, (this.chunkTop - e) / h);
               }

               if (d14 > d6 + 0.001) {
                  d13 = d14;
               }
            }
         } else {
            if (chunkSection == null && this.sections == null && i3 >= this.scene.bottomY && i3 <= this.scene.topY) {
               break;
            }

            d13 = this.sectionExit(i2, i3, i4, d, e, f, g, h, i);
         }

         if (d13 >= 0.0) {
            if (flag) {
               flag = false;
            }

            if (d13 >= 56.0) {
               break;
            }

            d6 = d13 + 1.0E-4;
            double d18 = d + g * d6;
            double d19 = e + h * d6;
            double d21 = f + i * d6;
            int i16 = Mth.floor(d18);
            int i17 = Mth.floor(d19);
            int i18 = Mth.floor(d21);
            i8 = i16 != i2 ? 0 : (i17 != i3 ? 1 : 2);
            i2 = i16;
            i3 = i17;
            i4 = i18;
            d10 = d6 + (g > 0.0 ? i16 + 1 - d18 : d18 - i16) * d7;
            d11 = d6 + (h > 0.0 ? i17 + 1 - d19 : d19 - i17) * d8;
            d12 = d6 + (i > 0.0 ? i18 + 1 - d21 : d21 - i18) * d9;
         } else {
            BlockState state = chunkSection.getBlockState(i2 & 15, i3 & 15, i4 & 15);
            BlockVisualInfo dxq2;
            if (state.isAir()) {
               dxq2 = null;
            } else if (state == this.lastState) {
               dxq2 = this.lastLook;
            } else {
               dxq2 = BotCameraRenderer.BLOCK_RENDER_CACHE.computeIfAbsent(state, BlockVisualInfo::new);
               this.lastState = state;
               this.lastLook = dxq2;
            }

            double d15 = Math.min(d10, Math.min(d11, d12));
            if (dxq2 != null && !dxq2.air) {
               if (dxq2.water && dxq2.fluidOnly) {
                  if (!flag) {
                     int i15 = this.surface(dxq2, state, i2, i3, i4, i8, d, e, f, g, h, i, d6);
                     double d22 = 0.45;
                     d2 += (i15 >> 16 & 0xFF) * d22 * d5;
                     d3 += (i15 >> 8 & 0xFF) * d22 * d5;
                     d4 += (i15 & 0xFF) * d22 * d5;
                     d5 *= 1.0 - d22;
                     flag = true;
                  }

                  double d20 = Math.max(0.0, d15 - d6);
                  double d17 = Math.exp(-0.12 * d20);
                  double d24 = 1.0 - d17;
                  int i19 = BotCameraRenderer.scale(this.scene.waterTint, 0.55);
                  d2 += (i19 >> 16 & 0xFF) * d24 * d5;
                  d3 += (i19 >> 8 & 0xFF) * d24 * d5;
                  d4 += (i19 & 0xFF) * d24 * d5;
                  d5 *= d17;
               } else {
                  flag = false;
                  double d16 = d6;
                  int i10;
                  if (!dxq2.fullCube && !dxq2.fluidOnly) {
                     this.pos.set(i2, i3, i4);

                     VoxelShape voxelShape;
                     try {
                        voxelShape = state.getShape(this.world, this.pos);
                     } catch (Throwable throwable) {
                        voxelShape = null;
                     }

                     i10 = -1;
                     if (voxelShape != null && !voxelShape.isEmpty()) {
                        Vec3 vec = new Vec3(d + g * (d6 - 0.001), e + h * (d6 - 0.001), f + i * (d6 - 0.001));
                        Vec3 vec2 = new Vec3(d + g * (d15 + 0.001), e + h * (d15 + 0.001), f + i * (d15 + 0.001));
                        BlockHitResult hit = voxelShape.clip(vec, vec2, this.pos);
                        if (hit != null) {
                           Vec3 vec3 = hit.getLocation();
                           d16 = Math.sqrt(
                              (vec3.x - d) * (vec3.x - d)
                                 + (vec3.y - e) * (vec3.y - e)
                                 + (vec3.z - f) * (vec3.z - f)
                           );
                           i10 = this.shade(dxq2, state, i2, i3, i4, hit.getDirection(), vec3.x, vec3.y, vec3.z);
                        }
                     }
                  } else {
                     i10 = this.surface(dxq2, state, i2, i3, i4, i8, d, e, f, g, h, i, d6);
                  }

                  if (i10 != -1 && i10 >>> 24 != 0) {
                     double d23 = (i10 >>> 24) / 255.0;
                     if (dxq2.lava) {
                        d23 = 1.0;
                     }

                     double d25 = Math.min(1.0, d16 / 56.0);
                     d25 *= d25;
                     int i20 = this.sky(h);
                     int i11 = BotCameraRenderer.mix(i10, i20, d25);
                     d2 += (i11 >> 16 & 0xFF) * d23 * d5;
                     d3 += (i11 >> 8 & 0xFF) * d23 * d5;
                     d4 += (i11 & 0xFF) * d23 * d5;
                     d5 *= 1.0 - d23;
                     if (d5 < 0.04) {
                        this.hitDistance = d16;
                        break;
                     }

                     if (this.hitDistance >= 56.0 && d23 > 0.5) {
                        this.hitDistance = d16;
                     }
                  }
               }
            } else if (flag) {
               flag = false;
            }

            if (d10 < d11 && d10 < d12) {
               i2 += i5;
               d6 = d10;
               d10 += d7;
               i8 = 0;
            } else if (d11 < d12) {
               i3 += i6;
               d6 = d11;
               d11 += d8;
               i8 = 1;
            } else {
               i4 += i7;
               d6 = d12;
               d12 += d9;
               i8 = 2;
            }
         }
      }

      if (d5 > 0.0) {
         int i12 = this.sky(h);
         d2 += (i12 >> 16 & 0xFF) * d5;
         d3 += (i12 >> 8 & 0xFF) * d5;
         d4 += (i12 & 0xFF) * d5;
      }

      int i13 = (int)Math.min(255.0, d2);
      int i14 = (int)Math.min(255.0, d3);
      int i9 = (int)Math.min(255.0, d4);
      return 0xFF000000 | i13 << 16 | i14 << 8 | i9;
   }

   double columnExit(int i, int j, double d, double e, double f, double g) {
      int i2 = i & -16;
      int i3 = j & -16;
      double d2 = f > 0.0 ? (i2 + 16 - d) / f : (f < 0.0 ? (i2 - d) / f : Double.MAX_VALUE);
      double d3 = g > 0.0 ? (i3 + 16 - e) / g : (g < 0.0 ? (i3 - e) / g : Double.MAX_VALUE);
      return Math.min(d2, d3);
   }

   double sectionExit(int i, int j, int k, double d, double e, double f, double g, double h, double l) {
      int i2 = i & -16;
      int i3 = j & -16;
      int i4 = k & -16;
      double d2 = g > 0.0 ? (i2 + 16 - d) / g : (g < 0.0 ? (i2 - d) / g : Double.MAX_VALUE);
      double d3 = h > 0.0 ? (i3 + 16 - e) / h : (h < 0.0 ? (i3 - e) / h : Double.MAX_VALUE);
      double d4 = l > 0.0 ? (i4 + 16 - f) / l : (l < 0.0 ? (i4 - f) / l : Double.MAX_VALUE);
      return Math.min(d2, Math.min(d3, d4));
   }

   int surface(BlockVisualInfo arg, BlockState arg2, int i, int j, int k, int l, double d, double e, double f, double g, double h, double m, double n) {
      double d2 = d + g * n;
      double d3 = e + h * n;
      double d4 = f + m * n;
      Direction direction;
      if (l == 0) {
         direction = g > 0.0 ? Direction.WEST : Direction.EAST;
      } else if (l == 1) {
         direction = h > 0.0 ? Direction.DOWN : Direction.UP;
      } else if (l == 2) {
         direction = m > 0.0 ? Direction.NORTH : Direction.SOUTH;
      } else {
         direction = Direction.UP;
      }

      return this.shade(arg, arg2, i, j, k, direction, d2, d3, d4);
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   int shade(BlockVisualInfo arg, BlockState arg2, int i, int j, int k, Direction arg3, double d, double e, double f) {
      double d2 = d - Math.floor(d);
      double d3 = e - Math.floor(e);
      double d4 = f - Math.floor(f);
      double d5;
      double d6;
      switch (arg3) {
         case UP:
            d5 = d2;
            d6 = d4;
            break;
         case DOWN:
            d5 = d2;
            d6 = 1.0 - d4;
            break;
         case NORTH:
            d5 = 1.0 - d2;
            d6 = 1.0 - d3;
            break;
         case SOUTH:
            d5 = d2;
            d6 = 1.0 - d3;
            break;
         case WEST:
            d5 = d4;
            d6 = 1.0 - d3;
            break;
         default:
            d5 = 1.0 - d4;
            d6 = 1.0 - d3;
      }

      int i2 = 0;
      boolean flag = false;
      QuadTexture[] dxls = arg.faces[arg3.ordinal()];
      if (dxls != null) {
         for (QuadTexture dxl2 : dxls) {
            int i3 = dxl2.dxm.sample(d5, d6);
            int i4 = i3 >>> 24;
            if (i4 != 0) {
               if (dxl2.dxn >= 0) {
                  i3 = BotCameraRenderer.mul(i3, this.tint(arg2, i, j, k, dxl2.dxn));
               }

               i2 = !flag ? i3 : BotCameraRenderer.mix(i3 | 0xFF000000, i2, 1.0 - i4 / 255.0) & 16777215 | Math.max(i2 >>> 24, i4) << 24;
               flag = true;
            }
         }
      }

      if (!flag) {
         if (dxls != null && dxls.length > 0) {
            return 0;
         }

         i2 = arg.mapColor;
      }
      double d8 = switch (arg3) {
         case UP -> 1.0;
         case DOWN -> 0.5;
         case NORTH, SOUTH -> 0.8;
         default -> 0.62;
      };
      this.light.set(i + arg3.getStepX(), j + arg3.getStepY(), k + arg3.getStepZ());
      double d9;
      if (!arg.lava && arg.luminance < 12) {
         int i6 = this.light(this.light.getX(), this.light.getY(), this.light.getZ());
         int i7 = i6 >> 4;
         int i5 = i6 & 15;
         double d7 = Math.max(i7 * this.scene.daylight, (double)Math.max(i5, arg.luminance));
         d9 = BotCameraRenderer.LIGHT_CURVE[Mth.clamp((int)(d7 * 4.0 + 0.5), 0, 60)];
         if (!this.scene.skyLight) {
            d9 = Math.max(d9, 0.42);
         }
      } else {
         d9 = 1.0;
      }

      double d10 = d8 * d9;
      if (this.scene.target != null && this.scene.target.getX() == i && this.scene.target.getY() == j && this.scene.target.getZ() == k) {
         double d11 = Math.min(Math.min(d5, 1.0 - d5), Math.min(d6, 1.0 - d6));
         d10 = d11 < 0.035 ? 0.15 : d10 * 1.15;
      }

      int i8 = i2 >>> 24;
      return BotCameraRenderer.scale(i2, d10) & 16777215 | i8 << 24;
   }

   int light(int i, int j, int k) {
      long l = BlockPos.asLong(i, j, k);
      int i2 = (int)(l ^ l >>> 21 ^ l >>> 42) & 2047;
      if (this.lightKeys[i2] == l + 1L) {
         return this.lightValues[i2];
      } else {
         int i3 = 0;
         int i4 = 0;

         try {
            this.light.set(i, j, k);
            boolean flag = false;
            if (this.scene.skyLight) {
               LevelChunk worldChunk = this.world.getChunkSource().getChunk(i >> 4, k >> 4, false);
               flag = worldChunk != null && j > worldChunk.getHeight(Types.MOTION_BLOCKING, i & 15, k & 15);
               i3 = flag ? 15 : this.world.getBrightness(LightLayer.SKY, this.light);
            }

            i4 = flag && this.scene.daylight > 0.95 ? 0 : this.world.getBrightness(LightLayer.BLOCK, this.light);
         } catch (Throwable throwable) {
         }

         int i5 = i3 << 4 | i4;
         this.lightKeys[i2] = l + 1L;
         this.lightValues[i2] = i5;
         return i5;
      }
   }

   int tint(BlockState arg, int i, int j, int k, int l) {
      long l2 = BlockPos.asLong(i >> 1, l, k >> 1);
      int i2 = (int)(l2 ^ l2 >>> 19 ^ arg.hashCode()) & 1023;
      if (this.tintKeys[i2] == l2 + 1L && this.tintStates[i2] == arg) {
         return this.tintValues[i2];
      } else {
         int i3;
         try {
            this.pos.set(i, j, k);
            int i4 = BotCameraRenderer.CLIENT.getBlockColors().getColor(arg, this.world, this.pos, l);
            i3 = i4 == -1 ? -1 : 0xFF000000 | i4;
         } catch (Throwable throwable) {
            i3 = -1;
         }

         this.tintKeys[i2] = l2 + 1L;
         this.tintStates[i2] = arg;
         this.tintValues[i2] = i3;
         return i3;
      }
   }
}
