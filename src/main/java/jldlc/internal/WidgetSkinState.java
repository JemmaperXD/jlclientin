package jldlc.internal;

public final class WidgetSkinState {
   final float born = MenuSceneRenderer.clock();
   final float delay;
   final SmoothDamp hover = new SmoothDamp(13.0F);
   float pressAt = -10.0F;
   float px;
   boolean down;

   WidgetSkinState(float f) {
      this.delay = f;
   }
}
