package jldlc.internal;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;

public class SavedValueCodec<T> implements Codec<T> {
   private final OptionOverride this$0;
   private final Codec<T> val$original;

   SavedValueCodec(OptionOverride arg, Codec<T> codec) {
      this.this$0 = arg;
      this.val$original = codec;
   }

   public <R> DataResult<R> encode(T object, DynamicOps<R> dynamicOps, R object2) {
      return this.val$original.encode((T)(this.this$0.active && this.this$0.savedValue != null ? this.this$0.savedValue : object), dynamicOps, object2);
   }

   public <R> DataResult<Pair<T, R>> decode(DynamicOps<R> dynamicOps, R object) {
      return this.val$original.decode(dynamicOps, object);
   }
}
