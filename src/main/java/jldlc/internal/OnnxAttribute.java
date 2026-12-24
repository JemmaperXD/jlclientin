package jldlc.internal;

import java.util.ArrayList;
import java.util.List;

public final class OnnxAttribute {
   String name = "";
   Long i;
   Float f;
   String s;
   final List<Long> ints = new ArrayList<>();

   private OnnxAttribute() {
   }

   static OnnxAttribute read(ProtoReader arg) {
      OnnxAttribute eoc2 = new OnnxAttribute();

      while (arg.more()) {
         int i2 = arg.tag();
         int i3 = i2 >>> 3;
         int i4 = i2 & 7;
         if (i3 == 1 && i4 == 2) {
            eoc2.name = arg.string();
         } else if (i3 == 2 && i4 == 5) {
            eoc2.f = Float.intBitsToFloat(arg.fixed32());
         } else if (i3 == 3 && i4 == 0) {
            eoc2.i = arg.varint();
         } else if (i3 == 4 && i4 == 2) {
            eoc2.s = arg.string();
         } else if (i3 == 8) {
            arg.ints(i4, eoc2.ints);
         } else {
            arg.skip(i4);
         }
      }

      return eoc2;
   }
}
