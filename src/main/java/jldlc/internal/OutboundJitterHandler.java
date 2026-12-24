package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.ArrayDeque;

public final class OutboundJitterHandler extends ChannelOutboundHandlerAdapter {
   volatile long until;
   private final ArrayDeque<Object> queued = new ArrayDeque<>();
   private volatile ChannelHandlerContext context;
   private boolean flushPending;

   public OutboundJitterHandler() {
   }

   public void handlerAdded(ChannelHandlerContext channelHandlerContext) {
      this.context = channelHandlerContext;
   }

   public void handlerRemoved(ChannelHandlerContext channelHandlerContext) {
      this.until = 0L;
      this.drain(channelHandlerContext);
   }

   public void write(ChannelHandlerContext channelHandlerContext, Object object, ChannelPromise channelPromise) {
      if (System.nanoTime() < this.until) {
         this.queued.add(object);
         this.queued.add(channelPromise);
      } else {
         this.drain(channelHandlerContext);
         channelHandlerContext.write(object, channelPromise);
      }
   }

   public void flush(ChannelHandlerContext channelHandlerContext) {
      if (System.nanoTime() < this.until) {
         this.flushPending = true;
      } else {
         this.drain(channelHandlerContext);
         channelHandlerContext.flush();
      }
   }

   public void close(ChannelHandlerContext channelHandlerContext, ChannelPromise channelPromise) throws Exception {
      this.until = 0L;
      this.drain(channelHandlerContext);
      super.close(channelHandlerContext, channelPromise);
   }

   void wake() {
      ChannelHandlerContext channelHandlerContext = this.context;
      if (channelHandlerContext != null) {
         channelHandlerContext.executor().execute(() -> {
            if (System.nanoTime() >= this.until) {
               this.drain(channelHandlerContext);
            }
         });
      }
   }

   private void drain(ChannelHandlerContext channelHandlerContext) {
      if (!this.queued.isEmpty() || this.flushPending) {
         while (!this.queued.isEmpty()) {
            channelHandlerContext.write(this.queued.poll(), (ChannelPromise)this.queued.poll());
         }

         this.flushPending = false;
         channelHandlerContext.flush();
      }
   }
}
