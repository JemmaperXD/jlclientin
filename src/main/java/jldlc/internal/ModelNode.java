package jldlc.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModelNode {
   String op = "";
   final List<String> inputs = new ArrayList<>();
   final Map<String, OnnxAttribute> attrs = new HashMap<>();

   private ModelNode() {
   }

   static ModelNode read(ProtoReader arg) {
      ModelNode epj2 = new ModelNode();

      while (arg.more()) {
         int i = arg.tag();
         int i2 = i >>> 3;
         int i3 = i & 7;
         if (i2 == 1 && i3 == 2) {
            epj2.inputs.add(arg.string());
         } else if (i2 == 4 && i3 == 2) {
            epj2.op = arg.string();
         } else if (i2 == 5 && i3 == 2) {
            OnnxAttribute eoc2 = OnnxAttribute.read(arg.sub());
            epj2.attrs.put(eoc2.name, eoc2);
         } else {
            arg.skip(i3);
         }
      }

      return epj2;
   }

   boolean has(String string) {
      return this.attrs.containsKey(string);
   }

   long integer(String string, long l) {
      OnnxAttribute eoc2 = this.attrs.get(string);
      return eoc2 != null && eoc2.i != null ? eoc2.i : l;
   }

   float floating(String string, float f) {
      OnnxAttribute eoc2 = this.attrs.get(string);
      return eoc2 != null && eoc2.f != null ? eoc2.f : f;
   }

   String string(String string, String string2) {
      OnnxAttribute eoc2 = this.attrs.get(string);
      return eoc2 != null && eoc2.s != null ? eoc2.s : string2;
   }

   long[] ints(String string, long[] ls) {
      OnnxAttribute eoc2 = this.attrs.get(string);
      return eoc2 != null && !eoc2.ints.isEmpty() ? eoc2.ints.stream().mapToLong(Long::longValue).toArray() : ls;
   }
}
