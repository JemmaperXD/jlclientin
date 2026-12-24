package jldlc.internal;

public final class ClickZone {
   private final float x;
   private final float y;
   private final float width;
   private final float height;
   private final Runnable leftClick;
   private final Runnable rightClick;

   public ClickZone(float x, float y, float w, float h, Runnable left, Runnable right) {
      this.x = x;
      this.y = y;
      this.width = w;
      this.height = h;
      this.leftClick = left;
      this.rightClick = right;
   }

   public float x() {
      return this.x;
   }

   public float y() {
      return this.y;
   }

   public float w() {
      return this.width;
   }

   public float h() {
      return this.height;
   }

   public Runnable left() {
      return this.leftClick;
   }

   public Runnable right() {
      return this.rightClick;
   }
}
