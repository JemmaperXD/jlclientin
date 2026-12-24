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

public final class MineRecording {
   public static final int VALID = 1;
   public static final int GROUND = 2;
   public static final int BREAK = 4;
   public static final int SPRINT = 8;
   public static final int SNEAK = 16;
   public static final int MOVE = 32;
   public static final int ATTACK = 64;
   public static final int K_FWD = 1;
   public static final int K_BACK = 2;
   public static final int K_LEFT = 4;
   public static final int K_RIGHT = 8;
   public static final int K_JUMP = 16;
   public static final int K_SPRINT = 32;
   public static final int K_SNEAK = 64;
   public long created;
   public float unit;
   public int ox;
   public int oy;
   public int oz;
   public final List<PlaystyleTick> ticks = new ArrayList<>();
   public final List<RecordedHit> hits = new ArrayList<>();
   public final List<TapeDecision> decisions = new ArrayList<>();
   public static final int MAGIC = 1177701716;
   public static final int VERSION = 1;

   public MineRecording frozen() {
      MineRecording tvc2 = new MineRecording();
      tvc2.created = this.created;
      tvc2.unit = this.unit;
      tvc2.ox = this.ox;
      tvc2.oy = this.oy;
      tvc2.oz = this.oz;
      tvc2.ticks.addAll(this.ticks);
      tvc2.hits.addAll(this.hits);
      tvc2.decisions.addAll(this.decisions);
      return tvc2;
   }

   public int validTicks() {
      int i = 0;

      for (PlaystyleTick tuz2 : this.ticks) {
         if ((tuz2.flags & 1) != 0) {
            i++;
         }
      }

      return i;
   }

   public byte[] bytes() throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(1048576);

      try (DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(byteArrayOutputStream, 65536), 65536))) {
         dataOutputStream.writeInt(1177701716);
         dataOutputStream.writeInt(1);
         dataOutputStream.writeLong(this.created);
         dataOutputStream.writeFloat(this.unit);
         dataOutputStream.writeInt(this.ox);
         dataOutputStream.writeInt(this.oy);
         dataOutputStream.writeInt(this.oz);
         dataOutputStream.writeInt(this.ticks.size());

         for (PlaystyleTick tuz2 : this.ticks) {
            dataOutputStream.writeShort(tuz2.flags);
            dataOutputStream.writeByte(tuz2.keys);
            dataOutputStream.writeFloat(tuz2.yaw);
            dataOutputStream.writeFloat(tuz2.pitch);
            dataOutputStream.writeFloat(tuz2.x);
            dataOutputStream.writeFloat(tuz2.y);
            dataOutputStream.writeFloat(tuz2.z);
            dataOutputStream.writeFloat(tuz2.vx);
            dataOutputStream.writeFloat(tuz2.vy);
            dataOutputStream.writeFloat(tuz2.vz);
            dataOutputStream.writeInt(tuz2.feetY);
            dataOutputStream.writeShort(tuz2.farm);
            dataOutputStream.writeByte(tuz2.dia);
            dataOutputStream.writeInt(tuz2.sx);
            dataOutputStream.writeInt(tuz2.sy);
            dataOutputStream.writeInt(tuz2.sz);
            dataOutputStream.writeInt(tuz2.snap == null ? -1 : tuz2.snap.length);
            if (tuz2.snap != null) {
               dataOutputStream.write(tuz2.snap);
            }
         }

         dataOutputStream.writeInt(this.hits.size());

         for (RecordedHit tuw2 : this.hits) {
            dataOutputStream.writeInt(tuw2.tick);
            dataOutputStream.writeInt(tuw2.x);
            dataOutputStream.writeInt(tuw2.y);
            dataOutputStream.writeInt(tuw2.z);
            dataOutputStream.writeByte(tuw2.face);
            dataOutputStream.writeFloat(tuw2.px);
            dataOutputStream.writeFloat(tuw2.py);
            dataOutputStream.writeFloat(tuw2.pz);
            dataOutputStream.writeByte(tuw2.cell);
         }

         dataOutputStream.writeInt(this.decisions.size());

         for (TapeDecision tut2 : this.decisions) {
            dataOutputStream.writeInt(tut2.tick);
            dataOutputStream.writeInt(tut2.hit);
            PlayerTickState tra2 = tut2.ctx;
            dataOutputStream.writeFloat((float)tra2.ex);
            dataOutputStream.writeFloat((float)tra2.ey);
            dataOutputStream.writeFloat((float)tra2.ez);
            dataOutputStream.writeFloat(tra2.yaw);
            dataOutputStream.writeFloat(tra2.pitch);
            dataOutputStream.writeFloat(tra2.vyaw);
            dataOutputStream.writeFloat(tra2.vpitch);
            dataOutputStream.writeFloat((float)tra2.vx);
            dataOutputStream.writeFloat((float)tra2.vz);
            dataOutputStream.writeBoolean(tra2.ground);
            dataOutputStream.writeInt(tra2.feetY);
            dataOutputStream.writeBoolean(tra2.hasPrev);
            dataOutputStream.writeInt(tra2.px);
            dataOutputStream.writeInt(tra2.py);
            dataOutputStream.writeInt(tra2.pz);
         }
      }

      return byteArrayOutputStream.toByteArray();
   }

   public static MineRecording read(InputStream inputStream) throws IOException {
      MineRecording tvc3;
      try (DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(inputStream, 65536), 65536))) {
         if (dataInputStream.readInt() != 1177701716) {
            throw new IOException("not a mine recording");
         }

         if (dataInputStream.readInt() != 1) {
            throw new IOException("mine recording version");
         }

         MineRecording tvc2 = new MineRecording();
         tvc2.created = dataInputStream.readLong();
         tvc2.unit = dataInputStream.readFloat();
         tvc2.ox = dataInputStream.readInt();
         tvc2.oy = dataInputStream.readInt();
         tvc2.oz = dataInputStream.readInt();
         int i = dataInputStream.readInt();
         if (i < 0 || i > 2000000) {
            throw new IOException("bad ticks");
         }

         for (int i2 = 0; i2 < i; i2++) {
            PlaystyleTick tuz2 = new PlaystyleTick();
            tuz2.flags = dataInputStream.readUnsignedShort();
            tuz2.keys = dataInputStream.readUnsignedByte();
            tuz2.yaw = dataInputStream.readFloat();
            tuz2.pitch = dataInputStream.readFloat();
            tuz2.x = dataInputStream.readFloat();
            tuz2.y = dataInputStream.readFloat();
            tuz2.z = dataInputStream.readFloat();
            tuz2.vx = dataInputStream.readFloat();
            tuz2.vy = dataInputStream.readFloat();
            tuz2.vz = dataInputStream.readFloat();
            tuz2.feetY = dataInputStream.readInt();
            tuz2.farm = dataInputStream.readShort();
            tuz2.dia = dataInputStream.readByte();
            tuz2.sx = dataInputStream.readInt();
            tuz2.sy = dataInputStream.readInt();
            tuz2.sz = dataInputStream.readInt();
            int i3 = dataInputStream.readInt();
            if (i3 > 4950) {
               throw new IOException("bad snapshot");
            }

            if (i3 >= 0) {
               tuz2.snap = new byte[i3];
               dataInputStream.readFully(tuz2.snap);
            }

            tvc2.ticks.add(tuz2);
         }

         int i4 = dataInputStream.readInt();
         if (i4 < 0 || i4 > 2000000) {
            throw new IOException("bad hits");
         }

         for (int i5 = 0; i5 < i4; i5++) {
            RecordedHit tuw2 = new RecordedHit();
            tuw2.tick = dataInputStream.readInt();
            tuw2.x = dataInputStream.readInt();
            tuw2.y = dataInputStream.readInt();
            tuw2.z = dataInputStream.readInt();
            tuw2.face = dataInputStream.readByte();
            tuw2.px = dataInputStream.readFloat();
            tuw2.py = dataInputStream.readFloat();
            tuw2.pz = dataInputStream.readFloat();
            tuw2.cell = dataInputStream.readByte();
            tvc2.hits.add(tuw2);
         }

         int i6 = dataInputStream.readInt();
         if (i6 < 0 || i6 > 2000000) {
            throw new IOException("bad decisions");
         }

         for (int i7 = 0; i7 < i6; i7++) {
            TapeDecision tut2 = new TapeDecision();
            tut2.tick = dataInputStream.readInt();
            tut2.hit = dataInputStream.readInt();
            PlayerTickState tra2 = new PlayerTickState();
            tra2.ex = dataInputStream.readFloat();
            tra2.ey = dataInputStream.readFloat();
            tra2.ez = dataInputStream.readFloat();
            tra2.yaw = dataInputStream.readFloat();
            tra2.pitch = dataInputStream.readFloat();
            tra2.vyaw = dataInputStream.readFloat();
            tra2.vpitch = dataInputStream.readFloat();
            tra2.vx = dataInputStream.readFloat();
            tra2.vz = dataInputStream.readFloat();
            tra2.ground = dataInputStream.readBoolean();
            tra2.feetY = dataInputStream.readInt();
            tra2.hasPrev = dataInputStream.readBoolean();
            tra2.px = dataInputStream.readInt();
            tra2.py = dataInputStream.readInt();
            tra2.pz = dataInputStream.readInt();
            tut2.ctx = tra2;
            if (tut2.tick >= 0 && tut2.tick < i && tut2.hit >= 0 && tut2.hit < i4) {
               tvc2.decisions.add(tut2);
            }
         }

         tvc3 = tvc2;
      }

      return tvc3;
   }

   public BlockGridSnapshot snap(int i) {
      PlaystyleTick tuz2 = this.ticks.get(i);
      return tuz2.snap == null ? null : new BlockGridSnapshot(tuz2.sx, tuz2.sy, tuz2.sz, unpack(tuz2.snap));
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
         byte[] bs2 = new byte[2475];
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
         bs3 = new byte[2475];
      } finally {
         inflater.end();
      }

      return bs3;
   }
}
