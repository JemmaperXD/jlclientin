package jldlc.internal;

import jldlc.net.CloudStore;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.entity.Entity;

public final class HitPredictionNet {
   static final int IN = 15;
   static final int OUT = 8;
   static final int READY = 400;
   private static final int kuh = 32;
   private static final int kui = 16;
   private static final int kuj = 20000;
   private static final int kuk = 16;
   private static final int kul = 6;
   private static final int kum = 64;
   private static final double kun = 0.001;
   private static final double kuo = 0.9;
   private static final double kup = 0.999;
   private static final double kuq = 1.0E-8;
   private static final int kur = 2000;
   private static final int MAGIC = 1177700436;
   private NeuralNet net;
   private double[] adamM;
   private double[] adamV;
   private long adamSteps;
   private long samples;
   private double accuracyEma = 0.5;
   private double hitRateEma = 0.5;
   private int saveCounter;
   private boolean loaded;
   private final float[] features = new float[300000];
   private final byte[] labels = new byte[20000];
   private final byte[] masks = new byte[20000];
   private int count;
   private int cursor;
   private final ArrayDeque<HitObservation> pending = new ArrayDeque<>();
   private final double[] hidden1 = new double[32];
   private final double[] hidden2 = new double[16];
   private final double[] output = new double[8];
   private final double[] outGrad = new double[8];
   private final double[] hidden1Grad = new double[32];
   private final double[] hidden2Grad = new double[16];
   private final double[] input = new double[15];
   private double[] weightGrad;
   private static final String STORE_KEY = "hitnet";

   HitPredictionNet() {
   }

   boolean ready() {
      this.ensureLoaded();
      return this.samples >= 400L;
   }

   long seen() {
      this.ensureLoaded();
      return this.samples;
   }

   double accuracy() {
      return this.accuracyEma;
   }

   double hitRate() {
      return this.hitRateEma;
   }

   void predict(double[] ds, double[] es) {
      this.ensureLoaded();
      this.net.forward(ds, this.hidden1, this.hidden2, this.output);

      for (int i = 0; i < 8; i++) {
         es[i] = sigmoid(this.output[i]);
      }
   }

   void observe(int i, Entity arg, double[] ds, double[] es) {
      this.ensureLoaded();
      this.pending.addLast(new HitObservation(i, arg, (double[])ds.clone(), (double[])es.clone()));
   }

   void censor(int i) {
      for (HitObservation kud2 : this.pending) {
         kud2.censorFrom = Math.min(kud2.censorFrom, i);
      }
   }

   void label(int i, Entity arg) {
      Iterator iter = this.pending.iterator();

      while (iter.hasNext()) {
         HitObservation kud2 = (HitObservation)iter.next();
         int i2 = i - kud2.tick;
         if (i2 >= 1) {
            if (i < kud2.censorFrom && i2 <= 8) {
               kud2.mask |= 1 << i2 - 1;
               if (arg == kud2.target) {
                  kud2.labels |= 1 << i2 - 1;
               }
            }

            if (i2 >= 8 || i >= kud2.censorFrom) {
               iter.remove();
               this.record(kud2);
            }
         }
      }
   }

   private void record(HitObservation arg) {
      if (arg.mask != 0) {
         int i = 0;
         int i2 = 0;
         int i3 = 0;

         for (int i4 = 0; i4 < 8; i4++) {
            if ((arg.mask & 1 << i4) != 0) {
               boolean flag = (arg.labels & 1 << i4) != 0;
               if (flag == arg.p[i4] >= 0.5) {
                  i++;
               }

               if (flag) {
                  i3++;
               }

               i2++;
            }
         }

         this.accuracyEma = this.accuracyEma + 0.01 * ((double)i / i2 - this.accuracyEma);
         this.hitRateEma = this.hitRateEma + 0.01 * ((double)i3 / i2 - this.hitRateEma);
         int i5 = this.cursor;

         for (int i6 = 0; i6 < 15; i6++) {
            this.features[i5 * 15 + i6] = (float)arg.x[i6];
         }

         this.labels[i5] = (byte)arg.labels;
         this.masks[i5] = (byte)arg.mask;
         this.cursor = (this.cursor + 1) % 20000;
         this.count = Math.min(20000, this.count + 1);
         this.samples++;
      }
   }

   void train() {
      this.ensureLoaded();
      if (this.count >= 64) {
         ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();

         for (int i = 0; i < 6; i++) {
            Arrays.fill(this.weightGrad, 0.0);

            for (int i2 = 0; i2 < 16; i2++) {
               int i3 = threadLocalRandom.nextInt(this.count);

               for (int i4 = 0; i4 < 15; i4++) {
                  this.input[i4] = this.features[i3 * 15 + i4];
               }

               this.net.forward(this.input, this.hidden1, this.hidden2, this.output);
               byte b2 = this.labels[i3];
               byte b = this.masks[i3];

               for (int i5 = 0; i5 < 8; i5++) {
                  if ((b & 1 << i5) == 0) {
                     this.outGrad[i5] = 0.0;
                  } else {
                     double d = (b2 & 1 << i5) != 0 ? 1.0 : 0.0;
                     this.outGrad[i5] = (sigmoid(this.output[i5]) - d) / 16.0;
                  }
               }

               this.net.backward(this.input, this.hidden1, this.hidden2, this.outGrad, this.weightGrad, null, this.hidden1Grad, this.hidden2Grad);
            }

            this.adamStep();
         }

         if (++this.saveCounter >= 2000) {
            this.saveCounter = 0;
            this.save();
         }
      }
   }

   private void adamStep() {
      this.adamSteps++;
      double d = 1.0 - Math.pow(0.9, this.adamSteps);
      double d2 = 1.0 - Math.pow(0.999, this.adamSteps);
      double[] ds = this.net.p;

      for (int i = 0; i < ds.length; i++) {
         this.adamM[i] = 0.9 * this.adamM[i] + 0.09999999999999998 * this.weightGrad[i];
         this.adamV[i] = 0.999 * this.adamV[i] + 0.0010000000000000009 * this.weightGrad[i] * this.weightGrad[i];
         ds[i] -= 0.001 * (this.adamM[i] / d) / (Math.sqrt(this.adamV[i] / d2) + 1.0E-8);
      }
   }

   void reset() {
      this.ensureLoaded();
      this.freshNet();
      this.count = 0;
      this.cursor = 0;
      this.pending.clear();
      this.save();
   }

   void save() {
      if (this.net != null) {
         try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            DataOutputStream dataOutputStream = new DataOutputStream(byteArrayOutputStream);
            dataOutputStream.writeInt(1177700436);
            dataOutputStream.writeLong(this.samples);
            dataOutputStream.writeDouble(this.accuracyEma);
            dataOutputStream.writeDouble(this.hitRateEma);
            this.net.write(dataOutputStream);
            dataOutputStream.flush();
            byte[] bs = byteArrayOutputStream.toByteArray();
            AsyncFileWriter.later("TriggerBot network", () -> CloudStore.putBytes("hitnet", bs));
         } catch (Exception exception) {
            System.out.println("can't save the TriggerBot network: " + exception);
         }
      }
   }

   private void ensureLoaded() {
      if (!this.loaded) {
         this.loaded = true;

         try {
            byte[] bs = CloudStore.getBytes("hitnet");
            if (bs != null && bs.length > 0) {
               DataInputStream dataInputStream = new DataInputStream(new ByteArrayInputStream(bs));
               if (dataInputStream.readInt() == 1177700436) {
                  long l = dataInputStream.readLong();
                  double d = dataInputStream.readDouble();
                  double d2 = dataInputStream.readDouble();
                  NeuralNet tbx2 = NeuralNet.read(dataInputStream);
                  if (tbx2.in == 15 && tbx2.h1 == 32 && tbx2.h2 == 16 && tbx2.out == 8) {
                     this.installNet(tbx2);
                     this.samples = l;
                     this.accuracyEma = d;
                     this.hitRateEma = d2;
                     return;
                  }
               }
            }
         } catch (Exception exception) {
            System.out.println("can't read the TriggerBot network: " + exception);
         }

         this.freshNet();
      }
   }

   private void freshNet() {
      NeuralNet tbx2 = new NeuralNet(15, 32, 16, 8);
      tbx2.init(new Random(), new double[8]);
      this.installNet(tbx2);
      this.samples = 0L;
      this.accuracyEma = 0.5;
      this.hitRateEma = 0.5;
      this.adamSteps = 0L;
   }

   private void installNet(NeuralNet arg) {
      this.net = arg;
      this.adamM = new double[arg.size()];
      this.adamV = new double[arg.size()];
      this.weightGrad = new double[arg.size()];
      this.adamSteps = 0L;
   }

   private static double sigmoid(double d) {
      return 1.0 / (1.0 + Math.exp(-d));
   }
}
