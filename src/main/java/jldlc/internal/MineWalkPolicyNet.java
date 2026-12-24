package jldlc.internal;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

public final class MineWalkPolicyNet {
   public static final int SECTORS = 8;
   public static final int PER = 7;
   public static final int GLOBAL = 15;
   public static final int N = 71;
   public static final int MOVES = 9;
   public static final int OUT = 11;
   public static final int HIDDEN = 48;
   public static final int NONE = 0;
   public static final int F = 1;
   public static final int FL = 2;
   public static final int FR = 3;
   public static final int L = 4;
   public static final int R = 5;
   public static final int B = 6;
   public static final int BL = 7;
   public static final int BR = 8;
   public static final int[] MIRROR = new int[]{0, 1, 3, 2, 5, 4, 6, 8, 7};
   public static final int[] FWD = new int[]{0, 1, 1, 1, 0, 0, -1, -1, -1};
   public static final int[] LEFT = new int[]{0, 0, 1, -1, 1, -1, 0, 1, -1};
   public final NeuralNet net;
   public final double[] mu = new double[71];
   public final double[] sd = new double[71];

   public MineWalkPolicyNet(NeuralNet arg) {
      this.net = arg;
      Arrays.fill(this.sd, 1.0);
   }

   public static int move(int i) {
      boolean flag = (i & 1) != 0 && (i & 2) == 0;
      boolean flag2 = (i & 2) != 0 && (i & 1) == 0;
      boolean flag3 = (i & 4) != 0 && (i & 8) == 0;
      boolean flag4 = (i & 8) != 0 && (i & 4) == 0;
      if (flag) {
         return flag3 ? 2 : (flag4 ? 3 : 1);
      } else if (flag2) {
         return flag3 ? 7 : (flag4 ? 8 : 6);
      } else {
         return flag3 ? 4 : (flag4 ? 5 : 0);
      }
   }

   public static void features(BlockGridSnapshot arg, MinePlayerContext arg2, double[] ds, int i) {
      double d = Math.toRadians(arg2.yaw);
      double d2 = -Math.sin(d);
      double d3 = Math.cos(d);
      double d4 = Math.cos(d);
      double d5 = Math.sin(d);
      int i2 = (int)Math.floor(arg2.px);
      int i3 = (int)Math.floor(arg2.pz);
      int i4 = arg2.feetY;
      Arrays.fill(ds, i, i + 71, 0.0);

      for (int i5 = 0; i5 < 8; i5++) {
         double d6 = Math.toRadians(45.0 * i5);
         double d8 = Math.cos(d6) * d2 + Math.sin(d6) * d4;
         double d10 = Math.cos(d6) * d3 + Math.sin(d6) * d5;
         int i6 = i2 + (Math.abs(d8) > 0.38 ? (d8 > 0.0 ? 1 : -1) : 0);
         int i7 = i3 + (Math.abs(d10) > 0.38 ? (d10 > 0.0 ? 1 : -1) : 0);
         byte b = arg.at(i6, i4 - 1, i7);
         byte b2 = arg.at(i6, i4, i7);
         byte b3 = arg.at(i6, i4 + 1, i7);
         byte b4 = arg.at(i6, i4 + 2, i7);
         int i8 = i + i5 * 7;
         ds[i8] = MineBlockCodes.open(b2) && MineBlockCodes.open(b3) && !MineBlockCodes.open(b) ? 1.0 : 0.0;
         ds[i8 + 1] = MineBlockCodes.open(b2) && MineBlockCodes.open(b3) && MineBlockCodes.open(b) ? 1.0 : 0.0;
         ds[i8 + 2] = !MineBlockCodes.minable(b2) && !MineBlockCodes.minable(b3) ? 0.0 : 1.0;
         ds[i8 + 3] = (MineBlockCodes.open(b2) || MineBlockCodes.minable(b2)) && (MineBlockCodes.open(b3) || MineBlockCodes.minable(b3)) ? 0.0 : 1.0;
         ds[i8 + 4] = !MineBlockCodes.open(b2) && MineBlockCodes.open(b3) && MineBlockCodes.open(b4) ? 1.0 : 0.0;
      }

      for (int i10 = i2 - 5; i10 <= i2 + 5; i10++) {
         for (int i12 = i3 - 5; i12 <= i3 + 5; i12++) {
            double d7 = i10 + 0.5 - arg2.px;
            double d9 = i12 + 0.5 - arg2.pz;
            double d11 = Math.hypot(d7, d9);
            if (!(d11 < 0.5) && !(d11 > 5.5)) {
               double d20 = Math.toDegrees(Math.atan2(d7 * d4 + d9 * d5, d7 * d2 + d9 * d3));
               int i15 = ((int)Math.round(d20 / 45.0) % 8 + 8) % 8;
               int i16 = i + i15 * 7;

               for (int i17 = i4 - 2; i17 <= i4 + 4; i17++) {
                  byte b5 = arg.at(i10, i17, i12);
                  if (MineBlockCodes.minable(b5)) {
                     if (d11 <= 4.5 && i17 >= i4 - 1 && i17 <= i4 + 3) {
                        ds[i16 + 5] = ds[i16 + 5] + 0.05;
                     }

                     if (MineBlockCodes.target(b5)) {
                        ds[i16 + 6] = ds[i16 + 6] + 0.3333333333333333;
                     }
                  }
               }
            }
         }
      }

      int i11 = i + 56;
      ds[i11] = (arg2.vx * d2 + arg2.vz * d3) * 4.0;
      ds[i11 + 1] = (arg2.vx * d4 + arg2.vz * d5) * 4.0;
      ds[i11 + 2] = arg2.vy * 2.0;
      ds[i11 + 3] = arg2.ground ? 1.0 : 0.0;
      ds[i11 + 4] = arg2.pitch / 90.0;
      if (arg2.hasTarget) {
         double d14 = arg2.tx + 0.5 - arg2.px;
         double d16 = arg2.tz + 0.5 - arg2.pz;
         ds[i11 + 5] = 1.0;
         ds[i11 + 6] = (d14 * d2 + d16 * d3) / 4.0;
         ds[i11 + 7] = (d14 * d4 + d16 * d5) / 4.0;
         ds[i11 + 8] = (arg2.ty - i4) / 3.0;
         double d18 = Math.toRadians(arg2.pitch);
         double d21 = arg2.ty + 0.5 - arg2.eyeY;
         double d24 = Math.sqrt(d14 * d14 + d21 * d21 + d16 * d16);
         if (d24 > 1.0E-6) {
            double d13 = (d14 * d2 * Math.cos(d18) - d21 * Math.sin(d18) + d16 * d3 * Math.cos(d18)) / d24;
            ds[i11 + 9] = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, d13)))) / 90.0;
         }
      }

      int[] is = new int[2];
      NearbyBlockCounter.reach(arg, arg2.px, arg2.eyeY, arg2.pz, is);
      ds[i11 + 10] = is[0] / 40.0;
      ds[i11 + 11] = is[1] / 4.0;
      if (is[0] == 0) {
         double d15 = Double.MAX_VALUE;
         double d17 = 0.0;
         double d19 = 0.0;

         for (int i13 = i2 - 7 + 1; i13 <= i2 + 7 - 1; i13++) {
            for (int i14 = i3 - 7 + 1; i14 <= i3 + 7 - 1; i14++) {
               double d22 = i13 + 0.5 - arg2.px;
               double d23 = i14 + 0.5 - arg2.pz;
               double d12 = Math.hypot(d22, d23);
               if (!(d12 >= d15)) {
                  for (int i9 = i4; i9 <= i4 + 3; i9++) {
                     if (MineBlockCodes.minable(arg.at(i13, i9, i14))) {
                        d15 = d12;
                        d17 = d22;
                        d19 = d23;
                        break;
                     }
                  }
               }
            }
         }

         if (d15 < Double.MAX_VALUE && d15 > 1.0E-6) {
            ds[i11 + 12] = (d17 * d2 + d19 * d3) / d15;
            ds[i11 + 13] = (d17 * d4 + d19 * d5) / d15;
            ds[i11 + 14] = d15 / 8.0;
         }
      }
   }

   public static void mirror(double[] ds, int i, double[] es, int j) {
      for (int i2 = 0; i2 < 8; i2++) {
         int i3 = (8 - i2) % 8;
         System.arraycopy(ds, i + i2 * 7, es, j + i3 * 7, 7);
      }

      byte b = 56;
      System.arraycopy(ds, i + b, es, j + b, 15);
      es[j + b + 1] = -ds[i + b + 1];
      es[j + b + 7] = -ds[i + b + 7];
      es[j + b + 13] = -ds[i + b + 13];
   }

   public void normalize(double[] ds, int i, double[] es) {
      for (int i2 = 0; i2 < 71; i2++) {
         es[i2] = Math.max(-8.0, Math.min(8.0, (ds[i + i2] - this.mu[i2]) / this.sd[i2]));
      }
   }

   public void decide(double[] ds, double[] es) {
      double[] ds2 = new double[71];
      this.normalize(ds, 0, ds2);
      double[] ds3 = new double[this.net.h1];
      double[] ds4 = new double[this.net.h2];
      double[] ds5 = new double[11];
      this.net.forward(ds2, ds3, ds4, ds5);
      double d = Double.NEGATIVE_INFINITY;

      for (int i = 0; i < 9; i++) {
         d = Math.max(d, ds5[i]);
      }

      double d2 = 0.0;

      for (int i2 = 0; i2 < 9; i2++) {
         es[i2] = Math.exp(ds5[i2] - d);
         d2 += es[i2];
      }

      for (int i3 = 0; i3 < 9; i3++) {
         es[i3] /= d2;
      }

      es[9] = 1.0 / (1.0 + Math.exp(-ds5[9]));
      es[10] = 1.0 / (1.0 + Math.exp(-ds5[10]));
   }

   public void write(DataOutputStream dataOutputStream) throws IOException {
      dataOutputStream.writeInt(71);

      for (int i = 0; i < 71; i++) {
         dataOutputStream.writeFloat((float)this.mu[i]);
         dataOutputStream.writeFloat((float)this.sd[i]);
      }

      this.net.write(dataOutputStream);
   }

   public static MineWalkPolicyNet read(DataInputStream dataInputStream) throws IOException {
      int i = dataInputStream.readInt();
      if (i != 71) {
         throw new IOException("legs shape");
      } else {
         double[] ds = new double[71];
         double[] ds2 = new double[71];

         for (int i2 = 0; i2 < 71; i2++) {
            ds[i2] = dataInputStream.readFloat();
            ds2[i2] = dataInputStream.readFloat();
         }

         NeuralNet tbx2 = NeuralNet.read(dataInputStream);
         if (tbx2.in == 71 && tbx2.out == 11) {
            MineWalkPolicyNet trj2 = new MineWalkPolicyNet(tbx2);
            System.arraycopy(ds, 0, trj2.mu, 0, 71);
            System.arraycopy(ds2, 0, trj2.sd, 0, 71);
            return trj2;
         } else {
            throw new IOException("legs shape");
         }
      }
   }
}
