package jldlc.internal;

public final class BlockEspBox {
   public final long qzu;
   public final int qzv;
   public final float qzw;
   public final float qzx;
   public final float qzy;
   public final float qzz;
   public final float raa;
   public final float rab;

   public BlockEspBox(long pos, int color, float x0, float y0, float z0, float x1, float y1, float z1) {
      this.qzu = pos;
      this.qzv = color;
      this.qzw = x0;
      this.qzx = y0;
      this.qzy = z0;
      this.qzz = x1;
      this.raa = y1;
      this.rab = z1;
   }

   public boolean fullCube() {
      return this.qzw == 0.0F && this.qzx == 0.0F && this.qzy == 0.0F && this.qzz == 1.0F && this.raa == 1.0F && this.rab == 1.0F;
   }

   public long pos() {
      return this.qzu;
   }

   public int color() {
      return this.qzv;
   }

   public float x0() {
      return this.qzw;
   }

   public float y0() {
      return this.qzx;
   }

   public float z0() {
      return this.qzy;
   }

   public float x1() {
      return this.qzz;
   }

   public float y1() {
      return this.raa;
   }

   public float z1() {
      return this.rab;
   }
}
