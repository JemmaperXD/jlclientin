package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.WheelScreen;
import jldlc.modules.Module;
import java.lang.reflect.Method;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.lwjgl.glfw.GLFW;

public final class ShaderSkySelfTest {
   private static final String[] skyModes = new String[]{
      "Aurora",
      "Nebula",
      "Galaxy",
      "Sunset",
      "Clouds"
   };
   private static final int gxh = 40;
   private static final int skyPhaseEnd = 40 + skyModes.length * 40 + 80;
   private static String pendingShot;
   private static int shotTick = -1;
   private static String savedBackground;

   private ShaderSkySelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      Module module = getModule("ShaderSky");
      Module module2 = getModule("AutoSwap");
      Module module3 = getModule("ServerHelper");
      if (i == shotTick) {
         screenshot(arg, "sky-" + pendingShot);
      }

      if (i == 1) {
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "time set 6000");
         sendCommand(arg, "weather clear");
         sendCommand(arg, "gamerule doDaylightCycle false");
         sendCommand(arg, "clear @s");
      } else if (i == 20) {
         lookAndShot(arg, 0.0F, -8.0F, "vanilla", i);
      } else if (i >= 40 && i < skyPhaseEnd - 80) {
         int i2 = (i - 40) / 40;
         int i3 = (i - 40) % 40;
         if (i3 == 0) {
            ((EnumSetting)findSetting(module, "Sky")).set(skyModes[i2]);
            module.setEnabled(true);
            SkyShaderRenderer.timing(true);
            lookAndShot(arg, 0.0F, -12.0F, skyModes[i2].toLowerCase(), i);
         } else if (i3 == 12) {
            SkyShaderRenderer.gpuMillis();
         } else if (i3 == 24) {
            System.out
               .println(
                  "sky "
                     + skyModes[i2]
                     + " gpu "
                     + SkyShaderRenderer.gpuMillis()
                     + " ms @ "
                     + arg.getFps()
                     + " fps"
               );
            lookAndShot(arg, 140.0F, -50.0F, skyModes[i2].toLowerCase() + "-up", i);
         }
      } else if (i == skyPhaseEnd - 75) {
         ((EnumSetting)findSetting(module, "Sky")).set("Nebula");
         ((NumberSetting)findSetting(module, "Horizon blend")).set(0.0);
         lookAndShot(arg, 0.0F, -12.0F, "debug-noblend", i);
      } else if (i == skyPhaseEnd - 60) {
         ((NumberSetting)findSetting(module, "Horizon blend")).set(1.0);
         ((BoolSetting)findSetting(module, "Hide clouds")).set(false);
         lookAndShot(arg, 0.0F, -12.0F, "debug-clouds", i);
      } else if (i == skyPhaseEnd - 45) {
         ((BoolSetting)findSetting(module, "Hide clouds")).set(true);
         lookAndShot(arg, 0.0F, -12.0F, "debug-blend", i);
      } else if (i == skyPhaseEnd - 30) {
         lookAndShot(arg, 0.0F, -88.0F, "debug-zenith", i);
      } else if (i == skyPhaseEnd - 15) {
         ((EnumSetting)findSetting(module, "Sky")).set("Sunset");
         lookAndShot(arg, 180.0F, -10.0F, "sunset-sun", i);
      } else if (i == skyPhaseEnd) {
         SkyShaderRenderer.timing(false);
         ((EnumSetting)findSetting(module, "Sky")).set("Aurora");
         lookAndShot(arg, 0.0F, 0.0F, "horizon", i);
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "item replace entity @s inventory.3 with minecraft:totem_of_undying");
         sendCommand(
            arg,
            "item replace entity @s inventory.4 with minecraft:totem_of_undying[minecraft:enchantment_glint_override=true,minecraft:custom_name='Талисман Крушителя']"
         );
         sendCommand(
            arg,
            "item replace entity @s inventory.5 with minecraft:player_head[minecraft:custom_name='Сфера Хаоса']"
         );
         sendCommand(
            arg,
            "item replace entity @s inventory.9 with minecraft:phantom_membrane[minecraft:custom_name='Божья аура'] 12"
         );
         sendCommand(
            arg,
            "item replace entity @s inventory.10 with minecraft:netherite_scrap[minecraft:custom_name='Трапка'] 7"
         );
         sendCommand(
            arg,
            "item replace entity @s inventory.11 with minecraft:dried_kelp[minecraft:custom_name='Пласт'] 20"
         );
         sendCommand(
            arg,
            "item replace entity @s inventory.12 with minecraft:sugar[minecraft:custom_name='Явная пыль'] 3"
         );
         sendCommand(
            arg,
            "item replace entity @s inventory.13 with minecraft:ender_eye[minecraft:custom_name='Дезориентация'] 2"
         );
         sendCommand(arg, "item replace entity @s hotbar.4 with minecraft:wind_charge 16");
         sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
      } else if (i == skyPhaseEnd + 15) {
         module2.setEnabled(true);
         arg.setScreen(new WheelScreen((WheelPage)module2, -1));
         scheduleShot("wheel-free", i);
      } else if (i == skyPhaseEnd + 30) {
         Method method = WheelScreen.class.getDeclaredMethod("edit", int.class);
         method.setAccessible(true);
         method.invoke(arg.screen, 1);
         scheduleShot("wheel-panel", i);
      } else if (i == skyPhaseEnd + 45) {
         Inventory playerInventory = arg.player.getInventory();
         WheelPage ivw2 = (WheelPage)module2;
         ivw2.assign(0, playerInventory.getItem(12));
         ivw2.assign(1, playerInventory.getItem(13));
         ivw2.assign(2, playerInventory.getItem(14));
         arg.setScreen(new WheelScreen(ivw2, -1));
         scheduleShot("wheel-filled", i);
      } else if (i == skyPhaseEnd + 49) {
         moveCursor(arg, 0.5F, 0.32F);
      } else if (i == skyPhaseEnd + 60) {
         ((WheelPage)module2).pick(2);
         arg.setScreen(null);
      } else if (i == skyPhaseEnd + 70) {
         System.out
            .println(
               "sky wheel swap: offhand="
                  + arg.player.getOffhandItem().getHoverName().getString()
                  + (
                     arg.player.getOffhandItem().getHoverName().getString().contains("Сфера")
                        ? " PASS"
                        : " FAIL"
                  )
            );
         module3.setEnabled(true);
         KeybindSetting keybindSetting = (KeybindSetting)findSetting(module3, "Item wheel");
         keybindSetting.set(72);
         module3.onKey(arg, 72);
         scheduleShot("wheel-helper", i);
      } else if (i == skyPhaseEnd + 74) {
         moveCursor(arg, 0.62F, 0.42F);
      } else if (i == skyPhaseEnd + 85) {
         arg.setScreen(null);
         ((KeybindSetting)findSetting(module3, "Item wheel")).set(-1);
         module3.setEnabled(false);
         module2.setEnabled(false);
         savedBackground = WallpaperManager.selected();
         WallpaperManager.select("sky:aurora");
         arg.setScreen(new ClickGuiScreen());
         scheduleShot("menu-aurora", i + 10);
      } else if (i == skyPhaseEnd + 110) {
         WallpaperManager.select("sky:nebula");
         scheduleShot("menu-nebula", i);
      } else if (i == skyPhaseEnd + 125) {
         WallpaperManager.select("sky:sunset");
         scheduleShot("menu-sunset", i);
      } else if (i == skyPhaseEnd + 140) {
         WallpaperManager.select("builtin:sakura-night");
         scheduleShot("menu-photo", i + 15);
      } else if (i == skyPhaseEnd + 170) {
         scheduleShot("menu-photo-later", i);
      } else if (i == skyPhaseEnd + 185) {
         WallpaperManager.select(savedBackground);
         arg.setScreen(null);
         module.setEnabled(false);
         sendCommand(arg, "gamerule doDaylightCycle true");
         sendCommand(arg, "gamemode creative");
         return true;
      }

      return false;
   }

   private static void lookAndShot(Minecraft arg, float f, float g, String string, int i) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
      scheduleShot(string, i);
   }

   private static void scheduleShot(String string, int i) {
      pendingShot = string;
      shotTick = i + 10;
   }

   private static void moveCursor(Minecraft arg, float f, float g) {
      int[] is = new int[1];
      int[] is2 = new int[1];
      GLFW.glfwGetWindowSize(arg.getWindow().handle(), is, is2);
      GLFW.glfwSetCursorPos(arg.getWindow().handle(), is[0] * f, is2[0] * g);
   }

   private static Module getModule(String string) {
      Module module2 = Jldlc.getInstance().getModuleManager().getByName(string);
      if (module2 == null) {
         throw new IllegalStateException("no module " + string);
      } else {
         return module2;
      }
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out
         .println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
