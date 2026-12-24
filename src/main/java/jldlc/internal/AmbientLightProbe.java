package jldlc.internal;

import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.LightLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;

public final class AmbientLightProbe {
   private static float smoothed = -1.0F;
   private static long lastNanos;

   private AmbientLightProbe() {
   }

   public static float daylight(Minecraft arg) {
      try {
         Float num = (Float)arg.gameRenderer.getMainCamera().attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1.0F);
         return num == null ? 1.0F : Math.max(0.0F, Math.min(1.0F, num));
      } catch (RuntimeException runtimeException) {
         return 1.0F;
      }
   }

   public static float boost(Minecraft arg) {
      Double num = (Double)arg.options.gamma().get();
      return num == null ? 0.0F : (float)Math.max(0.0, Math.min(1.0, (num - 1.0) / 5.0));
   }

   public static float light(Minecraft arg) {
      Camera camera = arg.gameRenderer.getMainCamera();
      float f = 0.5F;
      if (arg.level != null && camera.isInitialized()) {
         float f2 = arg.level.getBrightness(LightLayer.SKY, camera.blockPosition()) / 15.0F;
         float f3 = arg.level.getBrightness(LightLayer.BLOCK, camera.blockPosition()) / 15.0F;
         float f4 = daylight(arg);
         f = Math.max(f2 * (0.18F + 0.82F * f4), f3 * 0.75F);
         f = Math.max(f, 0.08F);
         f += (1.0F - f) * boost(arg);
      }

      long l = System.nanoTime();
      float f5 = lastNanos == 0L ? 1.0F : Math.min(1.0F, (float)(l - lastNanos) / 1.0E9F);
      lastNanos = l;
      if (smoothed < 0.0F) {
         smoothed = f;
      } else {
         smoothed = smoothed + (f - smoothed) * (1.0F - (float)Math.exp(-f5 / 0.6F));
      }

      return smoothed;
   }
}
