package jldlc.internal;

public final class ServerItemRow {
   final String id;
   final SmoothDamp appear = new SmoothDamp(11.0F);
   final SmoothDamp owned = new SmoothDamp(10.0F);
   final SmoothDamp busy = new SmoothDamp(14.0F);
   BoundItemEntry item;
   boolean alive = true;

   ServerItemRow(String string) {
      this.id = string;
   }
}
