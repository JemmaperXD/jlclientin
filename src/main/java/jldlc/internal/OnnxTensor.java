package jldlc.internal;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;

public final class OnnxTensor {
   String name = "";
   long[] dims = new long[0];
   float[] data;

   private OnnxTensor() {
   }

   static OnnxTensor read(ProtoReader arg) {
      OnnxTensor epz2 = new OnnxTensor();
      ArrayList<Long> list = new ArrayList<>();
      int i = 0;
      byte[] bs = null;
      ArrayList<Float> list2 = new ArrayList<>();
      boolean flag = false;

      while (arg.more()) {
         int i2 = arg.tag();
         int i3 = i2 >>> 3;
         int i4 = i2 & 7;
         if (i3 == 1) {
            arg.ints(i4, list);
         } else if (i3 == 2 && i4 == 0) {
            i = (int)arg.varint();
         } else if (i3 == 4 && i4 == 2) {
            ProtoReader epm3 = arg.sub();

            while (epm3.more()) {
               list2.add(Float.intBitsToFloat(epm3.fixed32()));
            }
         } else if (i3 == 4 && i4 == 5) {
            list2.add(Float.intBitsToFloat(arg.fixed32()));
         } else if (i3 == 8 && i4 == 2) {
            epz2.name = arg.string();
         } else if (i3 == 9 && i4 == 2) {
            ProtoReader epm2 = arg.sub();
            bs = Arrays.copyOfRange(epm2.data, epm2.pos, epm2.limit);
         } else if (i3 == 14 && i4 == 0) {
            flag = arg.varint() == 1L;
         } else {
            arg.skip(i4);
         }
      }

      epz2.dims = list.stream().mapToLong(Long::longValue).toArray();
      if (i == 1 && !flag) {
         long l2 = 1L;

         for (long l : epz2.dims) {
            l2 *= l;
         }

         if (bs != null) {
            float[] fs = new float[bs.length / 4];
            ByteBuffer.wrap(bs).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(fs);
            epz2.data = fs;
         } else {
            epz2.data = new float[list2.size()];

            for (int i5 = 0; i5 < epz2.data.length; i5++) {
               epz2.data[i5] = (Float)list2.get(i5);
            }
         }

         if (epz2.data.length != l2) {
            throw new IllegalArgumentException("tensor size " + epz2.name);
         }
      }

      return epz2;
   }
}
