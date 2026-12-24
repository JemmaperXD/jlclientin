package jldlc.internal;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import org.jspecify.annotations.Nullable;

public final class SoulShatterEffect {
   public static final int APPEAR = 1;
   public static final int CRACK = 2;
   public static final int BURST = 4;
   private static final float APPEAR_AT = 0.38F;
   private static final float CRACK_AT = 0.72F;
   private static final float BURST_AT = 1.3F;
   private static final float GRAVITY = 15.0F;
   public final double x;
   public final double y;
   public final double z;
   public final boolean totem;
   public final float red;
   public final float green;
   public final float blue;
   private final int shardCount;
   private final int vertexCount;
   private final int[] shardVertexStart;
   private final int[] shardVertexCount;
   private final float[] shardCenters;
   private final float[] vertexPos;
   private final float[] vertexNormals;
   private final int[] vertexCodes;
   private final float[] flyPos;
   private final float[] velocities;
   private final float[] rotations;
   private final float[] spinAxes;
   private final float[] spinSpeeds;
   private final float[] launchDelays;
   private final float[] radialRatios;
   private final boolean[] detachFlags;
   private final boolean[] launched;
   private final float centroidX;
   private final float centroidY;
   private final float centroidZ;
   private final float modelMinY;
   private final float modelMaxY;
   private final float floorY;
   private final Random random;
   private float age;
   private int events = 1;
   private boolean cracked;
   private boolean burstFired;
   private float scanAmount;
   private float sweepAmount;
   private float flashAmount;
   private float srv;
   private float alphaLevel = 1.0F;
   private float scale = 1.0F;
   private float riseY;
   private float jitterX;
   private float jitterZ;

   private SoulShatterEffect(ShardMesh arg, double d, double e, double f, double g, double h, float i, boolean bl, int j, Random random) {
      this.x = d;
      this.y = e;
      this.z = f;
      this.totem = bl;
      this.red = (j >> 16 & 0xFF) / 255.0F;
      this.green = (j >> 8 & 0xFF) / 255.0F;
      this.blue = (j & 0xFF) / 255.0F;
      this.floorY = i;
      this.random = random;
      this.shardCount = arg.shards;
      this.vertexCount = arg.vertices;
      this.shardVertexStart = arg.start;
      this.shardVertexCount = arg.count;
      this.shardCenters = arg.center;
      this.vertexPos = arg.pos;
      this.vertexNormals = arg.nrm;
      this.vertexCodes = arg.code;
      this.flyPos = new float[this.shardCount * 3];
      this.velocities = new float[this.shardCount * 3];
      this.rotations = new float[this.shardCount * 4];
      this.spinAxes = new float[this.shardCount * 3];
      this.spinSpeeds = new float[this.shardCount];
      this.launchDelays = new float[this.shardCount];
      this.radialRatios = new float[this.shardCount];
      this.detachFlags = new boolean[this.shardCount];
      this.launched = new boolean[this.shardCount];
      float f2 = 0.0F;
      float f3 = 0.0F;
      float f4 = 0.0F;
      float f5 = Float.MAX_VALUE;
      float f6 = -Float.MAX_VALUE;

      for (int i2 = 0; i2 < this.shardCount; i2++) {
         f2 += this.shardCenters[i2 * 3];
         f3 += this.shardCenters[i2 * 3 + 1];
         f4 += this.shardCenters[i2 * 3 + 2];
      }

      for (int i5 = 0; i5 < this.vertexCount; i5++) {
         int i3 = this.shardOfVertex(i5);
         float f7 = this.shardCenters[i3 * 3 + 1] + this.vertexPos[i5 * 3 + 1];
         f5 = Math.min(f5, f7);
         f6 = Math.max(f6, f7);
      }

      this.centroidX = f2 / Math.max(1, this.shardCount);
      this.centroidY = f3 / Math.max(1, this.shardCount);
      this.centroidZ = f4 / Math.max(1, this.shardCount);
      this.modelMinY = this.vertexCount > 0 ? f5 : 0.0F;
      this.modelMaxY = this.vertexCount > 0 ? f6 : 1.8F;
      float f29 = (float)(g - d) - this.centroidX;
      float f30 = (float)(h - f) - this.centroidZ;
      float f31 = (float)Math.sqrt(f29 * f29 + f30 * f30);
      if (f31 < 0.001F) {
         f29 = 0.0F;
         f30 = 1.0F;
      } else {
         f29 /= f31;
         f30 /= f31;
      }

      float f8 = this.centroidX + f29 * 0.3F;
      float f9 = this.centroidY + 0.15F;
      float f10 = this.centroidZ + f30 * 0.3F;
      float f11 = -f29;
      float f12 = -f30;
      float f13 = 0.001F;

      for (int i4 = 0; i4 < this.shardCount; i4++) {
         float f14 = this.shardCenters[i4 * 3] - f8;
         float f15 = this.shardCenters[i4 * 3 + 1] - f9;
         float f16 = this.shardCenters[i4 * 3 + 2] - f10;
         this.radialRatios[i4] = (float)Math.sqrt(f14 * f14 + f15 * f15 + f16 * f16);
         f13 = Math.max(f13, this.radialRatios[i4]);
      }

      for (int i6 = 0; i6 < this.shardCount; i6++) {
         int i7 = i6 * 3;
         float f32 = this.radialRatios[i6] / f13;
         this.radialRatios[i6] = f32;
         this.launchDelays[i6] = f32 * 0.22F + random.nextFloat() * 0.04F;
         this.rotations[i6 * 4 + 3] = 1.0F;
         float f33 = random.nextFloat() * 2.0F - 1.0F;
         float f17 = random.nextFloat() * 2.0F - 1.0F;
         float f18 = random.nextFloat() * 2.0F - 1.0F;
         float f19 = (float)Math.sqrt(f33 * f33 + f17 * f17 + f18 * f18);
         if (f19 < 0.001F) {
            f33 = 0.0F;
            f17 = 1.0F;
            f18 = 0.0F;
            f19 = 1.0F;
         }

         this.spinAxes[i7] = f33 / f19;
         this.spinAxes[i7 + 1] = f17 / f19;
         this.spinAxes[i7 + 2] = f18 / f19;
         float f20 = this.shardCenters[i7] - f8;
         float f21 = this.shardCenters[i7 + 1] - f9;
         float f22 = this.shardCenters[i7 + 2] - f10;
         float f23 = Math.max(0.001F, (float)Math.sqrt(f20 * f20 + f21 * f21 + f22 * f22));
         f20 /= f23;
         f21 /= f23;
         f22 /= f23;
         float f24 = this.shardCenters[i7] - this.centroidX;
         float f25 = this.shardCenters[i7 + 2] - this.centroidZ;
         float f26 = (float)Math.sqrt(f24 * f24 + f25 * f25);
         if (f26 < 0.001F) {
            double d2 = random.nextDouble() * Math.PI * 2.0;
            f24 = (float)Math.cos(d2);
            f25 = (float)Math.sin(d2);
         } else {
            f24 /= f26;
            f25 /= f26;
         }

         if (bl) {
            this.detachFlags[i6] = f32 < 0.16F && random.nextFloat() < 0.85F;
            float f34 = this.randBetween(0.4F, 1.1F);
            float f27 = this.randBetween(0.1F, 0.4F);
            this.velocities[i7] = f20 * f34 + f11 * f27;
            this.velocities[i7 + 1] = f21 * f34 + this.randBetween(0.3F, 1.0F);
            this.velocities[i7 + 2] = f22 * f34 + f12 * f27;
            this.spinSpeeds[i6] = this.randBetween(2.0F, 7.0F);
         } else {
            this.detachFlags[i6] = true;
            float f35 = this.randBetween(0.6F, 1.8F);
            float f36 = this.randBetween(1.1F, 2.6F) * (1.25F - f32);
            float f28 = this.randBetween(0.4F, 1.2F);
            this.velocities[i7] = f24 * f35 + f20 * f36 + f11 * f28;
            this.velocities[i7 + 1] = f21 * f36 + this.randBetween(1.2F, 3.2F);
            this.velocities[i7 + 2] = f25 * f35 + f22 * f36 + f12 * f28;
            this.spinSpeeds[i6] = this.randBetween(5.0F, 15.0F);
         }
      }

      this.update(0.0F);
   }

   public static SoulShatterEffect create(
      Minecraft arg, @Nullable LivingEntity arg2, double d, double e, double f, float g, float h, boolean bl, boolean bl2, boolean bl3, int i, float j
   ) {
      Random random = new Random();
      double[] ds = new double[]{d, e, f};
      List list = arg2 != null ? ModelBoxCapture.capture(arg, arg2, j, ds) : null;
      if (list == null) {
         ds[0] = d;
         ds[1] = e;
         ds[2] = f;
         float f2 = bl ? 1.0F : Math.max(0.4F, Math.min(1.6F, h / 1.8F));
         list = ModelBoxCapture.steve(g, f2);
      }

      ShardMesh spo2 = ShardMesh.build(list, bl3, random);
      Vec3 vec = arg.player != null ? arg.player.getEyePosition() : new Vec3(ds[0], ds[1] + 1.6, ds[2] + 3.0);
      float f3 = groundOffset(arg.level, ds[0], ds[1], ds[2]);
      return new SoulShatterEffect(spo2, ds[0], ds[1], ds[2], vec.x, vec.z, f3, bl2, i, random);
   }

   private static float groundOffset(@Nullable ClientLevel arg, double d, double e, double f) {
      if (arg == null) {
         return 0.0F;
      } else {
         MutableBlockPos obj = new MutableBlockPos();
         int i = Mth.floor(d);
         int i2 = Mth.floor(f);
         int i3 = Mth.floor(e + 0.5);

         for (int i4 = i3; i4 > i3 - 10; i4--) {
            obj.set(i, i4, i2);
            VoxelShape voxelShape = arg.getBlockState(obj).getCollisionShape(arg, obj);
            if (!voxelShape.isEmpty()) {
               double d2 = i4 + voxelShape.max(Axis.Y);
               if (d2 <= e + 0.6) {
                  return (float)(d2 - e);
               }
            }
         }

         return -10.0F;
      }
   }

   public boolean update(float f) {
      this.age += f;
      float f2 = this.age;
      this.scanAmount = f2 < 0.38F ? this.modelMinY - 0.05F + f2 / 0.38F * (this.modelMaxY - this.modelMinY + 0.15F) : 10000.0F;
      this.flashAmount = f2 < 0.38F ? 0.25F : (float)Math.exp(-(f2 - 0.38F) * 5.0F);
      this.sweepAmount = f2 > 0.55F && f2 < 1.1F ? this.modelMaxY + 0.15F - (f2 - 0.55F) / 0.55F * (this.modelMaxY - this.modelMinY + 0.5F) : -10000.0F;
      this.srv = f2 < 1.3F ? smoothstep(0.72F, 1.26F, f2) * 1.12F : 2.0F;
      if (!this.cracked && f2 >= 0.72F) {
         this.cracked = true;
         this.events |= 2;
      }

      if (!this.burstFired && f2 >= 1.3F) {
         this.burstFired = true;
         this.events |= 4;
      }

      this.scale = 1.025F + (f2 < 0.38F ? 0.05F : 0.05F * (float)Math.exp(-(f2 - 0.38F) * 7.0F));
      this.riseY = smoothstep(0.38F, 1.3F, f2) * 0.09F;
      float f3 = smoothstep(0.95F, 1.3F, f2) * (this.burstFired && this.totem ? 0.0F : 0.014F);
      this.jitterX = (this.random.nextFloat() - 0.5F) * f3;
      this.jitterZ = (this.random.nextFloat() - 0.5F) * f3;
      if (this.totem) {
         float f4 = smoothstep(1.8F, 2.45F, f2);
         this.alphaLevel = 1.0F - f4;
         this.scale *= 1.0F + 0.06F * f4;
         this.riseY += f4 * 0.12F;
      }

      for (int i2 = 0; i2 < this.shardCount; i2++) {
         if (this.detachFlags[i2] && !(f2 < 1.3F + this.launchDelays[i2])) {
            int i = i2 * 3;
            if (!this.launched[i2]) {
               this.launched[i2] = true;
               this.flyPos[i] = this.centroidX + (this.shardCenters[i] - this.centroidX) * this.scale + this.jitterX;
               this.flyPos[i + 1] = this.centroidY + (this.shardCenters[i + 1] - this.centroidY) * this.scale + this.riseY;
               this.flyPos[i + 2] = this.centroidZ + (this.shardCenters[i + 2] - this.centroidZ) * this.scale + this.jitterZ;
            }

            this.velocities[i + 1] = this.velocities[i + 1] - 15.0F * f;
            float f5 = (float)Math.pow(0.7, f);
            this.velocities[i] = this.velocities[i] * f5;
            this.velocities[i + 1] = this.velocities[i + 1] * f5;
            this.velocities[i + 2] = this.velocities[i + 2] * f5;
            this.flyPos[i] = this.flyPos[i] + this.velocities[i] * f;
            this.flyPos[i + 1] = this.flyPos[i + 1] + this.velocities[i + 1] * f;
            this.flyPos[i + 2] = this.flyPos[i + 2] + this.velocities[i + 2] * f;
            if (this.flyPos[i + 1] < this.floorY + 0.02F) {
               this.flyPos[i + 1] = this.floorY + 0.02F;
               if (this.velocities[i + 1] < 0.0F) {
                  this.velocities[i + 1] = this.velocities[i + 1] * -0.28F;
                  this.velocities[i] = this.velocities[i] * 0.5F;
                  this.velocities[i + 2] = this.velocities[i + 2] * 0.5F;
                  this.spinSpeeds[i2] = this.spinSpeeds[i2] * 0.5F;
               }
            }

            this.sse(i2, this.spinSpeeds[i2] * f);
         }
      }

      return this.totem ? f2 < 2.5F : f2 < 4.0F;
   }

   private void sse(int i, float f) {
      if (f != 0.0F) {
         int i2 = i * 3;
         int i3 = i * 4;
         float f2 = f * 0.5F;
         float f3 = (float)Math.sin(f2);
         float f4 = (float)Math.cos(f2);
         float f5 = this.spinAxes[i2] * f3;
         float f6 = this.spinAxes[i2 + 1] * f3;
         float f7 = this.spinAxes[i2 + 2] * f3;
         float f8 = this.rotations[i3];
         float f9 = this.rotations[i3 + 1];
         float f10 = this.rotations[i3 + 2];
         float f11 = this.rotations[i3 + 3];
         float f12 = f4 * f8 + f5 * f11 + f6 * f10 - f7 * f9;
         float f13 = f4 * f9 - f5 * f10 + f6 * f11 + f7 * f8;
         float f14 = f4 * f10 + f5 * f9 - f6 * f8 + f7 * f11;
         float f15 = f4 * f11 - f5 * f8 - f6 * f9 - f7 * f10;
         float f16 = (float)Math.sqrt(f12 * f12 + f13 * f13 + f14 * f14 + f15 * f15);
         this.rotations[i3] = f12 / f16;
         this.rotations[i3 + 1] = f13 / f16;
         this.rotations[i3 + 2] = f14 / f16;
         this.rotations[i3 + 3] = f15 / f16;
      }
   }

   public int write(ByteBuffer byteBuffer, double d, double e, double f) {
      float f2 = (float)(this.x - d);
      float f3 = (float)(this.y - e);
      float f4 = (float)(this.z - f);
      int i = 0;

      for (int i2 = 0; i2 < this.shardCount; i2++) {
         int i3 = i2 * 3;
         float f8 = this.scale;
         float f9 = 1.0F;
         boolean flag = this.launched[i2];
         float f5;
         float f6;
         float f7;
         if (flag) {
            float f10 = this.age - 1.3F - this.launchDelays[i2];
            f9 = this.totem ? 1.0F - smoothstep(0.5F, 1.1F, f10) : 1.0F - smoothstep(1.2F, 2.1F, f10);
            if (f9 <= 0.004F) {
               continue;
            }

            f8 = this.scale * (0.3F + 0.7F * f9);
            f5 = this.flyPos[i3];
            f6 = this.flyPos[i3 + 1];
            f7 = this.flyPos[i3 + 2];
         } else {
            f5 = this.centroidX + (this.shardCenters[i3] - this.centroidX) * this.scale + this.jitterX;
            f6 = this.centroidY + (this.shardCenters[i3 + 1] - this.centroidY) * this.scale + this.riseY;
            f7 = this.centroidZ + (this.shardCenters[i3 + 2] - this.centroidZ) * this.scale + this.jitterZ;
         }

         float f27 = smoothstep(this.radialRatios[i2] - 0.1F, this.radialRatios[i2], this.srv);
         float f11 = this.rotations[i2 * 4];
         float f12 = this.rotations[i2 * 4 + 1];
         float f13 = this.rotations[i2 * 4 + 2];
         float f14 = this.rotations[i2 * 4 + 3];
         int i4 = this.shardVertexStart[i2];
         int i5 = i4 + this.shardVertexCount[i2];

         for (int i6 = i4; i6 < i5; i6++) {
            int i7 = i6 * 3;
            float f15 = this.vertexPos[i7] * f8;
            float f16 = this.vertexPos[i7 + 1] * f8;
            float f17 = this.vertexPos[i7 + 2] * f8;
            float f18 = this.vertexNormals[i7];
            float f19 = this.vertexNormals[i7 + 1];
            float f20 = this.vertexNormals[i7 + 2];
            if (flag) {
               float f21 = 2.0F * (f12 * f17 - f13 * f16);
               float f22 = 2.0F * (f13 * f15 - f11 * f17);
               float f23 = 2.0F * (f11 * f16 - f12 * f15);
               float f24 = f15 + f14 * f21 + (f12 * f23 - f13 * f22);
               float f25 = f16 + f14 * f22 + (f13 * f21 - f11 * f23);
               float f26 = f17 + f14 * f23 + (f11 * f22 - f12 * f21);
               f15 = f24;
               f16 = f25;
               f17 = f26;
               f21 = 2.0F * (f12 * f20 - f13 * f19);
               f22 = 2.0F * (f13 * f18 - f11 * f20);
               f23 = 2.0F * (f11 * f19 - f12 * f18);
               f24 = f18 + f14 * f21 + (f12 * f23 - f13 * f22);
               f25 = f19 + f14 * f22 + (f13 * f21 - f11 * f23);
               f26 = f20 + f14 * f23 + (f11 * f22 - f12 * f21);
               f18 = f24;
               f19 = f25;
               f20 = f26;
            }

            byteBuffer.putFloat(f2 + f5 + f15);
            byteBuffer.putFloat(f3 + f6 + f16);
            byteBuffer.putFloat(f4 + f7 + f17);
            byteBuffer.putInt(this.vertexCodes[i6]);
            byteBuffer.putFloat(f27);
            byteBuffer.putFloat(f9);
            byteBuffer.put(packNormal(f18));
            byteBuffer.put(packNormal(f19));
            byteBuffer.put(packNormal(f20));
            byteBuffer.put((byte)0);
            i++;
         }
      }

      return i;
   }

   public boolean sample(Random random, double[] ds) {
      for (int i = 0; i < 6; i++) {
         int i2 = random.nextInt(Math.max(1, this.shardCount));
         if (i2 < this.shardCount && this.launched[i2]) {
            int i3 = i2 * 3;
            ds[0] = this.x + this.flyPos[i3];
            ds[1] = this.y + this.flyPos[i3 + 1];
            ds[2] = this.z + this.flyPos[i3 + 2];
            ds[3] = this.velocities[i3];
            ds[4] = this.velocities[i3 + 1];
            ds[5] = this.velocities[i3 + 2];
            return true;
         }
      }

      return false;
   }

   public int takeEvents() {
      int i = this.events;
      this.events = 0;
      return i;
   }

   public int vertices() {
      return this.vertexCount;
   }

   public double centerX() {
      return this.x + this.centroidX;
   }

   public double centerY() {
      return this.y + this.centroidY;
   }

   public double centerZ() {
      return this.z + this.centroidZ;
   }

   public float scan() {
      return this.scanAmount;
   }

   public float sweep() {
      return this.sweepAmount;
   }

   public float flash() {
      return this.flashAmount;
   }

   public float broken() {
      return !this.totem && this.burstFired ? 1.0F : 0.0F;
   }

   public float alpha() {
      return this.alphaLevel;
   }

   private int shardOfVertex(int i) {
      int i2 = 0;
      int i3 = this.shardCount - 1;

      while (i2 < i3) {
         int i4 = i2 + i3 + 1 >>> 1;
         if (this.shardVertexStart[i4] <= i) {
            i2 = i4;
         } else {
            i3 = i4 - 1;
         }
      }

      return i2;
   }

   private float randBetween(float f, float g) {
      return f + (g - f) * this.random.nextFloat();
   }

   private static byte packNormal(float f) {
      return (byte)Math.round(Math.max(-1.0F, Math.min(1.0F, f)) * 127.0F);
   }

   private static float smoothstep(float f, float g, float h) {
      float f2 = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
      return f2 * f2 * (3.0F - 2.0F * f2);
   }
}
