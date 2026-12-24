package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import java.awt.Color;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWKeyCallbackI;

public final class GuiPaintSelfTest {
   private static final String[] alertModules = new String[]{
      "AutoSprint", "NoJumpDelay", "ItemPhysics"
   };
   private static String savedPreset;
   private static String savedAccent;
   private static double savedVolume;
   private static NarratorStatus savedNarrator;
   private static Object narratorAfterHotkey;
   private static Entity aimDummy;
   private static float yawBeforeAim;

   private GuiPaintSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      Screen screen2 = arg.screen;
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      switch (i) {
         case 1:
            savedPreset = ThemeManager.PRESET.get();
            savedAccent = ThemeManager.ACCENT.get();
            openGuiTab(arg, "Render");
            break;
         case 30:
            screenshot(arg, "p01-render");
            break;
         case 31:
            scrollGui(screen2, 330.0F, 200.0F, -14.0);
            break;
         case 50:
            screenshot(arg, "p02-render-bottom");
            break;
         case 51:
            openGuiTab(arg, "Theme");

            for (Object obj6 : staticList("themeCards")) {
               collapseCard(obj6);
            }
            break;
         case 70:
            screenshot(arg, "p03-theme-folded");
            break;
         case 71:
            Object obj5 = findCard("themeCards", "Custom theme");
            clickGui(screen2, floatValue(obj5, "x") + 30.0F, floatValue(obj5, "y") + 12.0F, 0);
            break;
         case 90:
            screenshot(arg, "p04-custom-open");
            break;
         case 91:
            Object obj4 = colorsRow();
            clickGui(screen2, floatValue(obj4, "x") + 30.0F, floatValue(obj4, "y") + 2.0F + 32.0F + 8.0F, 0);
            break;
         case 104:
            Object obj3 = colorsRow();
            float f2 = floatValue(obj3, "x");
            float f3 = floatValue(obj3, "w");
            float f4 = floatValue(obj3, "y") + 2.0F + 48.0F + 4.0F;
            float f5 = f3 - 30.0F;
            clickGui(screen2, f2 + f5 + 6.0F + 4.5F, f4 + 34.72F, 0);
            screen2.mouseReleased(new MouseButtonEvent(0.0, 0.0, new MouseButtonInfo(0, 0)));
            clickGui(screen2, f2 + f5 * 0.55F, f4 + 40.32F, 0);
            screen2.mouseReleased(new MouseButtonEvent(0.0, 0.0, new MouseButtonInfo(0, 0)));
            setPaintColor("MENU_PAINTS", 15, -34215);
            break;
         case 122:
            screenshot(arg, "p05-color-editor");
            System.out
               .println(
                  "paint preset="
                     + ThemeManager.PRESET.get()
                     + " card="
                     + hexColor(ThemeManager.card)
                     + " accent="
                     + hexColor(ThemeManager.accent())
               );
            break;
         case 123:
            ((EnumSetting)staticField(ThemeManager.class, "PAINT")).set("HUD");
            setPaintColor("HUD_PAINTS", 0, -14019520);
            setPaintColor("HUD_PAINTS", 1, -5900);
            setPaintColor("HUD_PAINTS", 4, -10556716);
            break;
         case 140:
            screenshot(arg, "p06-hud-colors-menu");
            break;
         case 141:
            arg.setScreen(null);
            break;
         case 160:
            screenshot(arg, "p07-hud-colors-game");
            System.out
               .println(
                  "paint menu colours outside the HUD: window="
                     + hexColor(ThemeManager.window)
                     + " accent="
                     + hexColor(ThemeManager.accent())
               );
            break;
         case 161:
            for (String text2 : new String[]{alertModules[0], alertModules[1]}) {
               module.getByName(text2).toggle();
            }
            break;
         case 170:
            screenshot(arg, "p08-alerts-two");
            break;
         case 171:
            module.getByName(alertModules[2]).toggle();
            break;
         case 180:
            screenshot(arg, "p09-alerts-three");
            break;
         case 185:
            long l2 = arg.getWindow().handle();
            GLFWKeyCallback gLFWKeyCallback = GLFW.glfwSetKeyCallback(l2, null);
            GLFW.glfwSetKeyCallback(l2, gLFWKeyCallback);
            savedNarrator = (NarratorStatus)arg.options.narrator().get();
            gLFWKeyCallback.invoke(l2, 66, 48, 1, 2);
            gLFWKeyCallback.invoke(l2, 66, 48, 0, 2);
            break;
         case 190:
            narratorAfterHotkey = arg.options.narrator().get();
            long l = arg.getWindow().handle();
            GLFWKeyCallbackI gLFWKeyCallbackI = (GLFWKeyCallbackI)staticField(NarratorKeyInterceptor.class, "original");
            gLFWKeyCallbackI.invoke(l, 66, 48, 1, 2);
            gLFWKeyCallbackI.invoke(l, 66, 48, 0, 2);
            break;
         case 195:
            Object obj2 = arg.options.narrator().get();
            arg.options.narrator().set(savedNarrator);
            System.out
               .println(
                  "paint ctrl+b: narrator "
                     + savedNarrator
                     + ", after Ctrl+B "
                     + narratorAfterHotkey
                     + ", game callback alone "
                     + obj2
                     + " (narrator available="
                     + arg.getNarrator().isActive()
                     + ", hotkey option="
                     + arg.options.narratorHotkey().get()
                     + ")"
               );
            System.out.println("paint pauseOnLostFocus=" + arg.options.pauseOnLostFocus);
            arg.setWindowActive(false);
            break;
         case 225:
            System.out
               .println(
                  "paint focus lost 1.5 s: screen="
                     + (arg.screen == null ? "none" : arg.screen.getClass().getSimpleName())
               );
            arg.setWindowActive(true);
            break;
         case 230:
            screenshot(arg, "p10-alerts-gone");
            break;
         case 231:
            Module module3 = module.getByName("ClientSounds");
            module3.setEnabled(true);
            savedVolume = (Double)arg.options.getSoundSourceOptionInstance(SoundSource.MASTER).get();
            arg.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            Files.write(SoundFileStore.dir().resolve("Hero.wav"), sineWav(660.0, 0.4));
            SoundFileStore.scan();
            break;
         case 232:
         case 238:
         case 244:
         case 250:
         case 256:
         case 262:
         case 268:
            int i2 = (i - 232) / 6;
            String[] texts = new String[]{
               "Celestial",
               "Twinkle",
               "Bubble",
               "Celestial",
               "Twinkle",
               "Bubble",
               "Celestial"
            };
            ClientSoundPlayer.play(texts[i2], i2 % 2 == 0, 0.6F);
            break;
         case 235:
         case 241:
         case 247:
         case 253:
         case 259:
         case 265:
         case 271:
         case 277:
            System.out
               .println(
                  "paint sound (master "
                     + arg.options.getSoundSourceOptionInstance(SoundSource.MASTER).get()
                     + "): "
                     + ClientSoundPlayer.report()
               );
            break;
         case 274:
            ClientSoundPlayer.play("Hero", true, 0.6F);
            System.out
               .println(
                  "paint sound files: "
                     + SoundFileStore.extras()
                     + " toggle list: "
                     + ((EnumSetting)findSetting(module.getByName("ClientSounds"), "Toggle")).getModes()
               );
            break;
         case 280:
            arg.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(savedVolume);
            arg.player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
            float f = arg.player.getYRot();
            Vec3 vec2 = Vec3.directionFromRotation(0.0F, f + 180.0F).scale(3.0);
            RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), "Behind"));
            otherClientPlayer.snapTo(
               arg.player.getX() + vec2.x, arg.player.getY(), arg.player.getZ() + vec2.z, f, 0.0F
            );
            arg.level.addEntity(otherClientPlayer);
            aimDummy = otherClientPlayer;
            Module module4 = module.getByName("AimAssist");
            ((NumberSetting)findSetting(module4, "FOV")).set(360.0);
            module4.setEnabled(true);
            yawBeforeAim = f;
            break;
         case 330:
            Vec3 vec = aimDummy.position().subtract(arg.player.position());
            double d2 = Math.toDegrees(Math.atan2(vec.z, vec.x)) - 90.0;
            double d3 = Math.abs(Mth.wrapDegrees(d2 - arg.player.getYRot()));
            double d = Math.abs(Mth.wrapDegrees(d2 - yawBeforeAim));
            System.out
               .println(
                  "paint aim360: "
                     + Math.round(d)
                     + "° off before, "
                     + Math.round(d3)
                     + "° off after 2.5 s (focused="
                     + arg.isWindowActive()
                     + ", cursor locked="
                     + arg.mouseHandler.isMouseGrabbed()
                     + ")"
               );
            screenshot(arg, "p11-aim360");
            break;
         case 331:
            Module module2 = module.getByName("AimAssist");
            module2.setEnabled(false);
            ((NumberSetting)findSetting(module2, "FOV")).reset();
            if (aimDummy != null) {
               arg.level.removeEntity(aimDummy.getId(), RemovalReason.DISCARDED);
            }

            for (String text : alertModules) {
               module.getByName(text).toggle();
            }

            EnumSetting enumSetting = (EnumSetting)staticField(ThemeManager.class, "PAINT");
            Method method = ThemeManager.class.getDeclaredMethod("resetCustom");
            method.setAccessible(true);
            enumSetting.set("HUD");
            method.invoke(null);
            enumSetting.set("Menu");
            method.invoke(null);
            ThemeManager.PRESET.set(savedPreset);
            ThemeManager.ACCENT.set(savedAccent);
            MenuSettingsStore.save();
            break;
         case 332:
            openGuiTab(arg, "Misc");
            break;
         case 334:
            Object obj = ((Map)staticField(ClickGuiScreen.class, "CARDS")).get(module.getByName("ClientSounds"));
            Field field = obj.getClass().getDeclaredField("collapsed");
            field.setAccessible(true);
            field.setBoolean(obj, false);
            break;
         case 350:
            screenshot(arg, "p12-client-sounds");
            break;
         case 351:
            arg.setScreen(null);
            Files.deleteIfExists(SoundFileStore.dir().resolve("Hero.wav"));
            SoundFileStore.scan();
            break;
         case 360:
            return true;
      }

      return false;
   }

   private static void openGuiTab(Minecraft arg, String string) throws Exception {
      ((Map)staticField(ClickGuiScreen.class, "SCROLLS")).clear();

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field = ClickGuiScreen.class.getDeclaredField(text);
         field.setAccessible(true);
         field.setFloat(null, Float.NaN);
      }

      Field field2 = ClickGuiScreen.class.getDeclaredField("tabKey");
      field2.setAccessible(true);
      field2.set(null, string);
      arg.setScreen(new ClickGuiScreen());
   }

   private static List<?> staticList(String string) throws Exception {
      return (List<?>)staticField(ClickGuiScreen.class, string);
   }

   private static Object findCard(String string, String string2) throws Exception {
      for (Object obj : staticList(string)) {
         if (string2.equals(fieldValue(obj, "title"))) {
            return obj;
         }
      }

      throw new IllegalStateException("no card " + string2);
   }

   private static void collapseCard(Object object) throws Exception {
      Field field = object.getClass().getDeclaredField("collapsed");
      field.setAccessible(true);
      field.setBoolean(object, true);
      Object obj = fieldValue(object, "expand");
      obj.getClass().getMethod("set", float.class).invoke(obj, 0.0F);
   }

   private static Object colorsRow() throws Exception {
      for (Object obj : (List)fieldValue(findCard("themeCards", "Custom theme"), "rows")) {
         if (obj.getClass().getSimpleName().equals("ColorsRow")) {
            return obj;
         }
      }

      throw new IllegalStateException("no colours row");
   }

   private static void setPaintColor(String string, int i, int j) throws Exception {
      Object obj = Array.get(staticField(ThemeManager.class, string), i);
      float[] fs = Color.RGBtoHSB(j >> 16 & 0xFF, j >> 8 & 0xFF, j & 0xFF, null);
      Method method = ThemeManager.class
         .getDeclaredMethod("setPaint", obj.getClass(), int.class, float.class, float.class, float.class);
      method.setAccessible(true);
      method.invoke(null, obj, j, fs[0], fs[1], fs[2]);
   }

   private static void clickGui(Screen arg, float f, float g, int i) throws Exception {
      float f2 = floatValue(arg, "originX");
      float f3 = floatValue(arg, "originY");
      float f4 = floatValue(arg, "scale");
      arg.mouseClicked(new MouseButtonEvent(f2 + f * f4, f3 + g * f4, new MouseButtonInfo(i, 0)), false);
   }

   private static void scrollGui(Screen arg, float f, float g, double d) throws Exception {
      float f2 = floatValue(arg, "originX");
      float f3 = floatValue(arg, "originY");
      float f4 = floatValue(arg, "scale");
      arg.mouseScrolled(f2 + f * f4, f3 + g * f4, 0.0, d);
   }

   private static byte[] sineWav(double d, double e) {
      char ch = '뮀';
      int i = (int)(ch * e);
      ByteBuffer byteBuffer = ByteBuffer.allocate(44 + i * 2).order(ByteOrder.LITTLE_ENDIAN);
      byteBuffer.put("RIFF".getBytes()).putInt(36 + i * 2).put("WAVE".getBytes());
      byteBuffer.put("fmt ".getBytes())
         .putInt(16)
         .putShort((short)1)
         .putShort((short)1)
         .putInt(ch)
         .putInt(ch * 2)
         .putShort((short)2)
         .putShort((short)16);
      byteBuffer.put("data".getBytes()).putInt(i * 2);

      for (int i2 = 0; i2 < i; i2++) {
         byteBuffer.putShort((short)(Math.sin((Math.PI * 2) * d * i2 / ch) * 12000.0 * (1.0 - (double)i2 / i)));
      }

      return byteBuffer.array();
   }

   private static Object staticField(Class<?> class_, String string) throws Exception {
      Field field = class_.getDeclaredField(string);
      field.setAccessible(true);
      return field.get(null);
   }

   private static Object fieldValue(Object object, String string) throws Exception {
      for (Class clazz = object.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
         try {
            Field field = clazz.getDeclaredField(string);
            field.setAccessible(true);
            return field.get(object);
         } catch (NoSuchFieldException noSuchFieldException) {
         }
      }

      throw new NoSuchFieldException(string);
   }

   private static float floatValue(Object object, String string) throws Exception {
      return ((Number)fieldValue(object, string)).floatValue();
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting2 : module.getSettings()) {
         if (setting2.getName().equals(string)) {
            return setting2;
         }
      }

      throw new IllegalStateException("no setting " + string);
   }

   private static String hexColor(int i) {
      return String.format("%08X", i);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out
         .println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> System.out.println("" + argx.getString())
      );
   }
}
