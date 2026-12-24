package jldlc.internal;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class MineModel {
   public static final int MAGIC = 1177701710;
   public static final int VERSION = 2;
   public AimModel hand;
   public MineChoiceNet brain;
   public MineWalkPolicyNet legs;
   public PlaystyleStats style = new PlaystyleStats();
   public long created;
   public double top1;
   public double top3;
   public double base1;
   public double nll;
   public int events;
   public int valEvents;
   public double legsAcc;
   public double legsBase;
   public double legsJump;
   public double legsSprint;
   public int legsSamples;
   public int boost;

   public byte[] bytes() throws IOException {
      byte[] bs = this.hand.bytes();
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(65536);

      try (DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(byteArrayOutputStream, 65536), 65536))) {
         dataOutputStream.writeInt(1177701710);
         dataOutputStream.writeInt(2);
         dataOutputStream.writeLong(this.created);
         dataOutputStream.writeDouble(this.top1);
         dataOutputStream.writeDouble(this.top3);
         dataOutputStream.writeDouble(this.base1);
         dataOutputStream.writeDouble(this.nll);
         dataOutputStream.writeInt(this.events);
         dataOutputStream.writeInt(this.valEvents);
         dataOutputStream.writeDouble(this.legsAcc);
         dataOutputStream.writeDouble(this.legsBase);
         dataOutputStream.writeDouble(this.legsJump);
         dataOutputStream.writeDouble(this.legsSprint);
         dataOutputStream.writeInt(this.legsSamples);
         dataOutputStream.writeInt(this.boost);
         this.style.write(dataOutputStream);
         this.brain.write(dataOutputStream);
         dataOutputStream.writeBoolean(this.legs != null);
         if (this.legs != null) {
            this.legs.write(dataOutputStream);
         }

         dataOutputStream.writeInt(bs.length);
         dataOutputStream.write(bs);
      }

      return byteArrayOutputStream.toByteArray();
   }

   public static MineModel read(InputStream inputStream) throws IOException {
      MineModel ttb3;
      try (DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(inputStream, 65536), 65536))) {
         if (dataInputStream.readInt() != 1177701710) {
            throw new IOException("not a mine model");
         }

         int i = dataInputStream.readInt();
         if (i != 2) {
            throw new IOException("old model version " + i);
         }

         MineModel ttb2 = new MineModel();
         ttb2.created = dataInputStream.readLong();
         ttb2.top1 = dataInputStream.readDouble();
         ttb2.top3 = dataInputStream.readDouble();
         ttb2.base1 = dataInputStream.readDouble();
         ttb2.nll = dataInputStream.readDouble();
         ttb2.events = dataInputStream.readInt();
         ttb2.valEvents = dataInputStream.readInt();
         ttb2.legsAcc = dataInputStream.readDouble();
         ttb2.legsBase = dataInputStream.readDouble();
         ttb2.legsJump = dataInputStream.readDouble();
         ttb2.legsSprint = dataInputStream.readDouble();
         ttb2.legsSamples = dataInputStream.readInt();
         ttb2.boost = dataInputStream.readInt();
         ttb2.style = PlaystyleStats.read(dataInputStream);
         ttb2.brain = MineChoiceNet.read(dataInputStream);
         if (dataInputStream.readBoolean()) {
            ttb2.legs = MineWalkPolicyNet.read(dataInputStream);
         }

         int i2 = dataInputStream.readInt();
         if (i2 <= 0 || i2 > 8000000) {
            throw new IOException("bad hand");
         }

         byte[] bs = new byte[i2];
         dataInputStream.readFully(bs);
         ttb2.hand = AimModel.read(new ByteArrayInputStream(bs));
         ttb3 = ttb2;
      }

      return ttb3;
   }
}
