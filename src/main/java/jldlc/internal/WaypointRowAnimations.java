package jldlc.internal;

public final class WaypointRowAnimations {
   final SmoothDamp appear = new SmoothDamp(9.0F);
   final SmoothDamp hover = new SmoothDamp(14.0F);
   final SmoothDamp shown = new SmoothDamp(12.0F, 1.0F);
   final SmoothDamp[] buttons = new SmoothDamp[]{new SmoothDamp(18.0F), new SmoothDamp(18.0F), new SmoothDamp(18.0F)};

   public WaypointRowAnimations() {
   }
}
