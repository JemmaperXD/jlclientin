package jldlc.internal;

import java.util.ArrayList;

public final class TensorShapeInfo {
   public final String tensorName;
   public final long[] tensorDims;

   private TensorShapeInfo(String name, long[] dims) {
      this.tensorName = name;
      this.tensorDims = dims;
   }

   static TensorShapeInfo read(ProtoReader arg) {
      String text = "";
      ArrayList<Long> list = new ArrayList<>();

      while (arg.more()) {
         int i = arg.tag();
         if (i >>> 3 == 1 && (i & 7) == 2) {
            text = arg.string();
         } else if (i >>> 3 == 2 && (i & 7) == 2) {
            ProtoReader epm2 = arg.sub();

            while (epm2.more()) {
               int i2 = epm2.tag();
               if (i2 >>> 3 == 1 && (i2 & 7) == 2) {
                  ProtoReader epm3 = epm2.sub();

                  while (epm3.more()) {
                     int i3 = epm3.tag();
                     if (i3 >>> 3 == 2 && (i3 & 7) == 2) {
                        ProtoReader epm4 = epm3.sub();

                        while (epm4.more()) {
                           int i4 = epm4.tag();
                           if (i4 >>> 3 == 1 && (i4 & 7) == 2) {
                              ProtoReader epm5 = epm4.sub();
                              long l = -1L;

                              while (epm5.more()) {
                                 int i5 = epm5.tag();
                                 if (i5 >>> 3 == 1 && (i5 & 7) == 0) {
                                    l = epm5.varint();
                                 } else {
                                    epm5.skip(i5 & 7);
                                 }
                              }

                              list.add(l);
                           } else {
                              epm4.skip(i4 & 7);
                           }
                        }
                     } else {
                        epm3.skip(i3 & 7);
                     }
                  }
               } else {
                  epm2.skip(i2 & 7);
               }
            }
         } else {
            arg.skip(i & 7);
         }
      }

      return new TensorShapeInfo(text, list.stream().mapToLong(Long::longValue).toArray());
   }

   public String name() {
      return this.tensorName;
   }

   public long[] dims() {
      return this.tensorDims;
   }
}
