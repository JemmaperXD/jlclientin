package jldlc.internal;

public final class ConfigRowAnimations {
   final SmoothDamp appear = new SmoothDamp(9.0F);
   final SmoothDamp hover = new SmoothDamp(16.0F);
   final SmoothDamp[] buttons = new SmoothDamp[]{new SmoothDamp(18.0F), new SmoothDamp(18.0F), new SmoothDamp(18.0F), new SmoothDamp(18.0F), new SmoothDamp(18.0F)};

   public ConfigRowAnimations() {
   }
}
