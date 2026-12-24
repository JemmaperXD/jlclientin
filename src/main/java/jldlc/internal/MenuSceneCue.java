package jldlc.internal;


public final class MenuSceneCue {
   public final int atTick;
   public final String sceneName;
   public final long dayTime;
   public final float yawDeg;
   public final float pitchDeg;
   public final int liftBlocks;
   public final boolean enabled;
   public final String weatherKind;
   public final String qualityLevel;

   MenuSceneCue(int i, String string, long l, float f, float g, int j, boolean bl) {
      this(i, string, l, f, g, j, bl, "clear", SummerSkySelfTest.QUALITY);
   }

   public MenuSceneCue(int i, String string, long l, float f, float g, int j, boolean bl, String string2) {
      this(i, string, l, f, g, j, bl, string2, SummerSkySelfTest.QUALITY);
   }

   public MenuSceneCue(int at, String name, long time, float yaw, float pitch, int lift, boolean on, String weather, String quality) {
      this.atTick = at;
      this.sceneName = name;
      this.dayTime = time;
      this.yawDeg = yaw;
      this.pitchDeg = pitch;
      this.liftBlocks = lift;
      this.enabled = on;
      this.weatherKind = weather;
      this.qualityLevel = quality;
   }

   public int at() {
      return this.atTick;
   }

   public String name() {
      return this.sceneName;
   }

   public long time() {
      return this.dayTime;
   }

   public float yaw() {
      return this.yawDeg;
   }

   public float pitch() {
      return this.pitchDeg;
   }

   public int lift() {
      return this.liftBlocks;
   }

   public boolean on() {
      return this.enabled;
   }

   public String weather() {
      return this.weatherKind;
   }

   public String quality() {
      return this.qualityLevel;
   }
}
