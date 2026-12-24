package jldlc.internal;

public final class TransitionProgress {
   private final float duration;
   private float progress;
   private boolean movingForward = true;

   public TransitionProgress(float f, float g) {
      this.duration = Math.max(0.001F, f);
      this.progress = g;
   }

   public void update(float f) {
      this.progress = this.progress + (this.movingForward ? f : -f) / this.duration;
      this.progress = EasingFunctions.clamp01(this.progress);
   }

   public void forward() {
      this.movingForward = true;
   }

   public void backward() {
      this.movingForward = false;
   }

   public void restart() {
      this.progress = 0.0F;
      this.movingForward = true;
   }

   public boolean isForward() {
      return this.movingForward;
   }

   public boolean finished() {
      return this.movingForward ? this.progress >= 1.0F : this.progress <= 0.0F;
   }

   public float linear() {
      return this.progress;
   }
}
