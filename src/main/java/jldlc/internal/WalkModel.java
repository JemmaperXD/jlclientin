package jldlc.internal;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class WalkModel {
   public static final int MAGIC = 1177704269;
   public static final int VERSION = 3;
   public WalkNetModel net;
   public WalkStyleStats style = new WalkStyleStats();
   public long created;
   public int samples;
   public int valSamples;
   public double keysAcc;
   public double keysBase;
   public double jumpAcc;
   public double sprintAcc;
   public double yawSim;
   public double pitchSim;
   public double yawCeil;
   public double modelJumps;
   public double yawTemp = 0.8;
   public double yawJitter = 0.6;
   public double pitchTemp = 0.8;
   public double pitchJitter = 0.6;
   public double jumpThreshold = 0.3;

   public byte[] bytes() throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(65536);

      try (DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(byteArrayOutputStream, 65536), 65536))) {
         dataOutputStream.writeInt(1177704269);
         dataOutputStream.writeInt(3);
         dataOutputStream.writeLong(this.created);
         dataOutputStream.writeInt(this.samples);
         dataOutputStream.writeInt(this.valSamples);
         dataOutputStream.writeDouble(this.keysAcc);
         dataOutputStream.writeDouble(this.keysBase);
         dataOutputStream.writeDouble(this.jumpAcc);
         dataOutputStream.writeDouble(this.sprintAcc);
         dataOutputStream.writeDouble(this.yawSim);
         dataOutputStream.writeDouble(this.pitchSim);
         dataOutputStream.writeDouble(this.yawCeil);
         dataOutputStream.writeDouble(this.modelJumps);
         dataOutputStream.writeDouble(this.yawTemp);
         dataOutputStream.writeDouble(this.yawJitter);
         dataOutputStream.writeDouble(this.pitchTemp);
         dataOutputStream.writeDouble(this.pitchJitter);
         dataOutputStream.writeDouble(this.jumpThreshold);
         this.style.write(dataOutputStream);
         this.net.write(dataOutputStream);
      }

      return byteArrayOutputStream.toByteArray();
   }

   public static WalkModel read(InputStream inputStream) throws IOException {
      WalkModel txs3;
      try (DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(inputStream, 65536), 65536))) {
         if (dataInputStream.readInt() != 1177704269) {
            throw new IOException("not a walk model");
         }

         int i = dataInputStream.readInt();
         if (i != 3) {
            throw new IOException("old model version " + i);
         }

         WalkModel txs2 = new WalkModel();
         txs2.created = dataInputStream.readLong();
         txs2.samples = dataInputStream.readInt();
         txs2.valSamples = dataInputStream.readInt();
         txs2.keysAcc = dataInputStream.readDouble();
         txs2.keysBase = dataInputStream.readDouble();
         txs2.jumpAcc = dataInputStream.readDouble();
         txs2.sprintAcc = dataInputStream.readDouble();
         txs2.yawSim = dataInputStream.readDouble();
         txs2.pitchSim = dataInputStream.readDouble();
         txs2.yawCeil = dataInputStream.readDouble();
         txs2.modelJumps = dataInputStream.readDouble();
         txs2.yawTemp = dataInputStream.readDouble();
         txs2.yawJitter = dataInputStream.readDouble();
         txs2.pitchTemp = dataInputStream.readDouble();
         txs2.pitchJitter = dataInputStream.readDouble();
         txs2.jumpThreshold = dataInputStream.readDouble();
         txs2.style = WalkStyleStats.read(dataInputStream);
         txs2.net = WalkNetModel.read(dataInputStream);
         txs3 = txs2;
      }

      return txs3;
   }
}
