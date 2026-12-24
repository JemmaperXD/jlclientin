package jldlc.internal;

import net.minecraft.client.renderer.item.TrackingItemStackRenderState;

public final class ItemRenderEntry {
   final TrackingItemStackRenderState state = new TrackingItemStackRenderState();
   long tick = Long.MIN_VALUE;
   long frame;

   public ItemRenderEntry() {
   }
}
