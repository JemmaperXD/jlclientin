package jldlc.internal;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Random;
import net.minecraft.world.phys.Vec3;

public final class LightningStrikeState {
   private static final float SOUND_SPEED = 343.0F;
   private final Random random = new Random();
   private final float[] sts = new float[320];
   private final float[] stt = new float[320];
   private final ArrayDeque<PendingThunder> pendingThunder = new ArrayDeque<>();
   private final ArrayDeque<ThunderStrike> dueThunder = new ArrayDeque<>();
   private int stw;
   private double nextStrikeDelay = 4.0;
   private boolean sty;
   private boolean stz;
   private double elapsed;
   private double duration;
   private float[] flashTimes = new float[0];
   private float[] flashWeights = new float[0];
   private double sue;
   private double suf;
   private double sug;
   private float suh;
   private double frozenElapsed = -1.0;

   public void freeze(double d) {
      this.frozenElapsed = d;
   }

   public void reset() {
      this.sty = false;
      this.stw = 0;
      this.pendingThunder.clear();
      this.dueThunder.clear();
      this.nextStrikeDelay = 3.0 + this.random.nextDouble() * 4.0;
   }

   public void strike(Vec3 arg, float f, double d, float g, boolean bl) {
      this.beginStrike(arg, f, d, g, bl, this.random.nextDouble() * Math.PI * 2.0);
   }

   public void strike(Vec3 arg, float f, double d, float g, boolean bl, double e) {
      this.beginStrike(arg, f, d, g, bl, e);
   }

   public void update(double d, float f, Vec3 arg, float g, double e) {
      if (this.sty) {
         this.elapsed = this.frozenElapsed >= 0.0 ? this.frozenElapsed : this.elapsed + d;
         if (this.elapsed > this.duration) {
            this.sty = false;
            this.stw = 0;
         }
      }

      Iterator iter = this.pendingThunder.iterator();

      while (iter.hasNext()) {
         PendingThunder stf2 = (PendingThunder)iter.next();
         stf2.left -= d;
         if (stf2.left <= 0.0) {
            this.dueThunder.add(stf2.thunder);
            iter.remove();
         }
      }

      if (!(f <= 0.001)) {
         this.nextStrikeDelay -= d;
         if (this.nextStrikeDelay <= 0.0 && !this.sty) {
            double d2 = 55.0 - 50.0 * f;
            this.nextStrikeDelay = Math.max(1.5, -Math.log(1.0 - this.random.nextDouble()) * d2);
            float f2 = (float)(220.0 * Math.pow(14.0, this.random.nextDouble()));
            this.beginStrike(arg, g, e, f2, this.random.nextDouble() < 0.4, this.random.nextDouble() * Math.PI * 2.0);
         }
      }
   }

   private void beginStrike(Vec3 arg, float f, double d, float g, boolean bl, double e) {
      this.suh = g;
      this.sue = arg.x + Math.cos(e) * g;
      this.sug = arg.z + Math.sin(e) * g;
      this.suf = arg.y + f + 30.0 + this.random.nextDouble() * 80.0;
      this.stz = bl;
      int i = bl ? 1 + this.random.nextInt(4) : 3 + this.random.nextInt(5);
      this.flashTimes = new float[i];
      this.flashWeights = new float[i];
      float f2 = 0.0F;

      for (int i2 = 0; i2 < i; i2++) {
         this.flashTimes[i2] = f2;
         this.flashWeights[i2] = i2 == 0 ? 1.0F : 0.45F + 0.5F * this.random.nextFloat();
         f2 += bl ? 0.04F + 0.1F * this.random.nextFloat() : 0.03F + 0.14F * this.random.nextFloat();
      }

      this.elapsed = 0.0;
      this.duration = f2 + (bl ? 0.7 : 0.45);
      this.sty = true;
      this.stw = 0;
      if (bl) {
         this.buildBolt(d);
      }

      if (this.pendingThunder.size() < 6) {
         this.pendingThunder.add(new PendingThunder(g / 343.0F, new ThunderStrike(this.sue, this.sug, g, bl)));
      }
   }

   public ThunderStrike nextThunder() {
      return this.dueThunder.poll();
   }

   public float brightness() {
      if (!this.sty) {
         return 0.0F;
      } else {
         float f = 0.0F;

         for (int i = 0; i < this.flashTimes.length; i++) {
            float f2 = (float)this.elapsed - this.flashTimes[i];
            if (!(f2 < 0.0F)) {
               float f3 = Math.min(1.0F, f2 / 0.008F);
               f += this.flashWeights[i] * f3 * (float)Math.exp(-f2 / (this.stz ? 0.05F : 0.07F));
            }
         }

         float f4 = (float)this.elapsed;
         return f + (this.stz ? 0.16F : 0.08F) * (float)Math.exp(-f4 / 0.28F) * Math.min(1.0F, f4 / 0.02F);
      }
   }

   public float boltBrightness() {
      if (this.sty && this.stz) {
         float f = 0.0F;

         for (int i = 0; i < this.flashTimes.length; i++) {
            float f2 = (float)this.elapsed - this.flashTimes[i];
            if (!(f2 < 0.0F)) {
               f = Math.max(f, this.flashWeights[i] * Math.min(1.0F, f2 / 0.006F) * (float)Math.exp(-f2 / 0.09F));
            }
         }

         float f3 = (float)this.elapsed - this.flashTimes[this.flashTimes.length - 1];
         if (f3 > 0.0F) {
            f = Math.max(f, 0.18F * (float)Math.exp(-f3 / 0.2F));
         }

         return f;
      } else {
         return 0.0F;
      }
   }

   public boolean active() {
      return this.sty;
   }

   public boolean isBolt() {
      return this.stz;
   }

   public float distance() {
      return this.suh;
   }

   public double x() {
      return this.sue;
   }

   public double y() {
      return this.suf;
   }

   public double z() {
      return this.sug;
   }

   public int segments() {
      return this.sty && this.stz ? this.stw : 0;
   }

   public float[] segA() {
      return this.sts;
   }

   public float[] segB() {
      return this.stt;
   }

   private void buildBolt(double d) {
      double d2 = (this.random.nextDouble() - 0.5) * 120.0;
      double d3 = (this.random.nextDouble() - 0.5) * 120.0;
      double d4 = d - this.suf;
      float[] fs = this.jaggedPath(0.0, 0.0, 0.0, d2, d4, d3, 40, 0.11);
      this.stw = 0;
      this.appendSegments(fs, 1.6F, 1.0F, 0.12F);
      int i = 3 + this.random.nextInt(4);
      int i2 = fs.length / 3;

      for (int i3 = 0; i3 < i && this.stw < 76; i3++) {
         int i4 = 2 + this.random.nextInt(Math.max(1, (int)(i2 * 0.65)));
         double d5 = fs[i4 * 3];
         double d6 = fs[i4 * 3 + 1];
         double d7 = fs[i4 * 3 + 2];
         double d8 = -d4 * (0.12 + 0.28 * this.random.nextDouble());
         double d9 = this.random.nextDouble() * Math.PI * 2.0;
         double d10 = d5 + Math.cos(d9) * d8 * 0.7;
         double d11 = d7 + Math.sin(d9) * d8 * 0.7;
         double d12 = d6 - d8 * (0.55 + 0.4 * this.random.nextDouble());
         float[] fs2 = this.jaggedPath(d5, d6, d7, d10, d12, d11, 6 + this.random.nextInt(7), 0.16);
         this.appendSegments(fs2, 0.75F, 0.4F + 0.25F * this.random.nextFloat(), 0.75F);
      }
   }

   private float[] jaggedPath(double d, double e, double f, double g, double h, double i, int j, double k) {
      float[] fs = new float[(j + 1) * 3];
      double d2 = g - d;
      double d3 = h - e;
      double d4 = i - f;
      double d5 = Math.sqrt(d2 * d2 + d3 * d3 + d4 * d4) / j;
      double d6 = 0.0;
      double d7 = 0.0;
      double d8 = 0.0;

      for (int i2 = 0; i2 <= j; i2++) {
         double d9 = (double)i2 / j;
         if (i2 > 0 && i2 < j) {
            d6 = d6 * 0.9 + (this.random.nextDouble() - 0.5) * d5 * k * 9.0;
            d8 = d8 * 0.9 + (this.random.nextDouble() - 0.5) * d5 * k * 9.0;
            d7 = d7 * 0.8 + (this.random.nextDouble() - 0.5) * d5 * k * 2.0;
         } else {
            d6 = 0.0;
            d7 = 0.0;
            d8 = 0.0;
         }

         double d10 = Math.min(1.0, (1.0 - d9) * 6.0);
         fs[i2 * 3] = (float)(d + d2 * d9 + d6 * d10);
         fs[i2 * 3 + 1] = (float)(e + d3 * d9 + d7 * d10);
         fs[i2 * 3 + 2] = (float)(f + d4 * d9 + d8 * d10);
      }

      return fs;
   }

   private void appendSegments(float[] fs, float f, float g, float h) {
      int i = fs.length / 3;

      for (int i2 = 0; i2 < i - 1 && this.stw < 80; i2++) {
         int i3 = this.stw * 4;
         float f2 = 1.0F - h * i2 / Math.max(1, i - 1);
         this.sts[i3] = fs[i2 * 3];
         this.sts[i3 + 1] = fs[i2 * 3 + 1];
         this.sts[i3 + 2] = fs[i2 * 3 + 2];
         this.sts[i3 + 3] = f * (0.35F + 0.65F * f2);
         this.stt[i3] = fs[(i2 + 1) * 3];
         this.stt[i3 + 1] = fs[(i2 + 1) * 3 + 1];
         this.stt[i3 + 2] = fs[(i2 + 1) * 3 + 2];
         this.stt[i3 + 3] = g * f2;
         this.stw++;
      }
   }
}
