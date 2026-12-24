package jldlc.internal;

public final class WaypointAnimState {
   final SmoothDamp marker = new SmoothDamp(10.0F);
   final SmoothDamp focus = new SmoothDamp(12.0F);

   public WaypointAnimState() {
   }
}
