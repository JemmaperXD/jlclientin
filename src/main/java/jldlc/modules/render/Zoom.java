package jldlc.modules.render;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.KeyCodes;
import jldlc.internal.OptionOverride;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWScrollCallback;
import org.lwjgl.glfw.GLFWScrollCallbackI;

public class Zoom extends Module {
   private static Zoom instance;
   private final KeybindSetting keySetting = this.add(new KeybindSetting("Key", 67));
   private final EnumSetting pressModeSetting = this.add(new EnumSetting("Press", "Hold", "Hold", "Toggle"));
   private final NumberSetting zoomSetting = this.add(new NumberSetting("Zoom", 4.0, 1.5, 15.0, 0.5).unit("x"));
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 1.0, 0.3, 3.0, 0.1).unit("x"));
   private final BoolSetting scrollSetting = this.add(new BoolSetting("Scroll", true));
   private final BoolSetting slowMouseSetting = this.add(new BoolSetting("Slow mouse", true));
   private final BoolSetting cinematicSetting = this.add(new BoolSetting("Cinematic", false));
   private static final OptionOverride<Double> sensitivityOverride = new OptionOverride<>(arg -> arg.options.sensitivity());
   private static Field fovModifierField;
   private static Field oldFovModifierField;
   private static boolean fovFieldsUnavailable;
   private boolean toggleActive;
   private double targetZoom;
   private double currentZoom = 1.0;
   private long lastNanoTime;
   private boolean fovApplied;
   private boolean savedSmoothCamera;
   private boolean smoothCameraSet;
   private static GLFWScrollCallback scrollCallback;
   private static GLFWScrollCallbackI originalScrollCallback;
   private static long hookedWindow;
   private boolean wasZooming;

   public Zoom() {
      super("Zoom", "Smooth zoom on a key", Category.RENDER);
      instance = this;
      this.targetZoom = this.zoomSetting.get();
   }

   public static boolean zooming() {
      return instance != null && instance.isEnabled() && instance.currentZoom > 1.01;
   }

   @Override
   protected void onDisable() {
      this.toggleActive = false;
      this.currentZoom = 1.0;
      this.restoreFov(Minecraft.getInstance());
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (i == this.keySetting.get() && this.pressModeSetting.is("Toggle")) {
         this.toggleActive = !this.toggleActive;
         this.targetZoom = this.zoomSetting.get();
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.applyZoom(arg);
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      long l = System.nanoTime();
      double d = this.lastNanoTime == 0L ? 0.0 : Math.min(0.1, (l - this.lastNanoTime) / 1.0E9);
      this.lastNanoTime = l;
      boolean flag = this.isZooming(arg);
      if (flag && !this.wasZooming) {
         this.targetZoom = this.zoomSetting.get();
         installScrollHook(arg);
      }

      this.wasZooming = flag;
      double d2 = flag ? this.targetZoom : 1.0;
      double d3 = 1.0 - Math.exp(-d * 13.0 * this.speedSetting.get());
      this.currentZoom = Math.exp(Math.log(this.currentZoom) + (Math.log(d2) - Math.log(this.currentZoom)) * d3);
      if (Math.abs(this.currentZoom - d2) < 0.002) {
         this.currentZoom = d2;
      }

      this.applyZoom(arg);
   }

   private boolean isZooming(Minecraft arg) {
      if (arg.screen == null && arg.player != null) {
         return this.pressModeSetting.is("Toggle") ? this.toggleActive : KeyCodes.isDown(arg, this.keySetting.get());
      } else {
         return this.pressModeSetting.is("Toggle") && this.toggleActive;
      }
   }

   private void applyZoom(Minecraft arg) {
      if (arg.player != null && arg.gameRenderer != null) {
         if (this.currentZoom <= 1.001) {
            this.restoreFov(arg);
         } else if (fovFieldsAvailable()) {
            this.fovApplied = true;
            float f = arg.player
               .getFieldOfViewModifier(arg.options.getCameraType().isFirstPerson(), ((Double)arg.options.fovEffectScale().get()).floatValue());
            float f2 = (float)(f / this.currentZoom);

            try {
               fovModifierField.setFloat(arg.gameRenderer, f2);
               oldFovModifierField.setFloat(arg.gameRenderer, f2);
            } catch (RuntimeException | IllegalAccessException illegalAccessException) {
               fovFieldsUnavailable = true;
            }

            if (this.slowMouseSetting.get() && !OptionOverride.suspended(arg)) {
               Double num = sensitivityOverride.own();
               if (num != null) {
                  double d = num * 0.6 + 0.2;
                  double d2 = d * Math.cbrt(1.0 / this.currentZoom);
                  sensitivityOverride.override(Math.max(0.0, (d2 - 0.2) / 0.6));
               }
            } else {
               sensitivityOverride.release();
            }

            if (this.cinematicSetting.get() && !this.smoothCameraSet) {
               this.savedSmoothCamera = arg.options.smoothCamera;
               arg.options.smoothCamera = true;
               this.smoothCameraSet = true;
            }
         }
      }
   }

   private void restoreFov(Minecraft arg) {
      if (this.fovApplied && arg.player != null && arg.gameRenderer != null && fovFieldsAvailable()) {
         float f = arg.player
            .getFieldOfViewModifier(arg.options.getCameraType().isFirstPerson(), ((Double)arg.options.fovEffectScale().get()).floatValue());

         try {
            fovModifierField.setFloat(arg.gameRenderer, f);
            oldFovModifierField.setFloat(arg.gameRenderer, f);
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
         }
      }

      this.fovApplied = false;
      sensitivityOverride.release();
      if (this.smoothCameraSet) {
         arg.options.smoothCamera = this.savedSmoothCamera;
         this.smoothCameraSet = false;
      }
   }

   private static boolean fovFieldsAvailable() {
      if (fovModifierField == null && !fovFieldsUnavailable) {
         fovModifierField = MappedFieldAccess.find(GameRenderer.class, "net.minecraft.class_757", "field_4019", "F");
         oldFovModifierField = MappedFieldAccess.find(GameRenderer.class, "net.minecraft.class_757", "field_3999", "F");
         fovFieldsUnavailable = fovModifierField == null || oldFovModifierField == null;
      }

      return !fovFieldsUnavailable;
   }

   private static void installScrollHook(Minecraft arg) {
      if (arg.getWindow() != null) {
         long l = arg.getWindow().handle();
         if (hookedWindow != l || scrollCallback == null) {
            try {
               if (scrollCallback == null) {
                  scrollCallback = GLFWScrollCallback.create(Zoom::onScroll);
               }

               GLFWScrollCallback gLFWScrollCallback = GLFW.glfwSetScrollCallback(l, scrollCallback);
               originalScrollCallback = gLFWScrollCallback;
               hookedWindow = l;
            } catch (Throwable throwable) {
               JLog.out
                  .println("[jldlc] wheel hook: " + throwable);
               hookedWindow = l;
            }
         }
      }
   }

   private static void onScroll(long l, double d, double e) {
      Zoom zoom = instance;
      Minecraft client = Minecraft.getInstance();
      if (zoom != null && zoom.isEnabled() && zoom.scrollSetting.get() && client.screen == null && zoom.wasZooming && e != 0.0) {
         zoom.targetZoom = Math.max(1.5, Math.min(40.0, zoom.targetZoom * Math.pow(1.18, e)));
      } else {
         if (originalScrollCallback != null) {
            originalScrollCallback.invoke(l, d, e);
         }
      }
   }
}
