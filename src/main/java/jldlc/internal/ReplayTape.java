package jldlc.internal;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class ReplayTape {
   public static final int MAGIC = 1177702979;
   public static final int VERSION = 1;
   public static final int VALID = 1;
   public static final int GROUND = 2;
   public static final int BREAK = 4;
   public static final int SOURCE_STANDS = 0;
   public static final int SOURCE_FIGHTS = 1;
   public static final int SOURCE_MINE = 2;
   public long created;
   public float unit;
   public double originX;
   public double originY;
   public double originZ;
   public int source;
   public final List<TapeTick> ticks = new ArrayList<>();

   public byte[] bytes() throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(65536);

      try (DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(byteArrayOutputStream, 65536), 65536))) {
         dataOutputStream.writeInt(1177702979);
         dataOutputStream.writeInt(1);
         dataOutputStream.writeLong(this.created);
         dataOutputStream.writeFloat(this.unit);
         dataOutputStream.writeDouble(this.originX);
         dataOutputStream.writeDouble(this.originY);
         dataOutputStream.writeDouble(this.originZ);
         dataOutputStream.writeInt(this.source);
         dataOutputStream.writeInt(this.ticks.size());

         for (TapeTick tme2 : this.ticks) {
            dataOutputStream.writeByte(tme2.flags);
            dataOutputStream.writeFloat(tme2.yaw);
            dataOutputStream.writeFloat(tme2.pitch);
            dataOutputStream.writeFloat(tme2.eyeX);
            dataOutputStream.writeFloat(tme2.eyeY);
            dataOutputStream.writeFloat(tme2.eyeZ);
            dataOutputStream.writeFloat(tme2.cooldown);
            dataOutputStream.writeByte(Math.min(tme2.presses, 127));
            dataOutputStream.writeInt(tme2.hitId);
            if (tme2.hitId != 0) {
               dataOutputStream.writeFloat(tme2.hitU);
               dataOutputStream.writeFloat(tme2.hitV);
            }

            int i = Math.min(tme2.ids.length, 255);
            dataOutputStream.writeByte(i);

            for (int i2 = 0; i2 < i; i2++) {
               dataOutputStream.writeInt(tme2.ids[i2]);

               for (int i3 = 0; i3 < 5; i3++) {
                  dataOutputStream.writeFloat(tme2.boxes[i2 * 5 + i3]);
               }
            }
         }
      }

      return byteArrayOutputStream.toByteArray();
   }

   public static ReplayTape read(InputStream inputStream) throws IOException {
      ReplayTape tmh3;
      try (DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(inputStream, 65536), 65536))) {
         if (dataInputStream.readInt() != 1177702979) {
            throw new IOException("not a recording");
         }

         int i = dataInputStream.readInt();
         if (i != 1) {
            throw new IOException("recording version " + i);
         }

         ReplayTape tmh2 = new ReplayTape();
         tmh2.created = dataInputStream.readLong();
         tmh2.unit = dataInputStream.readFloat();
         tmh2.originX = dataInputStream.readDouble();
         tmh2.originY = dataInputStream.readDouble();
         tmh2.originZ = dataInputStream.readDouble();
         tmh2.source = dataInputStream.readInt();
         int i2 = dataInputStream.readInt();

         for (int i3 = 0; i3 < i2; i3++) {
            TapeTick tme2 = new TapeTick();
            tme2.flags = dataInputStream.readUnsignedByte();
            tme2.yaw = dataInputStream.readFloat();
            tme2.pitch = dataInputStream.readFloat();
            tme2.eyeX = dataInputStream.readFloat();
            tme2.eyeY = dataInputStream.readFloat();
            tme2.eyeZ = dataInputStream.readFloat();
            tme2.cooldown = dataInputStream.readFloat();
            tme2.presses = dataInputStream.readUnsignedByte();
            tme2.hitId = dataInputStream.readInt();
            if (tme2.hitId != 0) {
               tme2.hitU = dataInputStream.readFloat();
               tme2.hitV = dataInputStream.readFloat();
            }

            int i4 = dataInputStream.readUnsignedByte();
            tme2.ids = new int[i4];
            tme2.boxes = new float[i4 * 5];

            for (int i5 = 0; i5 < i4; i5++) {
               tme2.ids[i5] = dataInputStream.readInt();

               for (int i6 = 0; i6 < 5; i6++) {
                  tme2.boxes[i5 * 5 + i6] = dataInputStream.readFloat();
               }
            }

            tmh2.ticks.add(tme2);
         }

         tmh3 = tmh2;
      }

      return tmh3;
   }
}
