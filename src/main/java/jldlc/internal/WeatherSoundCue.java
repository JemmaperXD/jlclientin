package jldlc.internal;

public final class WeatherSoundCue {
   private final String soundName;
   private final float gainValue;
   private final float dirX;
   private final float dirZ;
   private final float pitchFactor;
   private final float highAmount;
   private final float wetAmount;
   private final long dueTime;

   public WeatherSoundCue(String name, float gain, float x, float z, float pitch, float high, float wet, long due) {
      this.soundName = name;
      this.gainValue = gain;
      this.dirX = x;
      this.dirZ = z;
      this.pitchFactor = pitch;
      this.highAmount = high;
      this.wetAmount = wet;
      this.dueTime = due;
   }

   public String name() {
      return this.soundName;
   }

   public float gain() {
      return this.gainValue;
   }

   public float x() {
      return this.dirX;
   }

   public float z() {
      return this.dirZ;
   }

   public float pitch() {
      return this.pitchFactor;
   }

   public float high() {
      return this.highAmount;
   }

   public float wet() {
      return this.wetAmount;
   }

   public long due() {
      return this.dueTime;
   }
}
