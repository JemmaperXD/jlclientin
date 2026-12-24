package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

public final class AimAssistSelfTest {
   private static final int ezp = 1200;
   private static final int ezq = 300;
   private static final Field mouseActiveField = MappedFieldAccess.find(
      MouseHandler.class,
      "net.minecraft.class_312",
      "field_1783",
      "Z"
   );
   private static final Field windowActiveField = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_1695",
      "Z"
   );
   private static final Random random = new Random(5L);
   private static final List<Double> turnSteps = new ArrayList<>();
   private static double anchorX;
   private static double anchorY;
   private static double anchorZ;
   private static int phase;
   private static int phaseStartTick;
   private static int turnTimer;
   private static int turnsTotal;
   private static int acquired;
   private static int acquireDelaySum;
   private static int ticksSinceTurn;
   private static boolean acquiredThisTurn;
   private static int offGridCount;
   private static int sampleCount;
   private static double maxTurn;
   private static double turnedWhileOff;
   private static boolean hasPrevRotation;
   private static float lastYaw;
   private static float lastPitch;
   private static boolean turnIssued;

   private AimAssistSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      LocalPlayer player = arg.player;
      forceActive(arg);
      if (i == 1) {
         setup(arg, player);
         return false;
      } else if (i < 60) {
         return false;
      } else {
         moveTargets(arg, i);
         int i2 = i - phaseStartTick;
         switch (phase) {
            case 0:
               configureAim(true, false);
               aimAssistModule().setEnabled(true);
               nextPhase(i);
               break;
            case 1:
               aimWithTurns(arg, player);
               if (i2 >= 1200) {
                  nextPhase(i);
                  configureAim(false, false);
                  hasPrevRotation = false;
               }
               break;
            case 2:
               measureDrift(arg, player, i2);
               if (i2 >= 300) {
                  nextPhase(i);
                  configureAim(true, false);
                  sendCommand(arg, "effect give @e[type=minecraft:husk] invisibility infinite 0 true");
                  hasPrevRotation = false;
               }
               break;
            case 3:
               measureDrift(arg, player, i2);
               if (i2 >= 300) {
                  return report();
               }
               break;
            default:
               return true;
         }

         return false;
      }
   }

   private static void setup(Minecraft arg, LocalPlayer arg2) {
      arg.options.pauseOnLostFocus = false;
      long l2 = arg.getWindow().handle();
      GLFW.glfwSetCursorPosCallback(l2, (l, d, e) -> {});
      GLFW.glfwSetMouseButtonCallback(l2, (l, i, j, k) -> {});
      anchorX = Math.floor(arg2.getX()) + 0.5;
      anchorY = Math.floor(arg2.getY());
      anchorZ = Math.floor(arg2.getZ()) + 0.5;
      sendCommand(arg, "gamemode survival");
      sendCommand(arg, "time set noon");
      sendCommand(arg, "gamerule doMobSpawning false");
      sendCommand(arg, "kill @e[type=!player]");
      sendCommand(arg, "effect give @s resistance infinite 255 true");
      sendCommand(arg, "effect give @s saturation infinite 255 true");
      sendCommand(arg, "fill ~-12 ~-1 ~-12 ~12 ~-1 ~12 minecraft:smooth_stone");
      sendCommand(arg, "fill ~-12 ~ ~-12 ~12 ~5 ~12 minecraft:air");
      sendCommand(arg, "clear @s");
      sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
      sendCommand(arg, String.format(Locale.ROOT, "tp @s %.1f %.1f %.1f 0 0", anchorX, anchorY, anchorZ));

      for (int i2 = 0; i2 < 2; i2++) {
         sendCommand(
            arg,
            String.format(
               Locale.ROOT,
               "summon minecraft:husk %.2f %.1f %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,attributes:[{id:\"minecraft:max_health\",base:1024.0}],Health:1024f}",
               anchorX + i2,
               anchorY,
               anchorZ + 3.0
            )
         );
      }

      sendCommand(
         arg,
         "effect give @e[type=minecraft:husk] resistance infinite 4 true"
      );
      arg2.getInventory().setSelectedSlot(0);

      for (String text : new String[]{"TriggerBot", "AutoMace", "AutoSwap"}) {
         Module module = Jldlc.getInstance().getModuleManager().getByName(text);
         if (module != null) {
            module.setEnabled(false);
         }
      }
   }

   private static void moveTargets(Minecraft arg, int i) {
      for (int i2 = 0; i2 < 2; i2++) {
         double d = Math.toRadians(-35.0 + 70.0 * i2 + 25.0 * Math.sin(i * (0.045 + 0.02 * i2) + i2));
         double d2 = 2.8 + 0.45 * Math.sin(i * 0.03 + i2 * 2.0);
         sendCommand(
            arg,
            String.format(
               Locale.ROOT,
               "tp @e[type=minecraft:husk,limit=1,sort=%s] %.3f %.1f %.3f",
               i2 == 0 ? "nearest" : "furthest",
               anchorX - Math.sin(d) * d2,
               anchorY,
               anchorZ + Math.cos(d) * d2
            )
         );
      }
   }

   private static void aimWithTurns(Minecraft arg, LocalPlayer arg2) {
      recordTurnSteps(arg, arg2);
      boolean flag = crosshairOnHusk(arg, arg2);
      if (turnIssued) {
         ticksSinceTurn++;
         if (!acquiredThisTurn && flag) {
            acquiredThisTurn = true;
            acquired++;
            acquireDelaySum = acquireDelaySum + ticksSinceTurn;
         }
      }

      if (--turnTimer <= 0) {
         turnTimer = 30 + random.nextInt(40);
         double d = (random.nextBoolean() ? 1 : -1) * (20.0 + random.nextDouble() * 35.0);
         double d2 = TrainingCoordinator.unit(arg);
         long l = Math.round(d / d2);
         arg2.turn(l * d2 / 0.15, 0.0);
         lastYaw = arg2.getYRot();
         lastPitch = arg2.getXRot();
         turnIssued = true;
         acquiredThisTurn = false;
         ticksSinceTurn = 0;
         turnsTotal++;
      }
   }

   private static void measureDrift(Minecraft arg, LocalPlayer arg2, int i) {
      float f = arg2.getYRot();
      float f2 = arg2.getXRot();
      if (hasPrevRotation && i > 20) {
         turnedWhileOff = turnedWhileOff + (Math.abs(Mth.wrapDegrees(f - lastYaw)) + Math.abs(f2 - lastPitch));
      }

      lastYaw = f;
      lastPitch = f2;
      hasPrevRotation = true;
      if (i == 1) {
         arg2.turn(200.0, 0.0);
      }
   }

   private static void recordTurnSteps(Minecraft arg, LocalPlayer arg2) {
      float f = arg2.getYRot();
      float f2 = arg2.getXRot();
      if (hasPrevRotation) {
         double d = f - lastYaw;
         double d2 = f2 - lastPitch;
         double d3 = TrainingCoordinator.unit(arg);
         double d4 = d / d3;
         sampleCount++;
         if (Math.abs(d4 - Math.rint(d4)) > 0.01 && Math.abs(d) > 1.0E-4) {
            offGridCount++;
         }

         double d5 = Math.hypot(Mth.wrapDegrees(d), d2);
         maxTurn = Math.max(maxTurn, d5);
         if (d5 > 0.5) {
            turnSteps.add(d5);
         }
      }

      lastYaw = f;
      lastPitch = f2;
      hasPrevRotation = true;
   }

   private static boolean crosshairOnHusk(Minecraft arg, LocalPlayer arg2) {
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = vec.add(arg2.getViewVector(1.0F).scale(6.0));

      for (Entity entity : arg.level.entitiesForRendering()) {
         if (entity instanceof Husk) {
            AABB box = entity.getBoundingBox();
            if (box.clip(vec, vec2).isPresent()) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean report() {
      aimAssistModule().setEnabled(false);
      double[] ds = turnSteps.stream().mapToDouble(Double::doubleValue).sorted().toArray();
      String text = ds.length == 0
         ? "none"
         : String.format(
            Locale.ROOT,
            "p50 %.2f p90 %.2f max %.2f",
            ds[ds.length / 2],
            ds[(int)(ds.length * 0.9)],
            ds[ds.length - 1]
         );
      System.out
         .println(
            String.format(
               Locale.ROOT,
               "aim test: acquired %d/%d, entry %.1f ticks, off-grid %d/%d, steps %s, turned while off %.2f°",
               acquired,
               turnsTotal,
               (double)acquireDelaySum / Math.max(1, acquired),
               offGridCount,
               sampleCount,
               text,
               turnedWhileOff
            )
         );
      boolean flag = acquired >= turnsTotal * 0.8 && offGridCount == 0 && maxTurn < 60.0 && turnedWhileOff < 0.5;
      System.out.println("aim test " + (flag ? "PASS" : "FAIL"));
      return true;
   }

   private static void configureAim(boolean bl, boolean bl2) {
      for (Setting setting : aimAssistModule().getSettings()) {
         String text = setting.getName();
         switch (text) {
            case "Mobs":
               ((BoolSetting)setting).set(bl);
               break;
            case "Invisible":
               ((BoolSetting)setting).set(bl2);
               break;
            case "FOV":
               ((NumberSetting)setting).set(180.0);
               break;
            case "Distance":
               ((NumberSetting)setting).set(3.5);
         }
      }
   }

   private static Module aimAssistModule() {
      return Jldlc.getInstance().getModuleManager().getByName("AimAssist");
   }

   private static void nextPhase(int i) {
      phase++;
      phaseStartTick = i;
   }

   private static void forceActive(Minecraft arg) {
      try {
         if (mouseActiveField != null && arg.screen == null) {
            mouseActiveField.setBoolean(arg.mouseHandler, true);
         }

         if (windowActiveField != null) {
            windowActiveField.setBoolean(arg, true);
         }
      } catch (ReflectiveOperationException reflectiveOperationException) {
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
