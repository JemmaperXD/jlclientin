package jldlc.internal;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Random;

public final class NeuralNet {
   public final int in;
   public final int h1;
   public final int h2;
   public final int out;
   public final double[] p;
   private final int w1Start;
   private final int b1Start;
   private final int w2Start;
   private final int b2Start;
   private final int w3Start;
   private final int b3Start;

   public NeuralNet(int i, int j, int k, int l) {
      this.in = i;
      this.h1 = j;
      this.h2 = k;
      this.out = l;
      this.w1Start = 0;
      this.b1Start = this.w1Start + j * i;
      this.w2Start = this.b1Start + j;
      this.b2Start = this.w2Start + k * j;
      this.w3Start = this.b2Start + k;
      this.b3Start = this.w3Start + l * k;
      this.p = new double[this.b3Start + l];
   }

   public void init(Random random, double[] ds) {
      this.initGaussian(random, this.w1Start, this.h1 * this.in, Math.sqrt(1.0 / this.in));
      this.initGaussian(random, this.w2Start, this.h2 * this.h1, Math.sqrt(1.0 / this.h1));
      this.initGaussian(random, this.w3Start, this.out * this.h2, 0.1 * Math.sqrt(1.0 / this.h2));

      for (int i = 0; i < this.out; i++) {
         this.p[this.b3Start + i] = ds[i];
      }
   }

   private void initGaussian(Random random, int i, int j, double d) {
      for (int i2 = 0; i2 < j; i2++) {
         this.p[i + i2] = random.nextGaussian() * d;
      }
   }

   public int size() {
      return this.p.length;
   }

   public NeuralNet copy() {
      NeuralNet tbx2 = new NeuralNet(this.in, this.h1, this.h2, this.out);
      System.arraycopy(this.p, 0, tbx2.p, 0, this.p.length);
      return tbx2;
   }

   public void forward(double[] ds, double[] es, double[] fs, double[] gs) {
      for (int i = 0; i < this.h1; i++) {
         double d = this.p[this.b1Start + i];
         int i2 = this.w1Start + i * this.in;

         for (int i3 = 0; i3 < this.in; i3++) {
            d += this.p[i2 + i3] * ds[i3];
         }

         es[i] = Math.tanh(d);
      }

      for (int i4 = 0; i4 < this.h2; i4++) {
         double d2 = this.p[this.b2Start + i4];
         int i6 = this.w2Start + i4 * this.h1;

         for (int i8 = 0; i8 < this.h1; i8++) {
            d2 += this.p[i6 + i8] * es[i8];
         }

         fs[i4] = Math.tanh(d2);
      }

      for (int i5 = 0; i5 < this.out; i5++) {
         double d3 = this.p[this.b3Start + i5];
         int i7 = this.w3Start + i5 * this.h2;

         for (int i9 = 0; i9 < this.h2; i9++) {
            d3 += this.p[i7 + i9] * fs[i9];
         }

         gs[i5] = d3;
      }
   }

   public void backward(double[] ds, double[] es, double[] fs, double[] gs, double[] hs, double[] is, double[] js, double[] ks) {
      for (int i = 0; i < this.h2; i++) {
         ks[i] = 0.0;
      }

      for (int i4 = 0; i4 < this.out; i4++) {
         double d = gs[i4];
         if (d != 0.0) {
            hs[this.b3Start + i4] = hs[this.b3Start + i4] + d;
            int i2 = this.w3Start + i4 * this.h2;

            for (int i3 = 0; i3 < this.h2; i3++) {
               hs[i2 + i3] = hs[i2 + i3] + d * fs[i3];
               ks[i3] += d * this.p[i2 + i3];
            }
         }
      }

      for (int i5 = 0; i5 < this.h1; i5++) {
         js[i5] = 0.0;
      }

      for (int i6 = 0; i6 < this.h2; i6++) {
         double d2 = ks[i6] * (1.0 - fs[i6] * fs[i6]);
         hs[this.b2Start + i6] = hs[this.b2Start + i6] + d2;
         int i9 = this.w2Start + i6 * this.h1;

         for (int i11 = 0; i11 < this.h1; i11++) {
            hs[i9 + i11] = hs[i9 + i11] + d2 * es[i11];
            js[i11] += d2 * this.p[i9 + i11];
         }
      }

      if (is != null) {
         for (int i7 = 0; i7 < this.in; i7++) {
            is[i7] = 0.0;
         }
      }

      for (int i8 = 0; i8 < this.h1; i8++) {
         double d3 = js[i8] * (1.0 - es[i8] * es[i8]);
         hs[this.b1Start + i8] = hs[this.b1Start + i8] + d3;
         int i10 = this.w1Start + i8 * this.in;

         for (int i12 = 0; i12 < this.in; i12++) {
            hs[i10 + i12] = hs[i10 + i12] + d3 * ds[i12];
            if (is != null) {
               is[i12] += d3 * this.p[i10 + i12];
            }
         }
      }
   }

   public void write(DataOutputStream dataOutputStream) throws IOException {
      dataOutputStream.writeInt(this.in);
      dataOutputStream.writeInt(this.h1);
      dataOutputStream.writeInt(this.h2);
      dataOutputStream.writeInt(this.out);

      for (double d : this.p) {
         dataOutputStream.writeFloat((float)d);
      }
   }

   public static NeuralNet read(DataInputStream dataInputStream) throws IOException {
      int i = dataInputStream.readInt();
      int i2 = dataInputStream.readInt();
      int i3 = dataInputStream.readInt();
      int i4 = dataInputStream.readInt();
      if (i > 0 && i2 > 0 && i3 > 0 && i4 > 0 && i <= 256 && i2 <= 1024 && i3 <= 1024 && i4 <= 64) {
         NeuralNet tbx2 = new NeuralNet(i, i2, i3, i4);

         for (int i5 = 0; i5 < tbx2.p.length; i5++) {
            tbx2.p[i5] = dataInputStream.readFloat();
         }

         return tbx2;
      } else {
         throw new IOException("bad network shape");
      }
   }
}
