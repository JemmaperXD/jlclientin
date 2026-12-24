package jldlc.internal;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class AimModel {
   public static final int MAGIC = 1177701965;
   public static final int VERSION = 4;
   public static final int KIND_AIM = 0;
   public static final int KIND_AURA = 1;
   public static final double[] EDGES = new double[]{0.5, 1.0, 2.0, 4.0, 8.0, 16.0, 32.0, 64.0};
   public static final int BINS = EDGES.length + 1;
   public NeuralNet[] nets = new NeuralNet[0];
   public int lag = 3;
   public float[] qIn = new float[0];
   public float[] qOut = new float[0];
   public float boost = 1.0F;
   public float boostFrom;
   public float boostTo;
   public int flicks;
   public int tracking;
   public final double[] mu = new double[32];
   public final double[] sd = new double[32];
   public boolean mirror;
   public final double[] speedCap = new double[BINS];
   public final double[] accelCap = new double[BINS];
   public float[] aimU = new float[0];
   public float[] aimV = new float[0];
   public float[] resX = new float[0];
   public float[] resY = new float[0];
   public byte[] resBin = new byte[0];
   public boolean[] resLink = new boolean[0];
   public int kind = 0;
   public float[] axes = new float[0];
   public float texX = 1.0F;
   public float texY = 1.0F;
   public float texCap = 0.35F;
   public float texFloor = 0.12F;
   public float turnCap;
   public float[] chainU = new float[0];
   public float[] chainV = new float[0];
   public int[] chainGap = new int[0];
   public int[] reactions = new int[0];
   public long created;
   public int hits;
   public int steps;
   public int epochs;
   public float unit;
   public double similarity;
   public double speedMatch;
   public double timeMatch;
   public double shapeMatch;
   public double overshootModel;
   public double overshootUser;
   public double userPeak;
   public double modelPeak;
   public double userEntry;
   public double modelEntry;
   private int[][] residualIndex;
   private static AimModel cachedProfile;
   private static boolean profileLoaded;
   private static AimModel cachedOldProfile;
   private static boolean oldProfileLoaded;

   public static synchronized AimModel profile1() {
      if (!profileLoaded) {
         profileLoaded = true;

         try (InputStream inputStream = AimModelBlob.open()) {
            cachedProfile = read(inputStream);
         } catch (Exception exception) {
            System.out.println("can't read the aim model: " + exception);
            cachedProfile = null;
         }
      }

      return cachedProfile;
   }

   public static synchronized AimModel profileOld() {
      if (!oldProfileLoaded) {
         oldProfileLoaded = true;

         try (InputStream inputStream = LegacyAimModelResource.open()) {
            cachedOldProfile = read(inputStream);
         } catch (Exception exception) {
            System.out.println("can't read the old aim model: " + exception);
            cachedOldProfile = null;
         }
      }

      return cachedOldProfile != null ? cachedOldProfile : profile1();
   }

   public static int bin(double d) {
      int i = 0;

      while (i < EDGES.length && d >= EDGES[i]) {
         i++;
      }

      return i;
   }

   public void raw(double[] ds, double[] es, NetScratchBuffers arg) {
      AimFeatureCodec.features(ds, this.mu, this.sd, arg.x);
      Arrays.fill(arg.sum, 0.0);

      for (NeuralNet tbx2 : this.nets) {
         arg.fit(tbx2);
         tbx2.forward(arg.x, arg.hidden1, arg.hidden2, arg.y);

         for (int i = 0; i < 4; i++) {
            arg.sum[i] = arg.sum[i] + arg.y[i];
         }
      }

      double d = this.nets.length == 0 ? 0.0 : 1.0 / this.nets.length;
      es[0] = ds[0] * arg.sum[0] * d + 2.0 * arg.sum[2] * d;
      es[1] = ds[1] * arg.sum[1] * d + 2.0 * arg.sum[3] * d;
   }

   public void predict(double[] ds, double[] es, NetScratchBuffers arg) {
      this.base(ds, es, arg);
      this.calibrate(es);
   }

   public void base(double[] ds, double[] es, NetScratchBuffers arg) {
      this.raw(ds, es, arg);
      if (this.mirror) {
         double d = es[0];
         double d2 = es[1];
         AimFeatureCodec.mirror(ds, arg.m);
         this.raw(arg.m, es, arg);
         es[0] = (d - es[0]) * 0.5;
         es[1] = (d2 + es[1]) * 0.5;
      }
   }

   public void calibrate(double[] ds) {
      int i = this.qIn.length;
      if (i >= 2) {
         double d = Math.hypot(ds[0], ds[1]);
         if (!(d <= this.qIn[0]) && !(d < 1.0E-6)) {
            double d2;
            if (d >= this.qIn[i - 1]) {
               d2 = d * this.qOut[i - 1] / Math.max(1.0E-6, (double)this.qIn[i - 1]);
            } else {
               int i2 = 1;

               while (i2 < i - 1 && this.qIn[i2] < d) {
                  i2++;
               }

               double d3 = this.qIn[i2 - 1];
               double d5 = this.qIn[i2];
               double d6 = d5 - d3 > 1.0E-9 ? (d - d3) / (d5 - d3) : 1.0;
               d2 = this.qOut[i2 - 1] + (this.qOut[i2] - this.qOut[i2 - 1]) * d6;
            }

            double d7 = Math.max(0.6, Math.min(2.0, d2 / d));
            if (this.boost != 1.0F && this.boostTo > this.boostFrom) {
               double d4 = Math.max(0.0, Math.min(1.0, (d - this.boostFrom) / (this.boostTo - this.boostFrom)));
               d7 *= 1.0 + (this.boost - 1.0) * d4 * d4 * (3.0 - 2.0 * d4);
            }

            ds[0] *= d7;
            ds[1] *= d7;
         }
      }
   }

   public double axisScore(int i) {
      return i < this.axes.length ? this.axes[i] : Double.NaN;
   }

   public boolean ownAim() {
      return this.chainU.length > 0;
   }

   public int reaction(Random random) {
      return this.reactions.length < 8 ? -1 : this.reactions[random.nextInt(this.reactions.length)];
   }

   public int[] residualsIn(int i) {
      if (this.residualIndex == null) {
         int[][] is = new int[BINS][];
         int[] is2 = new int[BINS];

         for (byte b : this.resBin) {
            is2[b]++;
         }

         for (int i4 = 0; i4 < BINS; i4++) {
            is[i4] = new int[is2[i4]];
            is2[i4] = 0;
         }

         int i5 = 0;

         while (i5 < this.resBin.length) {
            byte b2 = this.resBin[i5];
            is[b2][is2[b2]++] = i5++;
         }

         this.residualIndex = is;
      }

      for (int i2 = 0; i2 < BINS; i2++) {
         int i3 = i - i2;
         int i6 = i + i2;
         if (i3 >= 0 && this.residualIndex[i3].length > 0) {
            return this.residualIndex[i3];
         }

         if (i6 < BINS && this.residualIndex[i6].length > 0) {
            return this.residualIndex[i6];
         }
      }

      return new int[0];
   }

   public void write(Path path) throws IOException {
      throw new IOException("neuro disabled");
   }

   public byte[] bytes() throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(262144);

      try (DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(byteArrayOutputStream, 65536), 65536))) {
         dataOutputStream.writeInt(1177701965);
         dataOutputStream.writeInt(4);
         dataOutputStream.writeLong(this.created);
         dataOutputStream.writeInt(this.hits);
         dataOutputStream.writeInt(this.steps);
         dataOutputStream.writeInt(this.epochs);
         dataOutputStream.writeFloat(this.unit);
         double[] ds = new double[]{
            this.similarity,
            this.speedMatch,
            this.timeMatch,
            this.shapeMatch,
            this.overshootModel,
            this.overshootUser,
            this.userPeak,
            this.modelPeak,
            this.userEntry,
            this.modelEntry
         };
         dataOutputStream.writeInt(ds.length);

         for (double d : ds) {
            dataOutputStream.writeDouble(d);
         }

         dataOutputStream.writeBoolean(this.mirror);

         for (int i = 0; i < 32; i++) {
            dataOutputStream.writeDouble(this.mu[i]);
            dataOutputStream.writeDouble(this.sd[i]);
         }

         dataOutputStream.writeInt(this.nets.length);

         for (NeuralNet tbx2 : this.nets) {
            tbx2.write(dataOutputStream);
         }

         dataOutputStream.writeInt(this.lag);
         dataOutputStream.writeInt(this.flicks);
         dataOutputStream.writeInt(this.tracking);
         dataOutputStream.writeFloat(this.boost);
         dataOutputStream.writeFloat(this.boostFrom);
         dataOutputStream.writeFloat(this.boostTo);
         dataOutputStream.writeInt(this.qIn.length);

         for (int i2 = 0; i2 < this.qIn.length; i2++) {
            dataOutputStream.writeFloat(this.qIn[i2]);
            dataOutputStream.writeFloat(this.qOut[i2]);
         }

         for (int i3 = 0; i3 < BINS; i3++) {
            dataOutputStream.writeFloat((float)this.speedCap[i3]);
            dataOutputStream.writeFloat((float)this.accelCap[i3]);
         }

         dataOutputStream.writeInt(this.aimU.length);

         for (int i4 = 0; i4 < this.aimU.length; i4++) {
            dataOutputStream.writeFloat(this.aimU[i4]);
            dataOutputStream.writeFloat(this.aimV[i4]);
         }

         dataOutputStream.writeInt(this.resX.length);

         for (int i5 = 0; i5 < this.resX.length; i5++) {
            dataOutputStream.writeFloat(this.resX[i5]);
            dataOutputStream.writeFloat(this.resY[i5]);
            dataOutputStream.writeByte(this.resBin[i5]);
            dataOutputStream.writeBoolean(this.resLink[i5]);
         }

         dataOutputStream.writeInt(this.kind);
         dataOutputStream.writeFloat(this.texX);
         dataOutputStream.writeFloat(this.texY);
         dataOutputStream.writeFloat(this.texCap);
         dataOutputStream.writeFloat(this.texFloor);
         dataOutputStream.writeInt(this.axes.length);

         for (float f : this.axes) {
            dataOutputStream.writeFloat(f);
         }

         dataOutputStream.writeFloat(this.turnCap);
         dataOutputStream.writeInt(this.chainU.length);

         for (int i6 = 0; i6 < this.chainU.length; i6++) {
            dataOutputStream.writeFloat(this.chainU[i6]);
            dataOutputStream.writeFloat(this.chainV[i6]);
            dataOutputStream.writeShort(this.chainGap[i6]);
         }

         dataOutputStream.writeInt(this.reactions.length);

         for (int i7 : this.reactions) {
            dataOutputStream.writeByte(i7);
         }
      }

      return byteArrayOutputStream.toByteArray();
   }

   private static float[] readFloatArray(DataInputStream dataInputStream) throws IOException {
      int i = dataInputStream.readInt();
      if (i >= 0 && i <= 4096) {
         float[] fs = new float[i];

         for (int i2 = 0; i2 < i; i2++) {
            fs[i2] = dataInputStream.readFloat();
         }

         return fs;
      } else {
         throw new IOException("bad array");
      }
   }

   public static AimModel read(Path path) throws IOException {
      return read(Files.newInputStream(path));
   }

   public static AimModel read(InputStream inputStream) throws IOException {
      AimModel tck3;
      try (DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(inputStream, 65536), 65536))) {
         if (dataInputStream.readInt() != 1177701965) {
            throw new IOException("not a model");
         }

         int i = dataInputStream.readInt();
         if (i < 2 || i > 4) {
            throw new IOException("old model version " + i);
         }

         AimModel tck2 = new AimModel();
         tck2.created = dataInputStream.readLong();
         tck2.hits = dataInputStream.readInt();
         tck2.steps = dataInputStream.readInt();
         tck2.epochs = dataInputStream.readInt();
         tck2.unit = dataInputStream.readFloat();
         int i2 = dataInputStream.readInt();
         double[] ds = new double[Math.max(10, i2)];

         for (int i3 = 0; i3 < i2; i3++) {
            ds[i3] = dataInputStream.readDouble();
         }

         tck2.similarity = ds[0];
         tck2.speedMatch = ds[1];
         tck2.timeMatch = ds[2];
         tck2.shapeMatch = ds[3];
         tck2.overshootModel = ds[4];
         tck2.overshootUser = ds[5];
         tck2.userPeak = ds[6];
         tck2.modelPeak = ds[7];
         tck2.userEntry = ds[8];
         tck2.modelEntry = ds[9];
         tck2.mirror = dataInputStream.readBoolean();

         for (int i10 = 0; i10 < 32; i10++) {
            tck2.mu[i10] = dataInputStream.readDouble();
            tck2.sd[i10] = dataInputStream.readDouble();
         }

         int i11 = dataInputStream.readInt();
         if (i11 <= 0 || i11 > 8) {
            throw new IOException("bad ensemble");
         }

         tck2.nets = new NeuralNet[i11];

         for (int i4 = 0; i4 < i11; i4++) {
            tck2.nets[i4] = NeuralNet.read(dataInputStream);
            if (tck2.nets[i4].in != 32 || tck2.nets[i4].out != 4) {
               throw new IOException("model inputs differ");
            }
         }

         tck2.lag = dataInputStream.readInt();
         tck2.flicks = dataInputStream.readInt();
         tck2.tracking = dataInputStream.readInt();
         tck2.boost = dataInputStream.readFloat();
         tck2.boostFrom = dataInputStream.readFloat();
         tck2.boostTo = dataInputStream.readFloat();
         int i12 = dataInputStream.readInt();
         if (i12 < 0 || i12 > 256) {
            throw new IOException("bad calibration");
         }

         tck2.qIn = new float[i12];
         tck2.qOut = new float[i12];

         for (int i5 = 0; i5 < i12; i5++) {
            tck2.qIn[i5] = dataInputStream.readFloat();
            tck2.qOut[i5] = dataInputStream.readFloat();
         }

         for (int i13 = 0; i13 < BINS; i13++) {
            tck2.speedCap[i13] = dataInputStream.readFloat();
            tck2.accelCap[i13] = dataInputStream.readFloat();
         }

         int i14 = dataInputStream.readInt();
         tck2.aimU = new float[i14];
         tck2.aimV = new float[i14];

         for (int i6 = 0; i6 < i14; i6++) {
            tck2.aimU[i6] = dataInputStream.readFloat();
            tck2.aimV[i6] = dataInputStream.readFloat();
         }

         int i15 = dataInputStream.readInt();
         tck2.resX = new float[i15];
         tck2.resY = new float[i15];
         tck2.resBin = new byte[i15];
         tck2.resLink = new boolean[i15];

         for (int i7 = 0; i7 < i15; i7++) {
            tck2.resX[i7] = dataInputStream.readFloat();
            tck2.resY[i7] = dataInputStream.readFloat();
            tck2.resBin[i7] = (byte)Math.max(0, Math.min(BINS - 1, dataInputStream.readByte()));
            tck2.resLink[i7] = dataInputStream.readBoolean();
         }

         if (i >= 3) {
            tck2.kind = dataInputStream.readInt();
            tck2.texX = dataInputStream.readFloat();
            tck2.texY = dataInputStream.readFloat();
            tck2.texCap = dataInputStream.readFloat();
            tck2.texFloor = dataInputStream.readFloat();
            tck2.axes = readFloatArray(dataInputStream);
         }

         label142:
         if (i >= 4) {
            tck2.turnCap = dataInputStream.readFloat();
            int i16 = dataInputStream.readInt();
            if (i16 >= 0 && i16 <= 100000) {
               tck2.chainU = new float[i16];
               tck2.chainV = new float[i16];
               tck2.chainGap = new int[i16];

               for (int i8 = 0; i8 < i16; i8++) {
                  tck2.chainU[i8] = dataInputStream.readFloat();
                  tck2.chainV[i8] = dataInputStream.readFloat();
                  tck2.chainGap[i8] = dataInputStream.readUnsignedShort();
               }

               int i17 = dataInputStream.readInt();
               if (i17 >= 0 && i17 <= 100000) {
                  tck2.reactions = new int[i17];
                  int i9 = 0;

                  while (true) {
                     if (i9 >= i17) {
                        break label142;
                     }

                     tck2.reactions[i9] = dataInputStream.readUnsignedByte();
                     i9++;
                  }
               }

               throw new IOException("bad reactions");
            }

            throw new IOException("bad aim chains");
         }

         tck3 = tck2;
      }

      return tck3;
   }
}
