package jldlc.internal;

import java.nio.charset.StandardCharsets;
import java.util.List;

public final class ProtoReader {
   public final byte[] data;
   public int pos;
   public final int limit;

   ProtoReader(byte[] bs, int i, int j) {
      this.data = bs;
      this.pos = i;
      this.limit = j;
   }

   boolean more() {
      return this.pos < this.limit;
   }

   int tag() {
      return (int)this.varint();
   }

   long varint() {
      long l = 0L;

      for (byte b = 0; b < 64; b += 7) {
         byte b2 = this.data[this.pos++];
         l |= (long)(b2 & 127) << b;
         if ((b2 & 128) == 0) {
            return l;
         }
      }

      throw new IllegalArgumentException("varint");
   }

   ProtoReader sub() {
      int i = (int)this.varint();
      if (i >= 0 && this.pos + i <= this.limit) {
         ProtoReader epm2 = new ProtoReader(this.data, this.pos, this.pos + i);
         this.pos += i;
         return epm2;
      } else {
         throw new IllegalArgumentException("length");
      }
   }

   String string() {
      ProtoReader epm2 = this.sub();
      return new String(epm2.data, epm2.pos, epm2.limit - epm2.pos, StandardCharsets.UTF_8);
   }

   int fixed32() {
      int i = this.data[this.pos] & 255 | (this.data[this.pos + 1] & 255) << 8 | (this.data[this.pos + 2] & 255) << 16 | (this.data[this.pos + 3] & 255) << 24;
      this.pos += 4;
      return i;
   }

   void ints(int i, List<Long> list) {
      if (i == 2) {
         ProtoReader epm2 = this.sub();

         while (epm2.more()) {
            list.add(epm2.varint());
         }
      } else {
         list.add(this.varint());
      }
   }

   void skip(int i) {
      switch (i) {
         case 0:
            this.varint();
            break;
         case 1:
            this.pos += 8;
            break;
         case 2:
            this.sub();
            break;
         case 3:
         case 4:
         default:
            throw new IllegalArgumentException("wire " + i);
         case 5:
            this.pos += 4;
      }

      if (this.pos > this.limit) {
         throw new IllegalArgumentException("overrun");
      }
   }
}
