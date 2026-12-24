package jldlc.internal;

public final class ToggleAlert {
   String name = "";
   String state = "";
   Icons icon = Icons.MISC;
   boolean on;
   long at;
   final SmoothDamp flip = new SmoothDamp(11.0F);
   final SmoothDamp shown = new SmoothDamp(14.0F);

   public ToggleAlert() {
   }
}
