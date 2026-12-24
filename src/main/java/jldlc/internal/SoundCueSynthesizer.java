package jldlc.internal;

import java.util.List;
import java.util.Random;

public final class SoundCueSynthesizer {
   static final int RATE = 44100;
   static final List<String> CUES = List.of(
      "Ping",
      "Danger",
      "Lock",
      "Unping",
      "Invite",
      "Join"
   );

   private SoundCueSynthesizer() {
   }

   static float[] cue(String string) {
      return switch (string) {
         case "Ping" -> pingCue();
         case "Danger" -> dangerCue();
         case "Lock" -> lockCue();
         case "Unping" -> unpingCue();
         case "Invite" -> inviteCue();
         case "Join" -> joinCue();
         default -> null;
      };
   }

   private static float[] pingCue() {
      float[] fs = newBuffer(0.7);
      addFilteredNoise(fs, 0.0, 5400.0, 2.2, 0.22, 2.0E-4, 0.0018, 61L);
      addTone(fs, 0.0, 2349.32, 0.12, 4.0E-4, 0.012, 0.0);
      toneStack(fs, 0.004, 1174.66, 0.62, 0.11);
      toneStack(fs, 0.062, 1760.0, 0.95, 0.2);
      addTone(fs, 0.062, 3520.0, 0.05, 0.002, 0.08, 0.6);
      return normalize(addReverb(fs, 0.2, 0.7), 0.5);
   }

   private static float[] dangerCue() {
      float[] fs = newBuffer(0.8);
      double[] ds = new double[]{1396.91, 1046.5, 1396.91};

      for (int i = 0; i < ds.length; i++) {
         double d = i * 0.092;
         addVibratoTone(fs, d, ds[i], 2.0, 1.3, 0.75, 0.0015, 0.052 + 0.02 * i);
         addTone(fs, d, ds[i] * 0.5, 0.18, 0.002, 0.04, 0.0);
         addFilteredNoise(fs, d, 4200.0, 2.0, 0.12, 2.0E-4, 0.0015, 71 + i);
      }

      addSweep(fs, 0.0, 210.0, 95.0, 0.035, 0.42, 0.0015, 0.06, 0.0);
      return normalize(addReverb(fs, 0.16, 0.55), 0.55);
   }

   private static float[] lockCue() {
      float[] fs = newBuffer(0.6);
      addSweep(fs, 0.0, 640.0, 1900.0, 0.018, 0.5, 0.0012, 0.045, 0.12);
      crackle(fs, 0.058, 4300.0, 6600.0, 0.55, 0.0012, 81L);
      toneStack(fs, 0.058, 1567.98, 0.75, 0.15);
      addTone(fs, 0.058, 3135.96, 0.08, 0.001, 0.05, 0.3);
      return normalize(addReverb(fs, 0.15, 0.5), 0.5);
   }

   private static float[] unpingCue() {
      float[] fs = newBuffer(0.3);
      addSweep(fs, 0.0, 1320.0, 640.0, 0.028, 0.7, 0.0015, 0.045, 0.08);
      addFilteredNoise(fs, 0.0, 3000.0, 2.0, 0.12, 2.0E-4, 0.002, 91L);
      return normalize(addReverb(fs, 0.1, 0.3), 0.42);
   }

   private static float[] inviteCue() {
      float[] fs = newBuffer(1.0);
      double[] ds = new double[]{1046.5, 1318.51, 1567.98};

      for (int i = 0; i < ds.length; i++) {
         double d = i * 0.085;
         toneStack(fs, d, ds[i], 0.7 + 0.1 * i, 0.24);
         bellHit(fs, d, ds[i] * 0.5, 0.3, 0.1);
      }

      return normalize(addReverb(fs, 0.22, 0.8), 0.5);
   }

   private static float[] joinCue() {
      float[] fs = newBuffer(0.8);
      toneStack(fs, 0.0, 1046.5, 0.7, 0.16);
      toneStack(fs, 0.075, 1567.98, 0.9, 0.24);
      addNoiseSweep(fs, 0.0, 0.12, 2600.0, 4400.0, 2.0, 0.04, 0.03, 97L);
      return normalize(addReverb(fs, 0.2, 0.7), 0.48);
   }

   private static void bellHit(float[] fs, double d, double e, double f, double g) {
      addTone(fs, d, e, f, 0.0015, g, 0.0);
      addTone(fs, d, e * 3.93, f * 0.22, 0.001, 0.028, 0.6);
      addTone(fs, d, e * 9.2, f * 0.05, 6.0E-4, 0.008, 1.2);
      addFilteredNoise(fs, d, e * 2.0, 1.5, f * 0.4, 6.0E-4, 0.002, (long)e);
   }

   private static void toneStack(float[] fs, double d, double e, double f, double g) {
      addTone(fs, d, e, f * 0.8, 0.006, g, 0.0);
      addTone(fs, d, e * 1.0017, f * 0.2, 0.006, g * 1.2, 1.1);
      addTone(fs, d, e * 2.0, f * 0.14, 0.004, g * 0.35, 0.4);
      addTone(fs, d, e * 3.0, f * 0.04, 0.003, g * 0.15, 2.2);
   }

   private static void vrf(float[] fs, double d, double e, double f, long l) {
      addFilteredNoise(fs, d, e, 6.0, f, 3.0E-4, 0.018, l);
      addTone(fs, d, e, f * 0.35, 5.0E-4, 0.03, 0.0);
      addTone(fs, d, e * 2.76, f * 0.08, 4.0E-4, 0.01, 0.7);
      addTone(fs, d, e * 0.5, f * 0.1, 0.001, 0.02, 0.3);
   }

   private static void crackle(float[] fs, double d, double e, double f, double g, double h, long l) {
      addFilteredNoise(fs, d, e, 4.0, g, 1.0E-4, h, l);
      addFilteredNoise(fs, d, f, 5.0, g * 0.6, 1.0E-4, h * 0.7, l + 1L);
      addTone(fs, d, e, g * 0.25, 2.0E-4, h * 1.5, 0.0);
   }

   private static float[] newBuffer(double d) {
      return new float[(int)Math.ceil(d * 44100.0)];
   }

   private static double attackEnv(double d, double e) {
      return !(e <= 0.0) && !(d >= e) ? 0.5 - 0.5 * Math.cos(Math.PI * d / e) : 1.0;
   }

   private static void addTone(float[] fs, double d, double e, double f, double g, double h, double i) {
      if (!(e >= 19845.0)) {
         int i2 = (int)(d * 44100.0);
         int i3 = Math.min(fs.length, i2 + (int)((g + h * 9.0) * 44100.0));
         double d2 = (Math.PI * 2) * e / 44100.0;

         for (int i4 = i2; i4 < i3; i4++) {
            double d3 = (i4 - i2) / 44100.0;
            fs[i4] += (float)(f * attackEnv(d3, g) * Math.exp(-d3 / h) * Math.sin(d2 * (i4 - i2) + i));
         }
      }
   }

   private static void addVibratoTone(float[] fs, double d, double e, double f, double g, double h, double i, double j) {
      int i2 = (int)(d * 44100.0);
      int i3 = Math.min(fs.length, i2 + (int)((i + j * 9.0) * 44100.0));
      double d2 = (Math.PI * 2) * e / 44100.0;
      double d3 = d2 * f;

      for (int i4 = i2; i4 < i3; i4++) {
         double d4 = (i4 - i2) / 44100.0;
         double d5 = attackEnv(d4, i) * Math.exp(-d4 / j);
         double d6 = g * Math.exp(-d4 / (j * 0.35)) * Math.sin(d3 * (i4 - i2));
         fs[i4] += (float)(h * d5 * Math.sin(d2 * (i4 - i2) + d6));
      }
   }

   private static void addSweep(float[] fs, double d, double e, double f, double g, double h, double i, double j, double k) {
      int i2 = (int)(d * 44100.0);
      int i3 = Math.min(fs.length, i2 + (int)((i + j * 9.0) * 44100.0));
      double d2 = 0.0;

      for (int i4 = i2; i4 < i3; i4++) {
         double d3 = (i4 - i2) / 44100.0;
         double d4 = f + (e - f) * Math.exp(-d3 / g);
         d2 += (Math.PI * 2) * d4 / 44100.0;
         double d5 = attackEnv(d3, i) * Math.exp(-d3 / j);
         fs[i4] += (float)(h * d5 * (Math.sin(d2) + k * Math.sin(2.0 * d2)));
      }
   }

   private static void addNoiseSweep(float[] fs, double d, double e, double f, double g, double h, double i, double j, long l) {
      Random random = new Random(l);
      int i2 = (int)(d * 44100.0);
      int i3 = Math.min(fs.length - i2, (int)((e + j) * 44100.0));
      double d2 = 0.0;
      double d3 = 0.0;
      double d4 = 0.0;
      double d5 = 0.0;

      for (int i4 = 0; i4 < i3; i4++) {
         double d6 = i4 / 44100.0;
         double d7 = Math.min(1.0, d6 / e);
         double d8 = f * Math.pow(g / f, d7);
         double d9 = (Math.PI * 2) * d8 / 44100.0;
         double d10 = Math.sin(d9) / (2.0 * h);
         double d11 = 1.0 + d10;
         double d12 = d10 / d11;
         double d13 = -2.0 * Math.cos(d9) / d11;
         double d14 = (1.0 - d10) / d11;
         double d15 = Math.sin(Math.PI * Math.min(1.0, d6 / (e + j)));
         double d16 = (random.nextDouble() * 2.0 - 1.0) * d15 * d15;
         double d17 = d12 * d16 - d12 * d3 - d13 * d4 - d14 * d5;
         d3 = d2;
         d2 = d16;
         d5 = d4;
         d4 = d17;
         fs[i2 + i4] = fs[i2 + i4] + (float)(i * d17);
      }
   }

   private static void addFilteredNoise(float[] fs, double d, double e, double f, double g, double h, double i, long l) {
      if (!(e >= 19845.0)) {
         Random random = new Random(l);
         double d2 = (Math.PI * 2) * e / 44100.0;
         double d3 = Math.sin(d2) / (2.0 * f);
         double d4 = 1.0 + d3;
         double d5 = d3 / d4;
         double d6 = -2.0 * Math.cos(d2) / d4;
         double d7 = (1.0 - d3) / d4;
         double d8 = 0.0;
         double d9 = 0.0;
         double d10 = 0.0;
         double d11 = 0.0;
         int i2 = (int)(d * 44100.0);
         int i3 = Math.min(fs.length, i2 + (int)((h + i * 8.0) * 44100.0) + 176);

         for (int i4 = i2; i4 < i3; i4++) {
            double d12 = (i4 - i2) / 44100.0;
            double d13 = (random.nextDouble() * 2.0 - 1.0) * attackEnv(d12, h) * Math.exp(-d12 / i);
            double d14 = d5 * d13 - d5 * d9 - d6 * d10 - d7 * d11;
            d9 = d8;
            d8 = d13;
            d11 = d10;
            d10 = d14;
            fs[i4] += (float)(g * d14);
         }
      }
   }

   private static void vro(float[] fs, double d) {
      double d2 = (Math.PI * 2) * d / 44100.0;
      double d3 = Math.sin(d2) / 1.4142;
      double d4 = Math.cos(d2);
      double d5 = 1.0 + d3;
      double d6 = (1.0 - d4) / 2.0 / d5;
      double d7 = (1.0 - d4) / d5;
      double d8 = -2.0 * d4 / d5;
      double d9 = (1.0 - d3) / d5;
      double d10 = 0.0;
      double d11 = 0.0;
      double d12 = 0.0;
      double d13 = 0.0;

      for (int i = 0; i < fs.length; i++) {
         double d14 = fs[i];
         double d15 = d6 * d14 + d7 * d10 + d6 * d11 - d8 * d12 - d9 * d13;
         d11 = d10;
         d10 = d14;
         d13 = d12;
         d12 = d15;
         fs[i] = (float)d15;
      }
   }

   private static float[] addReverb(float[] fs, double d, double e) {
      fadeOutTail(fs, 0.06);
      float[] fs2 = new float[fs.length + (int)(e * 0.8 * 44100.0)];
      double[] ds = new double[fs2.length];
      double[] ds2 = new double[]{29.7, 37.1, 41.1, 43.7};

      for (double d2 : ds2) {
         int i = (int)(d2 * 44100.0 / 1000.0);
         double d3 = Math.pow(10.0, -3.0 * i / (e * 44100.0));
         float[] fs3 = new float[i];
         double d4 = 0.0;
         int i3 = 0;

         for (int i4 = 0; i3 < fs2.length; i4 = (i4 + 1) % i) {
            double d5 = i3 < fs.length ? fs[i3] : 0.0;
            double d6 = fs3[i4];
            d4 = d6 * 0.65 + d4 * 0.35;
            fs3[i4] = (float)(d5 + d4 * d3);
            ds[i3] += d6 * 0.25;
            i3++;
         }
      }

      for (double d7 : new double[]{5.0, 1.7}) {
         int i6 = (int)(d7 * 44100.0 / 1000.0);
         double[] ds3 = new double[i6];
         int i2 = 0;

         for (int i7 = 0; i2 < fs2.length; i7 = (i7 + 1) % i6) {
            double d8 = ds3[i7];
            double d9 = ds[i2] + 0.7 * d8;
            ds[i2] = d8 - 0.7 * d9;
            ds3[i7] = d9;
            i2++;
         }
      }

      for (int i5 = 0; i5 < fs2.length; i5++) {
         fs2[i5] = (float)((i5 < fs.length ? fs[i5] : 0.0) + d * ds[i5]);
      }

      fadeOutTail(fs2, 0.03);
      return fs2;
   }

   private static void fadeOutTail(float[] fs, double d) {
      int i = Math.min(fs.length, (int)(d * 44100.0));

      for (int i2 = 0; i2 < i; i2++) {
         fs[fs.length - 1 - i2] = fs[fs.length - 1 - i2] * (float)((double)i2 / i);
      }
   }

   private static float[] normalize(float[] fs, double d) {
      float f = 0.0F;

      for (float f2 : fs) {
         f = Math.max(f, Math.abs(f2));
      }

      if (f > 0.0F) {
         float f3 = (float)(d / f);

         for (int i = 0; i < fs.length; i++) {
            fs[i] *= f3;
         }
      }

      return fs;
   }
}
