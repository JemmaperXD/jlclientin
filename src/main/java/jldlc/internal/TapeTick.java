package jldlc.internal;

public final class TapeTick {
   public int flags;
   public float yaw;
   public float pitch;
   public float eyeX;
   public float eyeY;
   public float eyeZ;
   public float cooldown;
   public int presses;
   public int hitId;
   public float hitU;
   public float hitV;
   public int[] ids = new int[0];
   public float[] boxes = new float[0];

   public int count() {
      return this.ids.length;
   }

   public int indexOf(int i) {
      for (int i2 = 0; i2 < this.ids.length; i2++) {
         if (this.ids[i2] == i) {
            return i2;
         }
      }

      return -1;
   }
}
