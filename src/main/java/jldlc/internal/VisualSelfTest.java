package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.render.TargetESP;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class VisualSelfTest {
   private static final List<Player> fakePlayers = new ArrayList<>();
   private static Player targetPlayer;
   private static final int hfl = 80;
   private static final String[] perfModes = new String[]{
      "off",
      "all on",
      "off",
      "shaders",
      "off",
      "all but shaders",
      "off",
      "all on"
   };
   private static final String[] perfModules = new String[]{
      "TargetESP",
      "ItemESP",
      "ItemPhysics",
      "Predictions",
      "Arrows",
      "BlockOutline",
      "Shaders"
   };
   private static long frameCount;
   private static long perfStartNanos;
   private static boolean hudCounterRegistered;

   private VisualSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      TargetESP targetESP = (TargetESP)module.getByName("TargetESP");
      switch (i) {
         case 1:
            sendCommand(arg, "gamemode creative");
            sendCommand(arg, "time set 6000");
            sendCommand(arg, "weather clear");
            setLook(arg, 0.0F, 8.0F);
            targetPlayer = spawnFakePlayer(arg, "Dream", 3.2, 0.0);
            targetPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
            TargetESP.onAttack(targetPlayer);
            targetESP.mode.set("Ghosts");
            targetESP.setEnabled(true);
            HudManager.TARGET.enabled.set(false);
            break;
         case 22:
            snapshot(arg, "v01-esp-ghosts");
            break;
         case 23:
            targetESP.mode.set("Sparkles");
            break;
         case 42:
            snapshot(arg, "v02-esp-sparkles");
            break;
         case 43:
            targetESP.mode.set("Ring");
            break;
         case 56:
            snapshot(arg, "v03-esp-ring");
            break;
         case 63:
            snapshot(arg, "v03b-esp-ring");
            break;
         case 64:
            targetESP.mode.set("Comets");
            break;
         case 80:
            snapshot(arg, "v04-esp-comets");
            break;
         case 81:
            targetESP.mode.set("Lightning");
            break;
         case 90:
            targetPlayer.hurtTime = 10;
            targetPlayer.hurtDuration = 10;
            TargetESP.onAttack(targetPlayer);
            break;
         case 91:
            snapshot(arg, "v05-esp-lightning-hit");
            break;
         case 100:
            snapshot(arg, "v05b-esp-lightning");
            System.out.println("visual esp cpu " + format(TargetESP.cpuMicros()) + " us/frame");
            break;
         case 101:
            targetESP.setEnabled(false);
            HudManager.TARGET.enabled.set(true);
            removeEntity(arg, targetPlayer);
            setModuleEnabled(module, "ItemESP", true);
            setModuleEnabled(module, "ItemPhysics", true);
            sendCommand(
               arg,
               "summon minecraft:item ~1 ~0.5 ~2.5 {Item:{id:\"minecraft:diamond\",count:12},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~-0.8 ~0.5 ~3.2 {Item:{id:\"minecraft:golden_apple\",count:3},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~0.2 ~0.5 ~4.4 {Item:{id:\"minecraft:netherite_sword\",count:1},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~-2 ~0.5 ~5 {Item:{id:\"minecraft:cobblestone\",count:64},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~-2.3 ~0.5 ~5.2 {Item:{id:\"minecraft:cobblestone\",count:64},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~2 ~0.5 ~6 {Item:{id:\"minecraft:ender_pearl\",count:16},PickupDelay:32767}"
            );
            setLook(arg, 0.0F, 38.0F);
            break;
         case 140:
            snapshot(arg, "v06-items");
            break;
         case 141:
            sendCommand(arg, "kill @e[type=item]");
            setModuleEnabled(module, "ItemESP", false);
            arg.player.getInventory().setSelectedSlot(0);
            arg.player.getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 16));
            setModuleEnabled(module, "Predictions", true);
            setLook(arg, 0.0F, -12.0F);
            break;
         case 150:
            snapshot(arg, "v07-pearl-far");
            break;
         case 151:
            setLook(arg, 30.0F, 32.0F);
            break;
         case 160:
            snapshot(arg, "v08-pearl-near");
            break;
         case 161:
            setModuleEnabled(module, "Predictions", false);
            arg.player.getInventory().setItem(0, ItemStack.EMPTY);
            sendCommand(arg, "setblock ~1 ~ ~3 minecraft:stone");
            sendCommand(arg, "setblock ~ ~ ~3 minecraft:oak_log");
            setModuleEnabled(module, "BlockOutline", true);
            lookAt(
               arg,
               new Vec3(
                  Math.floor(arg.player.getX()) + 0.5,
                  Math.floor(arg.player.getY()) + 0.6,
                  Math.floor(arg.player.getZ()) + 3.5
               )
            );
            break;
         case 172:
            snapshot(arg, "v09-outline");
            break;
         case 173:
            setModuleEnabled(module, "BlockOutline", false);
            sendCommand(arg, "setblock ~1 ~ ~3 minecraft:air");
            sendCommand(arg, "setblock ~ ~ ~3 minecraft:air");
            setLook(arg, 0.0F, 8.0F);
            fakePlayers.add(spawnFakePlayer(arg, "Behind", -6.0, 1.0));
            fakePlayers.add(spawnFakePlayer(arg, "Kolya", 3.0, -7.0));
            fakePlayers.add(spawnFakePlayer(arg, "Right", 1.0, 9.0));
            fakePlayers.add(spawnFakePlayer(arg, "Far", 40.0, 25.0));
            FriendList.add("Kolya");
            Module module7 = module.getByName("Arrows");
            ((BoolSetting)findSetting(module7, "Distance")).set(true);
            module7.setEnabled(true);
            break;
         case 185:
            snapshot(arg, "v10-arrows");
            break;
         case 186:
            setModuleEnabled(module, "Arrows", false);

            for (Player player3 : fakePlayers) {
               removeEntity(arg, player3);
            }

            fakePlayers.clear();
            FriendList.remove("Kolya");
            sendCommand(arg, "gamemode survival");
            arg.player.getInventory().setItem(0, new ItemStack(Items.COOKED_BEEF, 8));
            break;
         case 190:
            arg.player.getFoodData().setFoodLevel(11);
            arg.player.getFoodData().setSaturation(4.5F);
            break;
         case 192:
            snapshot(arg, "v11-saturation");
            break;
         case 193:
            sendCommand(arg, "gamemode creative");
            arg.player.getInventory().setItem(0, ItemStack.EMPTY);
            setLook(arg, 35.0F, 4.0F);
            break;
         case 200:
            snapshot(arg, "v12-shaders-off");
            break;
         case 201:
            setModuleEnabled(module, "Shaders", true);
            break;
         case 210:
            snapshot(arg, "v13-shaders-soft");
            break;
         case 211:
            ((EnumSetting)findSetting(module.getByName("Shaders"), "Look")).set("Vivid");
            break;
         case 220:
            snapshot(arg, "v14-shaders-vivid");
            break;
         case 221:
            ((EnumSetting)findSetting(module.getByName("Shaders"), "Look")).set("Soft");
            setModuleEnabled(module, "Shaders", false);
            break;
         case 222:
            Module module6 = module.getByName("Zoom");
            ((EnumSetting)findSetting(module6, "Press")).set("Toggle");
            module6.setEnabled(true);
            module6.onKey(arg, ((KeybindSetting)findSetting(module6, "Key")).get());
            break;
         case 240:
            snapshot(arg, "v15-zoom");
            break;
         case 241:
            Module module5 = module.getByName("Zoom");
            module5.onKey(arg, ((KeybindSetting)findSetting(module5, "Key")).get());
            break;
         case 255:
            Module module4 = module.getByName("Zoom");
            ((EnumSetting)findSetting(module4, "Press")).set("Hold");
            module4.setEnabled(false);
            System.out.println("visual zoom back: fov " + arg.options.fov().get());
            break;
         case 256:
            targetPlayer = spawnFakePlayer(arg, "Dream", 3.2, 0.0);
            setModuleEnabled(module, "FreeCam", true);
            arg.options.keyUp.setDown(true);
            arg.options.keyJump.setDown(true);
            break;
         case 266:
            arg.options.keyUp.setDown(false);
            arg.options.keyJump.setDown(false);
            arg.player.setYRot(arg.player.getYRot() + 180.0F);
            arg.player.setXRot(25.0F);
            break;
         case 276:
            snapshot(arg, "v16-freecam");
            System.out
               .println(
                  "visual freecam: camera "
                     + arg.getCameraEntity().getClass().getSimpleName()
                     + " at "
                     + format(arg.getCameraEntity().getY())
                     + ", player at "
                     + format(arg.player.getY())
               );
            break;
         case 277:
            setModuleEnabled(module, "FreeCam", false);
            break;
         case 280:
            Module module3 = module.getByName("FreeLook");
            ((EnumSetting)findSetting(module3, "Press")).set("Toggle");
            module3.setEnabled(true);
            module3.onKey(arg, ((KeybindSetting)findSetting(module3, "Key")).get());
            break;
         case 283:
            arg.player.setYRot(arg.player.getYRot() + 140.0F);
            break;
         case 295:
            snapshot(arg, "v17-freelook");
            System.out
               .println(
                  "visual freelook: body yaw "
                     + format(arg.player.yBodyRot)
                     + " camera yaw "
                     + format(arg.gameRenderer.getMainCamera().yRot())
               );
            break;
         case 296:
            Module module2 = module.getByName("FreeLook");
            module2.onKey(arg, ((KeybindSetting)findSetting(module2, "Key")).get());
            ((EnumSetting)findSetting(module2, "Press")).set("Hold");
            module2.setEnabled(false);
            removeEntity(arg, targetPlayer);
            break;
         case 300:
            sendCommand(arg, "weather rain");
            setLook(arg, 0.0F, -20.0F);
            break;
         case 330:
            snapshot(arg, "v18-rain");
            break;
         case 331:
            setModuleEnabled(module, "NoRender", true);
            break;
         case 340:
            ((BoolSetting)findSetting(module.getByName("NoRender"), "Rain")).set(true);
            break;
         case 360:
            snapshot(arg, "v19-norender-rain");
            ((BoolSetting)findSetting(module.getByName("NoRender"), "Rain")).set(false);
            sendCommand(arg, "weather clear");
            break;
         case 361:
            openGuiTab(arg, "Render");
            break;
         case 385:
            snapshot(arg, "v20-gui-render");
            break;
         case 386:
            openGuiTab(arg, "Player");
            break;
         case 405:
            snapshot(arg, "v21-gui-player");
            break;
         case 406:
            openGuiTab(arg, "Combat");
            break;
         case 425:
            snapshot(arg, "v22-gui-combat");
            break;
         case 426:
            openGuiTab(arg, "Misc");
            break;
         case 445:
            snapshot(arg, "v23-gui-misc");
            break;
         case 446:
            arg.setScreen(null);
            registerFrameCounter();
            setLook(arg, 0.0F, 12.0F);
            targetPlayer = spawnFakePlayer(arg, "Dream", 3.2, 0.0);
            TargetESP.onAttack(targetPlayer);

            for (int i3 = 0; i3 < 4; i3++) {
               fakePlayers.add(spawnFakePlayer(arg, "P" + i3, 6.0 + i3 * 5, (i3 % 2 == 0 ? -1 : 1) * (4.0 + i3 * 3)));
            }

            sendCommand(
               arg,
               "summon minecraft:item ~1 ~0.5 ~5 {Item:{id:\"minecraft:diamond\",count:12},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~-1 ~0.5 ~6 {Item:{id:\"minecraft:golden_apple\",count:3},PickupDelay:32767}"
            );
            sendCommand(
               arg,
               "summon minecraft:item ~2 ~0.5 ~7 {Item:{id:\"minecraft:cobblestone\",count:64},PickupDelay:32767}"
            );
            sendCommand(arg, "setblock ~ ~ ~6 minecraft:stone");
            arg.player.getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 16));
            targetESP.mode.set("Sparkles");
            break;
         default:
            if (i > 450 && i <= 450 + 80 * perfModes.length) {
               int i2 = (i - 451) / 80;
               int i4 = (i - 451) % 80;
               String text3 = perfModes[i2];
               if (i4 == 0) {
                  for (String text2 : perfModules) {
                     boolean flag = text2.equals("Shaders");
                     setModuleEnabled(
                        module,
                        text2,
                        text3.equals("all on")
                           || text3.equals("shaders") && flag
                           || text3.equals("all but shaders") && !flag
                     );
                  }

                  TargetESP.cpuMicros();
               } else if (i4 == 20) {
                  frameCount = 0L;
                  perfStartNanos = System.nanoTime();
               } else if (i4 == 79) {
                  double d = (System.nanoTime() - perfStartNanos) / 1.0E9;
                  double d2 = d * 1000.0 / Math.max(1L, frameCount);
                  System.out
                     .println(
                        "visual cost "
                           + text3
                           + ": "
                           + format(d2)
                           + " ms/frame ("
                           + Math.round(frameCount / d)
                           + " fps), ESP cpu "
                           + format(TargetESP.cpuMicros())
                           + " us/frame"
                     );
               }
            } else if (i > 450 + 80 * perfModes.length) {
               for (String text : perfModules) {
                  setModuleEnabled(module, text, false);
               }

               removeEntity(arg, targetPlayer);

               for (Player player2 : fakePlayers) {
                  removeEntity(arg, player2);
               }

               fakePlayers.clear();
               sendCommand(arg, "kill @e[type=item]");
               sendCommand(arg, "setblock ~ ~ ~6 minecraft:air");
               arg.player.getInventory().setItem(0, ItemStack.EMPTY);
               MenuSettingsStore.save();
               return true;
            }
      }

      return false;
   }

   private static void registerFrameCounter() {
      if (!hudCounterRegistered) {
         hudCounterRegistered = true;
         HudRenderCallback.EVENT.register((HudRenderCallback)(arg, arg2) -> frameCount++);
      }
   }

   private static void setModuleEnabled(ModuleManager moduleManager, String string, boolean bl) {
      moduleManager.getByName(string).setEnabled(bl);
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void setLook(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
   }

   private static void lookAt(Minecraft arg, Vec3 arg2) {
      Vec3 vec = arg2.subtract(arg.player.getEyePosition());
      setLook(
         arg,
         (float)Math.toDegrees(Math.atan2(-vec.x, vec.z)),
         (float)(-Math.toDegrees(Math.atan2(vec.y, Math.hypot(vec.x, vec.z))))
      );
   }

   private static Player spawnFakePlayer(Minecraft arg, String string, double d, double e) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = new Vec3(0.0, 0.0, 1.0);
      Vec3 vec2 = new Vec3(-1.0, 0.0, 0.0);
      Vec3 vec3 = arg.player.position().add(vec.scale(d)).add(vec2.scale(e));
      otherClientPlayer.snapTo(vec3.x, arg.player.getY(), vec3.z, 180.0F, 0.0F);
      otherClientPlayer.setYBodyRot(180.0F);
      otherClientPlayer.setYHeadRot(180.0F);
      otherClientPlayer.yBodyRotO = 180.0F;
      otherClientPlayer.yHeadRotO = 180.0F;
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static void removeEntity(Minecraft arg, Entity arg2) {
      if (arg2 != null) {
         arg.level.removeEntity(arg2.getId(), RemovalReason.DISCARDED);
      }
   }

   private static void openGuiTab(Minecraft arg, String string) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, string);
      Field field2 = ClickGuiScreen.class.getDeclaredField("SCROLLS");
      field2.setAccessible(true);
      ((Map)field2.get(null)).clear();

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field3 = ClickGuiScreen.class.getDeclaredField(text);
         field3.setAccessible(true);
         field3.setFloat(null, Float.NaN);
      }

      arg.setScreen(new ClickGuiScreen());
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static String format(double d) {
      return String.format(Locale.ROOT, "%.2f", d);
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out.println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
