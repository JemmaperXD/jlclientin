package jldlc.internal;

import io.netty.channel.ChannelPromise;

public final class PendingWrite {
   private final Object packet;
   private final ChannelPromise writePromise;

   public PendingWrite(Object msg, ChannelPromise promise) {
      this.packet = msg;
      this.writePromise = promise;
   }

   public Object msg() {
      return this.packet;
   }

   public ChannelPromise promise() {
      return this.writePromise;
   }
}
