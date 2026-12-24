package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.combat.KillAura;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

public final class AuraStandsSelfTest {
   private static final String profileName = System.getenv()
      .getOrDefault("JLDLC_AURA_PROFILE", "AuraTest");
   private static final boolean useProfile1 = "p1".equals(System.getenv("JLDLC_AURA_BRAIN"));
   private static final int fbz = 2400;
   private static final Field yawField = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3941", "F"
   );
   private static final Field pitchField = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3925",
      "F"
   );
   private static final Random random = new Random(7L);
   private static final Set<Integer> simulatedKeys = new HashSet<>();
   private static final List<double[]> auraYawTurns = new ArrayList<>();
   private static final List<double[]> auraPitchTurns = new ArrayList<>();
   private static final List<Double> yawDeltas = new ArrayList<>();
   private static final List<Double> pitchDeltas = new ArrayList<>();
   private static Field mouseActiveField;
   private static Field windowActiveField;
   private static float lastYaw = Float.NaN;
   private static float lastPitch;
   private static int startTick = -1;
   private static int fightTicks;
   private static int onTargetTicks;
   private static int strafeDir;
   private static int strafeTimer;
   private static final AimTargetWindow aimResult = new AimTargetWindow();
   private static double lastAuraYaw = Double.NaN;
   private static int overshootDir;
   private static double yawTravel;
   private static double auraYawTravel;
   private static int overshoots;
   private static Entity target;
   private static int reactionTicks = -1;
   private static final List<Integer> reactionSamples = new ArrayList<>();
   private static int farEngages;

   private AuraStandsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      LocalPlayer player = arg.player;
      if (player == null) {
         return false;
      } else if (i == 1) {
         setup(arg);
         return false;
      } else {
         forceActive(arg);
         if (i < 60) {
            return false;
         } else if (startTick < 0) {
            startTest(arg);
            startTick = i;
            return false;
         } else {
            int i2 = i - startTick;
            simulateMovement(arg, player);
            sampleRotation(arg, player);
            if (i2 >= 2400) {
               report();
               TrainingCoordinator.stop();
               KeyCodes.simulated = null;
               return true;
            } else {
               return false;
            }
         }
      }
   }

   private static void setup(Minecraft arg) {
      sendCommand(arg, "gamerule doMobSpawning false");
      sendCommand(arg, "effect give @s resistance infinite 255 true");
      sendCommand(arg, "effect give @s saturation infinite 255 true");
      sendCommand(arg, "fill ~-14 ~-1 ~-14 ~14 ~-1 ~14 minecraft:smooth_stone");
      sendCommand(arg, "fill ~-14 ~ ~-14 ~14 ~5 ~14 minecraft:air");
      sendCommand(arg, "give @s minecraft:diamond_sword");
      mouseActiveField = MappedFieldAccess.find(
         MouseHandler.class,
         "net.minecraft.class_312",
         "field_1783",
         "Z"
      );
      windowActiveField = MappedFieldAccess.find(
         Minecraft.class, "net.minecraft.class_310", "field_1695", "Z"
      );
      long l2 = arg.getWindow().handle();
      GLFW.glfwSetCursorPosCallback(l2, (l, d, e) -> {});
      GLFW.glfwSetMouseButtonCallback(l2, (l, i, j, k) -> {});
      arg.player.getInventory().setSelectedSlot(0);

      for (String text : new String[]{
         "TriggerBot",
         "AimAssist",
         "AutoMace",
         "AutoSwap",
         "NeuroAim"
      }) {
         Module module = Jldlc.getInstance().getModuleManager().getByName(text);
         if (module != null) {
            module.setEnabled(false);
         }
      }
   }

   private static void startTest(Minecraft arg) {
      NeuroProfile tiq2 = NeuroProfile.open(profileName);
      if (tiq2 == null) {
         throw new IllegalStateException("no profile " + profileName);
      } else {
         tiq2.set("stands.count", 1);
         tiq2.set(
            "stands.mode",
            System.getenv().getOrDefault("JLDLC_AURA_STANDS", "Strafe")
         );
         tiq2.set("stands.near", 2.0);
         tiq2.set("stands.far", 3.2);
         tiq2.set("stands.speed", 1.6);
         tiq2.save();
         Module module = Jldlc.getInstance().getModuleManager().getByName("KillAura");

         for (Setting setting : module.getSettings()) {
            String text = setting.getName();
            switch (text) {
               case "Rotation":
                  ((EnumSetting)setting).set("Silent");
                  break;
               case "Crits":
               case "Move fix":
               case "Players":
                  ((BoolSetting)setting).set(true);
                  break;
               case "Mobs":
               case "Through walls":
                  ((BoolSetting)setting).set(false);
                  break;
               case "Items":
                  ((EnumSetting)setting).set("Any");
                  break;
               case "Speed":
               case "Vertical":
                  ((NumberSetting)setting).set(1.0);
                  break;
               case "FOV":
                  ((NumberSetting)setting).set(360.0);
                  break;
               case "Distance":
                  ((NumberSetting)setting).set(4.0);
                  break;
               case "Aim height":
                  ((EnumSetting)setting).set("Model");
            }
         }

         KillAura.useStudio(useProfile1 ? null : tiq2);
         System.out
            .println(
               "aura stands test: "
                  + (useProfile1 ? "Profile 1" : tiq2.name + " aura.f2m " + (tiq2.auraModel() != null))
            );
         TrainingCoordinator.startTest(tiq2);
         module.setEnabled(true);
      }
   }

   private static void simulateMovement(Minecraft arg, LocalPlayer arg2) {
      if (--strafeTimer <= 0) {
         strafeTimer = 15 + random.nextInt(35);
         strafeDir = random.nextInt(3) - 1;
      }

      simulatedKeys.clear();
      pressKey(arg.options.keyLeft, strafeDir < 0);
      pressKey(arg.options.keyRight, strafeDir > 0);
      pressKey(arg.options.keyUp, random.nextInt(4) == 0);
      arg.options.keyJump.setDown(arg2.onGround() && random.nextInt(25) == 0);
      KeyCodes.simulated = simulatedKeys::contains;
   }

   private static void pressKey(KeyMapping arg, boolean bl) {
      arg.setDown(bl);
      if (bl) {
         simulatedKeys.add(KeyBindingHelper.getBoundKeyOf(arg).getValue());
      }
   }

   private static void sampleRotation(Minecraft arg, LocalPlayer arg2) {
      float f = MappedFieldAccess.getFloat(yawField, arg2, arg2.getYRot());
      float f2 = MappedFieldAccess.getFloat(pitchField, arg2, arg2.getXRot());
      Entity entity = KillAura.target();
      if (entity != target) {
         target = entity;
         lastAuraYaw = Double.NaN;
         overshootDir = 0;
         reactionTicks = entity != null && aimError(arg2, entity, f, f2) >= 15.0 ? -1000 : -1;
         if (reactionTicks == -1000) {
            farEngages++;
         }
      }

      if (!Float.isNaN(lastYaw) && entity != null) {
         double d = Mth.wrapDegrees(f - lastYaw);
         yawDeltas.add(d);
         pitchDeltas.add((double)(f2 - lastPitch));
         fightTicks++;
         if (crosshairOnTarget(arg2, entity, f, f2)) {
            onTargetTicks++;
         }

         if (reactionTicks == -1000) {
            reactionTicks = 0;
         } else if (reactionTicks >= 0) {
            if (Math.hypot(d, f2 - lastPitch) > 0.001) {
               reactionSamples.add(reactionTicks);
               reactionTicks = -1;
            } else if (++reactionTicks > 40) {
               reactionTicks = -1;
            }
         }

         trackOvershoot(arg2, entity, f, d);
      } else {
         flushSamples();
      }

      lastYaw = f;
      lastPitch = f2;
   }

   private static double aimError(LocalPlayer arg, Entity arg2, float f, float g) {
      Vec3 vec = arg.getEyePosition();
      AABB box = arg2.getBoundingBox();
      return !AimAngleMath.aim(
            vec.x,
            vec.y,
            vec.z,
            (box.minX + box.maxX) * 0.5,
            box.minY,
            (box.minZ + box.maxZ) * 0.5,
            (box.maxX - box.minX) * 0.5,
            box.maxY - box.minY,
            0.0,
            0.5,
            aimResult
         )
         ? 0.0
         : Math.hypot(AimAngleMath.wrap(aimResult.yaw - f), aimResult.pitch - g);
   }

   private static void trackOvershoot(LocalPlayer arg, Entity arg2, float f, double d) {
      Vec3 vec = arg.getEyePosition();
      AABB box = arg2.getBoundingBox();
      if (AimAngleMath.aim(
         vec.x,
         vec.y,
         vec.z,
         (box.minX + box.maxX) * 0.5,
         box.minY,
         (box.minZ + box.maxZ) * 0.5,
         (box.maxX - box.minX) * 0.5,
         box.maxY - box.minY,
         0.0,
         0.5,
         aimResult
      )) {
         double d2 = AimAngleMath.wrap(f - aimResult.yaw);
         double d3 = 0.25 * aimResult.halfYawWidth;
         int i = d2 > aimResult.rightYawBound + d3 ? 1 : (d2 < aimResult.leftYawBound - d3 ? -1 : 0);
         yawTravel += d;
         if (!Double.isNaN(lastAuraYaw)) {
            auraYawTravel = auraYawTravel + AimAngleMath.wrap(aimResult.yaw - lastAuraYaw);
         }

         lastAuraYaw = aimResult.yaw;
         if (i != 0) {
            if (overshootDir != 0 && i != overshootDir && yawTravel * i > 0.0 && yawTravel * i > -auraYawTravel * i) {
               overshoots++;
            }

            overshootDir = i;
            yawTravel = 0.0;
            auraYawTravel = 0.0;
         }
      }
   }

   private static boolean crosshairOnTarget(LocalPlayer arg, Entity arg2, float f, float g) {
      Vec3 vec = arg.getEyePosition();
      Vec3 vec2 = Vec3.directionFromRotation(g, f);
      AABB box = arg2.getBoundingBox().inflate(arg2.getPickRadius());
      return box.clip(vec, vec.add(vec2.scale(8.0))).isPresent();
   }

   private static void flushSamples() {
      if (yawDeltas.size() >= 8) {
         auraYawTurns.add(yawDeltas.stream().mapToDouble(Double::doubleValue).toArray());
         auraPitchTurns.add(pitchDeltas.stream().mapToDouble(Double::doubleValue).toArray());
      }

      yawDeltas.clear();
      pitchDeltas.clear();
   }

   private static void report() {
      flushSamples();
      NeuroProfile tiq2 = NeuroProfile.open(profileName);
      ArrayList list = new ArrayList();
      if (tiq2 != null) {
         list.addAll(tiq2.tapes());
      }

      double[] ds = AimSimilarityAnalyzer.onTarget(list);
      System.out
         .println(
            String.format(
               Locale.ROOT,
               "aura stands test %s: fighting %d ticks, server view on the stand %.1f%% (you in recordings %.1f%% of %d ticks)",
               useProfile1 ? "Profile 1" : profileName,
               fightTicks,
               100.0 * onTargetTicks / Math.max(1, fightTicks),
               ds[0] * 100.0,
               (int)ds[1]
            )
         );
      double[] ds2 = AimSimilarityAnalyzer.overshootRates(list);
      reactionSamples.sort(Integer::compare);
      System.out
         .println(
            String.format(
               Locale.ROOT,
               "aura stands test overshoots X: aura %.2f per 100 ticks, you %.2f | far engages %d, reaction ticks %s, instant %.0f%% | you: cold median %.0f, instant %.0f%%",
               100.0 * overshoots / Math.max(1, fightTicks),
               ds2[0],
               farEngages,
               reactionSamples,
               100.0 * reactionSamples.stream().filter(integer -> integer == 0).count() / Math.max(1, reactionSamples.size()),
               AimSimilarityAnalyzer.medianReaction(list),
               100.0 * AimSimilarityAnalyzer.instantShare(list)
            )
         );

      for (String text : (Iterable<String>)(AimSimilarityAnalyzer.report(auraYawTurns, auraPitchTurns, list))) {
         System.out.println("aura stands test " + text);
      }
   }

   private static void forceActive(Minecraft arg) {
      try {
         if (mouseActiveField != null && arg.screen == null) {
            mouseActiveField.setBoolean(arg.mouseHandler, true);
         }

         if (windowActiveField != null) {
            windowActiveField.setBoolean(arg, true);
         }
      } catch (IllegalAccessException illegalAccessException) {
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
