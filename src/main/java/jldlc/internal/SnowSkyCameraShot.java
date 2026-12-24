package jldlc.internal;

public final class SnowSkyCameraShot {
   public final int at;
   public final String name;
   public final long time;
   public final float yaw;
   public final float pitch;
   public final boolean on;
   public final String extra;

   SnowSkyCameraShot(int i, String string, long l, float f, float g, boolean bl) {
      this(i, string, l, f, g, bl, "");
   }

   public SnowSkyCameraShot(int at, String name, long time, float yaw, float pitch, boolean on, String extra) {
      this.at = at;
      this.name = name;
      this.time = time;
      this.yaw = yaw;
      this.pitch = pitch;
      this.on = on;
      this.extra = extra;
   }

   public int at() {
      return this.at;
   }

   public String name() {
      return this.name;
   }

   public long time() {
      return this.time;
   }

   public float yaw() {
      return this.yaw;
   }

   public float pitch() {
      return this.pitch;
   }

   public boolean on() {
      return this.on;
   }

   public String extra() {
      return this.extra;
   }
}
