package jldlc.internal;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.Inflater;

public final class WalkTape {
   public static final int VALID = 1;
   public static final int GROUND = 2;
   public static final int BREAK = 4;
   public static final int SPRINT = 8;
   public static final int SNEAK = 16;
   public static final int WATER = 32;
   public static final int CLIMB = 64;
   public static final int COLLIDE = 128;
   public static final int WORK = 256;
   public static final int K_FWD = 1;
   public static final int K_BACK = 2;
   public static final int K_LEFT = 4;
   public static final int K_RIGHT = 8;
   public static final int K_JUMP = 16;
   public static final int K_SPRINT = 32;
   public static final int K_SNEAK = 64;
   public static final int MAGIC = 1177704276;
   public static final int VERSION = 1;
   public long created;
   public float unit;
   public int ox;
   public int oy;
   public int oz;
   public int module;
   public final List<WalkTick> ticks = new ArrayList<>();
   public final List<WalkLane> lanes = new ArrayList<>();
   public final List<WalkSnap> snaps = new ArrayList<>();

   public WalkTape frozen() {
      WalkTape tzs2 = new WalkTape();
      tzs2.created = this.created;
      tzs2.unit = this.unit;
      tzs2.ox = this.ox;
      tzs2.oy = this.oy;
      tzs2.oz = this.oz;
      tzs2.module = this.module;
      tzs2.ticks.addAll(this.ticks);
      tzs2.lanes.addAll(this.lanes);
      tzs2.snaps.addAll(this.snaps);
      return tzs2;
   }

   public int validTicks() {
      int i = 0;

      for (WalkTick tzp2 : this.ticks) {
         if ((tzp2.flags & 1) != 0 && (tzp2.flags & 256) == 0 && tzp2.route >= 0) {
            i++;
         }
      }

      return i;
   }

   public WalkBlockGrid snap(int i) {
      if (i >= 0 && i < this.snaps.size()) {
         WalkSnap tzj2 = this.snaps.get(i);
         return new WalkBlockGrid(tzj2.x0, tzj2.y0, tzj2.z0, unpack(tzj2.packed));
      } else {
         return null;
      }
   }

   public byte[] bytes() throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(262144);

      try (DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(byteArrayOutputStream, 65536), 65536))) {
         dataOutputStream.writeInt(1177704276);
         dataOutputStream.writeInt(1);
         dataOutputStream.writeLong(this.created);
         dataOutputStream.writeFloat(this.unit);
         dataOutputStream.writeInt(this.ox);
         dataOutputStream.writeInt(this.oy);
         dataOutputStream.writeInt(this.oz);
         dataOutputStream.writeInt(this.module);
         dataOutputStream.writeInt(this.lanes.size());

         for (WalkLane tzm2 : this.lanes) {
            dataOutputStream.writeByte(tzm2.goal);
            dataOutputStream.writeInt(tzm2.x.length);

            for (int i = 0; i < tzm2.x.length; i++) {
               dataOutputStream.writeFloat(tzm2.x[i]);
               dataOutputStream.writeFloat(tzm2.y[i]);
               dataOutputStream.writeFloat(tzm2.z[i]);
               dataOutputStream.writeByte(tzm2.flag[i]);
            }
         }

         dataOutputStream.writeInt(this.snaps.size());

         for (WalkSnap tzj2 : this.snaps) {
            dataOutputStream.writeInt(tzj2.x0);
            dataOutputStream.writeInt(tzj2.y0);
            dataOutputStream.writeInt(tzj2.z0);
            dataOutputStream.writeInt(tzj2.packed.length);
            dataOutputStream.write(tzj2.packed);
         }

         dataOutputStream.writeInt(this.ticks.size());

         for (WalkTick tzp2 : this.ticks) {
            dataOutputStream.writeShort(tzp2.flags);
            dataOutputStream.writeByte(tzp2.keys);
            dataOutputStream.writeFloat(tzp2.yaw);
            dataOutputStream.writeFloat(tzp2.pitch);
            dataOutputStream.writeFloat(tzp2.x);
            dataOutputStream.writeFloat(tzp2.y);
            dataOutputStream.writeFloat(tzp2.z);
            dataOutputStream.writeFloat(tzp2.vx);
            dataOutputStream.writeFloat(tzp2.vy);
            dataOutputStream.writeFloat(tzp2.vz);
            dataOutputStream.writeFloat(tzp2.speed);
            dataOutputStream.writeByte(tzp2.food);
            dataOutputStream.writeInt(tzp2.route);
            dataOutputStream.writeInt(tzp2.snap);
         }
      }

      return byteArrayOutputStream.toByteArray();
   }

   public static WalkTape read(InputStream inputStream) throws IOException {
      WalkTape tzs3;
      try (DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(inputStream, 65536), 65536))) {
         if (dataInputStream.readInt() != 1177704276) {
            throw new IOException("not a walk recording");
         }

         if (dataInputStream.readInt() != 1) {
            throw new IOException("walk recording version");
         }

         WalkTape tzs2 = new WalkTape();
         tzs2.created = dataInputStream.readLong();
         tzs2.unit = dataInputStream.readFloat();
         tzs2.ox = dataInputStream.readInt();
         tzs2.oy = dataInputStream.readInt();
         tzs2.oz = dataInputStream.readInt();
         tzs2.module = dataInputStream.readInt();
         int i = dataInputStream.readInt();
         if (i < 0 || i > 500000) {
            throw new IOException("bad lanes");
         }

         for (int i2 = 0; i2 < i; i2++) {
            WalkLane tzm2 = new WalkLane();
            tzm2.goal = dataInputStream.readByte();
            int i3 = dataInputStream.readInt();
            if (i3 < 0 || i3 > 100000) {
               throw new IOException("bad lane");
            }

            tzm2.x = new float[i3];
            tzm2.y = new float[i3];
            tzm2.z = new float[i3];
            tzm2.flag = new byte[i3];

            for (int i4 = 0; i4 < i3; i4++) {
               tzm2.x[i4] = dataInputStream.readFloat();
               tzm2.y[i4] = dataInputStream.readFloat();
               tzm2.z[i4] = dataInputStream.readFloat();
               tzm2.flag[i4] = dataInputStream.readByte();
            }

            tzs2.lanes.add(tzm2);
         }

         int i5 = dataInputStream.readInt();
         if (i5 < 0 || i5 > 2000000) {
            throw new IOException("bad snaps");
         }

         for (int i6 = 0; i6 < i5; i6++) {
            WalkSnap tzj2 = new WalkSnap();
            tzj2.x0 = dataInputStream.readInt();
            tzj2.y0 = dataInputStream.readInt();
            tzj2.z0 = dataInputStream.readInt();
            int i9 = dataInputStream.readInt();
            if (i9 < 0 || i9 > 2366) {
               throw new IOException("bad snap");
            }

            tzj2.packed = new byte[i9];
            dataInputStream.readFully(tzj2.packed);
            tzs2.snaps.add(tzj2);
         }

         int i7 = dataInputStream.readInt();
         if (i7 < 0 || i7 > 4000000) {
            throw new IOException("bad ticks");
         }

         for (int i8 = 0; i8 < i7; i8++) {
            WalkTick tzp2 = new WalkTick();
            tzp2.flags = dataInputStream.readUnsignedShort();
            tzp2.keys = dataInputStream.readUnsignedByte();
            tzp2.yaw = dataInputStream.readFloat();
            tzp2.pitch = dataInputStream.readFloat();
            tzp2.x = dataInputStream.readFloat();
            tzp2.y = dataInputStream.readFloat();
            tzp2.z = dataInputStream.readFloat();
            tzp2.vx = dataInputStream.readFloat();
            tzp2.vy = dataInputStream.readFloat();
            tzp2.vz = dataInputStream.readFloat();
            tzp2.speed = dataInputStream.readFloat();
            tzp2.food = dataInputStream.readUnsignedByte();
            tzp2.route = dataInputStream.readInt();
            tzp2.snap = dataInputStream.readInt();
            if (tzp2.route >= i) {
               tzp2.route = -1;
            }

            if (tzp2.snap >= i5) {
               tzp2.snap = -1;
            }

            tzs2.ticks.add(tzp2);
         }

         tzs3 = tzs2;
      }

      return tzs3;
   }

   public static byte[] pack(byte[] bs) {
      Deflater deflater = new Deflater(1, true);

      byte[] bs3;
      try {
         deflater.setInput(bs);
         deflater.finish();
         byte[] bs2 = new byte[bs.length + 64];

         int i;
         for (i = 0; !deflater.finished(); i += deflater.deflate(bs2, i, bs2.length - i)) {
            if (i == bs2.length) {
               bs2 = Arrays.copyOf(bs2, bs2.length * 2);
            }
         }

         bs3 = Arrays.copyOf(bs2, i);
      } finally {
         deflater.end();
      }

      return bs3;
   }

   public static byte[] unpack(byte[] bs) {
      Inflater inflater = new Inflater(true);

      byte[] bs3;
      try {
         inflater.setInput(bs);
         byte[] bs2 = new byte[1183];
         int i2 = 0;

         while (i2 < bs2.length && !inflater.finished()) {
            int i = inflater.inflate(bs2, i2, bs2.length - i2);
            if (i == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
               break;
            }

            i2 += i;
         }

         return bs2;
      } catch (DataFormatException dataFormatException) {
         bs3 = new byte[1183];
      } finally {
         inflater.end();
      }

      return bs3;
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
}
