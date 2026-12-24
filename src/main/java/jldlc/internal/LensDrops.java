package jldlc.internal;

import com.mojang.blaze3d.buffers.Std140Builder;
import java.util.Random;

public final class LensDrops {
   private final Random random = new Random();
   private final float[] dropX = new float[16];
   private final float[] dropY = new float[16];
   private final float[] dropSize = new float[16];
   private final float[] dropAge = new float[16];
   private final float[] dropLifetime = new float[16];
   private final float[] dropFallSpeed = new float[16];
   private final boolean[] active = new boolean[16];
   private float spawnAccumulator;

   public void clear() {
      for (int i = 0; i < 16; i++) {
         this.active[i] = false;
      }

      this.spawnAccumulator = 0.0F;
   }

   public void update(float f, float g, float h) {
      this.spawnAccumulator += g * f;

      while (this.spawnAccumulator >= 1.0F) {
         this.spawnAccumulator--;
         this.spawnDrop();
      }

      for (int i = 0; i < 16; i++) {
         if (this.active[i]) {
            this.dropAge[i] = this.dropAge[i] + f * (1.0F + h * 3.0F);
            if (this.dropFallSpeed[i] > 0.0F && this.dropAge[i] > 0.4F) {
               this.dropFallSpeed[i] = this.dropFallSpeed[i] + f * 0.05F;
               this.dropY[i] = this.dropY[i] - this.dropFallSpeed[i] * f;
            }

            if (this.dropAge[i] >= this.dropLifetime[i] || this.dropY[i] < -0.05F) {
               this.active[i] = false;
            }
         }
      }
   }

   private void spawnDrop() {
      int i = -1;
      float f = -1.0F;

      for (int i2 = 0; i2 < 16; i2++) {
         if (!this.active[i2]) {
            i = i2;
            break;
         }

         float f2 = this.dropAge[i2] / this.dropLifetime[i2];
         if (f2 > f) {
            f = f2;
            i = i2;
         }
      }

      this.dropX[i] = 0.06F + 0.88F * this.random.nextFloat();
      this.dropY[i] = 0.12F + 0.84F * this.random.nextFloat();
      float f3 = this.random.nextFloat();
      this.dropSize[i] = 0.018F + 0.05F * f3 * f3;
      this.dropAge[i] = 0.0F;
      this.dropLifetime[i] = 1.8F + 2.8F * this.random.nextFloat();
      this.dropFallSpeed[i] = this.dropSize[i] > 0.013F && this.random.nextFloat() < 0.55F ? 0.015F + 0.04F * this.random.nextFloat() : 0.0F;
      this.active[i] = true;
   }

   public int count() {
      return 16;
   }

   public boolean any() {
      for (boolean flag : this.active) {
         if (flag) {
            return true;
         }
      }

      return false;
   }

   public void write(Std140Builder std140Builder) {
      for (int i = 0; i < 16; i++) {
         if (!this.active[i]) {
            std140Builder.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
         } else {
            float f = this.dropAge[i] / this.dropLifetime[i];
            float f2 = Math.min(1.0F, this.dropAge[i] / 0.12F);
            float f3 = 1.0F - Math.max(0.0F, (f - 0.65F) / 0.35F);
            std140Builder.putVec4(this.dropX[i], this.dropY[i], this.dropSize[i], 0.95F * f2 * f3 * f3);
         }
      }
   }
}
