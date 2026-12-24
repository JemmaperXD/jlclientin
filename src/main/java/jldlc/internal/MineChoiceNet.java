package jldlc.internal;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

public final class MineChoiceNet {
   public final int in;
   public final int hidden;
   public final double[] p;
   public final double[] mu;
   public final double[] sd;
   private final int inputWeightEnd;
   private final int hiddenBiasEnd;
   private final int outputWeightEnd;

   public MineChoiceNet(int i, int j) {
      this.in = i;
      this.hidden = j;
      this.inputWeightEnd = j * i;
      this.hiddenBiasEnd = this.inputWeightEnd + j;
      this.outputWeightEnd = this.hiddenBiasEnd + j;
      this.p = new double[this.outputWeightEnd + 1];
      this.mu = new double[i];
      this.sd = new double[i];
      Arrays.fill(this.sd, 1.0);
   }

   public void init(Random random) {
      double d = Math.sqrt(1.0 / this.in);

      for (int i = 0; i < this.inputWeightEnd; i++) {
         this.p[i] = random.nextGaussian() * d;
      }

      double d2 = 0.3 * Math.sqrt(1.0 / this.hidden);

      for (int i2 = 0; i2 < this.hidden; i2++) {
         this.p[this.hiddenBiasEnd + i2] = random.nextGaussian() * d2;
      }
   }

   public MineChoiceNet copy() {
      MineChoiceNet tqa2 = new MineChoiceNet(this.in, this.hidden);
      System.arraycopy(this.p, 0, tqa2.p, 0, this.p.length);
      System.arraycopy(this.mu, 0, tqa2.mu, 0, this.in);
      System.arraycopy(this.sd, 0, tqa2.sd, 0, this.in);
      return tqa2;
   }

   public void normalize(double[] ds, int i, double[] es, int j) {
      for (int i2 = 0; i2 < this.in; i2++) {
         es[j + i2] = Math.max(-8.0, Math.min(8.0, (ds[i + i2] - this.mu[i2]) / this.sd[i2]));
      }
   }

   void silence(int i) {
      for (int i2 = 0; i2 < this.hidden; i2++) {
         this.p[i2 * this.in + i] = 0.0;
      }
   }

   double forward(double[] ds, int i, double[] es) {
      double d = this.p[this.outputWeightEnd];

      for (int i2 = 0; i2 < this.hidden; i2++) {
         double d2 = this.p[this.inputWeightEnd + i2];
         int i3 = i2 * this.in;

         for (int i4 = 0; i4 < this.in; i4++) {
            d2 += this.p[i3 + i4] * ds[i + i4];
         }

         es[i2] = Math.tanh(d2);
         d += this.p[this.hiddenBiasEnd + i2] * es[i2];
      }

      return d;
   }

   void backward(double[] ds, int i, double[] es, double d, double[] fs) {
      fs[this.outputWeightEnd] = fs[this.outputWeightEnd] + d;

      for (int i2 = 0; i2 < this.hidden; i2++) {
         fs[this.hiddenBiasEnd + i2] = fs[this.hiddenBiasEnd + i2] + d * es[i2];
         double d2 = d * this.p[this.hiddenBiasEnd + i2] * (1.0 - es[i2] * es[i2]);
         if (d2 != 0.0) {
            fs[this.inputWeightEnd + i2] = fs[this.inputWeightEnd + i2] + d2;
            int i3 = i2 * this.in;

            for (int i4 = 0; i4 < this.in; i4++) {
               fs[i3 + i4] = fs[i3 + i4] + d2 * ds[i + i4];
            }
         }
      }
   }

   public double[] scores(MineCandidateGrid arg) {
      double[] ds = new double[arg.n];
      double[] ds2 = new double[this.in];
      double[] ds3 = new double[this.hidden];

      for (int i = 0; i < arg.n; i++) {
         this.normalize(arg.f, i * 32, ds2, 0);
         ds[i] = this.forward(ds2, 0, ds3);
      }

      return ds;
   }

   public void write(DataOutputStream dataOutputStream) throws IOException {
      dataOutputStream.writeInt(this.in);
      dataOutputStream.writeInt(this.hidden);

      for (int i = 0; i < this.in; i++) {
         dataOutputStream.writeFloat((float)this.mu[i]);
         dataOutputStream.writeFloat((float)this.sd[i]);
      }

      for (double d : this.p) {
         dataOutputStream.writeFloat((float)d);
      }
   }

   public static MineChoiceNet read(DataInputStream dataInputStream) throws IOException {
      int i = dataInputStream.readInt();
      int i2 = dataInputStream.readInt();
      if (i == 32 && i2 > 0 && i2 <= 256) {
         MineChoiceNet tqa2 = new MineChoiceNet(i, i2);

         for (int i3 = 0; i3 < i; i3++) {
            tqa2.mu[i3] = dataInputStream.readFloat();
            tqa2.sd[i3] = dataInputStream.readFloat();
         }

         for (int i4 = 0; i4 < tqa2.p.length; i4++) {
            tqa2.p[i4] = dataInputStream.readFloat();
         }

         return tqa2;
      } else {
         throw new IOException("choice shape");
      }
   }
}
