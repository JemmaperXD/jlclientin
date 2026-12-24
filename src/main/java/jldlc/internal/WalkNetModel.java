package jldlc.internal;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

public final class WalkNetModel {
   public static final int NONE = 0;
   public static final int F = 1;
   public static final int FL = 2;
   public static final int FR = 3;
   public static final int L = 4;
   public static final int R = 5;
   public static final int B = 6;
   public static final int BL = 7;
   public static final int BR = 8;
   public static final int MOVES = 9;
   public static final int[] MIRROR = new int[]{0, 1, 3, 2, 5, 4, 6, 8, 7};
   public static final int[] FWD = new int[]{0, 1, 1, 1, 0, 0, -1, -1, -1};
   public static final int[] LEFT = new int[]{0, 0, 1, -1, 1, -1, 0, 1, -1};
   public static final float[] YAW = symmetricBins(new float[]{0.3F, 0.7F, 1.2F, 1.9F, 2.8F, 4.0F, 5.5F, 7.5F, 10.0F, 13.0F, 17.0F, 22.0F, 29.0F, 38.0F, 52.0F});
   public static final float[] PITCH = symmetricBins(new float[]{0.3F, 0.7F, 1.3F, 2.2F, 3.5F, 5.5F, 9.0F});
   public static final int JUMP = 9;
   public static final int SPRINT = 10;
   public static final int YAW0 = 11;
   public static final int PITCH0 = 11 + YAW.length;
   public static final int OUT = PITCH0 + PITCH.length;
   public final NeuralNet net;
   public final double[] mu = new double[WalkFeatureEncoder.N];
   public final double[] sd = new double[WalkFeatureEncoder.N];
   private final double[] normalizedInput = new double[WalkFeatureEncoder.N];
   private double[] hidden1;
   private double[] hidden2;
   private final double[] outputs = new double[OUT];

   public WalkNetModel(NeuralNet arg) {
      this.net = arg;
      Arrays.fill(this.sd, 1.0);
      this.hidden1 = new double[arg.h1];
      this.hidden2 = new double[arg.h2];
   }

   private static float[] symmetricBins(float[] fs) {
      float[] fs2 = new float[fs.length * 2 + 1];
      int i = fs.length;

      for (int i2 = 0; i2 < fs.length; i2++) {
         fs2[i + 1 + i2] = fs[i2];
         fs2[i - 1 - i2] = -fs[i2];
      }

      return fs2;
   }

   public static int bin(float[] fs, double d) {
      int i = 0;
      double d2 = Double.MAX_VALUE;

      for (int i2 = 0; i2 < fs.length; i2++) {
         double d3 = Math.abs(fs[i2] - d);
         if (d3 < d2) {
            d2 = d3;
            i = i2;
         }
      }

      return i;
   }

   public static double lo(float[] fs, int i) {
      return i == 0 ? fs[0] - (fs[1] - fs[0]) * 0.5 : (fs[i - 1] + fs[i]) * 0.5;
   }

   public static double hi(float[] fs, int i) {
      int i2 = fs.length;
      return i == i2 - 1 ? fs[i2 - 1] + (fs[i2 - 1] - fs[i2 - 2]) * 0.5 : (fs[i] + fs[i + 1]) * 0.5;
   }

   public static double draw(float[] fs, int i, Random random) {
      double d = lo(fs, i);
      double d2 = hi(fs, i);
      return fs[i] == 0.0F ? (random.nextDouble() - 0.5) * (d2 - d) * 0.6 : d + (d2 - d) * random.nextDouble();
   }

   public void normalize(double[] ds, int i, double[] es) {
      for (int i2 = 0; i2 < WalkFeatureEncoder.N; i2++) {
         double d = (ds[i + i2] - this.mu[i2]) / this.sd[i2];
         es[i2] = d > 8.0 ? 8.0 : (d < -8.0 ? -8.0 : d);
      }
   }

   public double[] forward(double[] ds) {
      this.normalize(ds, 0, this.normalizedInput);
      this.net.forward(this.normalizedInput, this.hidden1, this.hidden2, this.outputs);
      return this.outputs;
   }

   public static void softmax(double[] ds, int i, int j, double d, double[] es) {
      double d2 = Double.NEGATIVE_INFINITY;

      for (int i2 = 0; i2 < j; i2++) {
         d2 = Math.max(d2, ds[i + i2]);
      }

      double d3 = 0.0;

      for (int i3 = 0; i3 < j; i3++) {
         es[i3] = Math.exp((ds[i + i3] - d2) / d);
         d3 += es[i3];
      }

      for (int i4 = 0; i4 < j; i4++) {
         es[i4] /= d3;
      }
   }

   public static int sample(double[] ds, int i, Random random) {
      double d = random.nextDouble();

      for (int i2 = 0; i2 < i; i2++) {
         d -= ds[i2];
         if (d <= 0.0) {
            return i2;
         }
      }

      return i - 1;
   }

   public static double pick(float[] fs, double[] ds, int i, double d, double e, double[] es, Random random) {
      softmax(ds, i, fs.length, d, es);
      int i2 = sample(es, fs.length, random);
      int i3 = Math.max(0, i2 - 1);
      int i4 = Math.min(fs.length - 1, i2 + 1);
      double d2 = 0.0;
      double d3 = 0.0;

      for (int i5 = i3; i5 <= i4; i5++) {
         d2 += es[i5];
         d3 += es[i5] * fs[i5];
      }

      double d4 = d2 > 0.0 ? d3 / d2 : fs[i2];
      return d4 + e * (draw(fs, i2, random) - d4);
   }

   public static double sigmoid(double d) {
      return 1.0 / (1.0 + Math.exp(-d));
   }

   public void write(DataOutputStream dataOutputStream) throws IOException {
      dataOutputStream.writeInt(WalkFeatureEncoder.N);
      dataOutputStream.writeInt(OUT);

      for (int i = 0; i < WalkFeatureEncoder.N; i++) {
         dataOutputStream.writeFloat((float)this.mu[i]);
         dataOutputStream.writeFloat((float)this.sd[i]);
      }

      this.net.write(dataOutputStream);
   }

   public static WalkNetModel read(DataInputStream dataInputStream) throws IOException {
      int i = dataInputStream.readInt();
      int i2 = dataInputStream.readInt();
      if (i == WalkFeatureEncoder.N && i2 == OUT) {
         double[] ds = new double[i];
         double[] ds2 = new double[i];

         for (int i3 = 0; i3 < i; i3++) {
            ds[i3] = dataInputStream.readFloat();
            ds2[i3] = dataInputStream.readFloat();
         }

         NeuralNet tbx2 = NeuralNet.read(dataInputStream);
         if (tbx2.in == i && tbx2.out == OUT) {
            WalkNetModel txv2 = new WalkNetModel(tbx2);
            System.arraycopy(ds, 0, txv2.mu, 0, i);
            System.arraycopy(ds2, 0, txv2.sd, 0, i);
            return txv2;
         } else {
            throw new IOException("walk shape");
         }
      } else {
         throw new IOException("old model version walk shape");
      }
   }

   public WalkNetModel copy() {
      WalkNetModel txv2 = new WalkNetModel(this.net.copy());
      System.arraycopy(this.mu, 0, txv2.mu, 0, this.mu.length);
      System.arraycopy(this.sd, 0, txv2.sd, 0, this.sd.length);
      return txv2;
   }
}
