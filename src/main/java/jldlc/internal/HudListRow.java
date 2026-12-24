package jldlc.internal;

public final class HudListRow<T> {
   final String key;
   final SmoothDamp appear = new SmoothDamp(11.0F);
   T item;
   boolean alive = true;

   HudListRow(String string) {
      this.key = string;
   }
}
