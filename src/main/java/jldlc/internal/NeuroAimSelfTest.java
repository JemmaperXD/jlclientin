package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.combat.AimAssist;
import jldlc.modules.combat.NeuroAim;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

public final class NeuroAimSelfTest {
   private static final int recordTicks = Integer.getInteger("jldlc.neuro.rec", 2400);
   private static final int testTicks = 1600;
   private static final boolean pilotAimAssist = "1".equals(System.getenv("JLDLC_NEURO1"));
   private static final boolean wobble = "1".equals(System.getenv("JLDLC_NEURO_WOBBLE"));
   private static final boolean useBaseProfile = "1".equals(System.getenv("JLDLC_NEURO_BASE"));
   private static final Random random = new Random(11L);
   private static Field mouseActiveField;
   private static Field windowActiveField;
   private static int phase;
   private static int phaseStartTick;
   private static NeuroProfile profile;
   private static final AimStatsTracker humanStats = new AimStatsTracker("human");
   private static final AimStatsTracker modelStats = new AimStatsTracker("model");
   private static final List<String> csvLines = new ArrayList<>();
   private static final Map<String, Integer> pauseCounts = new TreeMap<>();
   private static TrainingBotPlayer currentStand;
   private static int standTimer;
   private static double gle;
   private static double glf;
   private static final LinkedList<double[]> aimHistory = new LinkedList<>();
   private static double stepX;
   private static double stepY;
   private static int flickTicks;
   private static int flickProgress;
   private static double wobbleX;
   private static double wobbleY;
   private static double accX;
   private static double accY;
   private static int nextFlickDelay;
   private static float lastYaw;
   private static float lastPitch;
   private static boolean hasSample;
   private static int totalTicks;
   private static int onTargetTicks;
   private static int lostTargetCount;
   private static boolean hadTarget;

   private NeuroAimSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      if (i == 1) {
         setupWorld(arg);
         return false;
      } else {
         forceActive(arg);
         if (i < 60) {
            return false;
         } else {
            LocalPlayer player = arg.player;
            switch (phase) {
               case 0:
                  NeuroProfile tiq2 = NeuroProfile.open("SelfTest");
                  if (tiq2 != null) {
                     NeuroProfile.delete(tiq2);
                  }

                  profile = NeuroProfile.create("SelfTest");
                  if (pilotAimAssist) {
                     profile.set("stands.count", 1);
                     profile.set("stands.mode", "Strafe");
                     profile.set("stands.near", 2.0);
                     profile.set("stands.far", 3.2);
                     profile.set("stands.speed", 1.6);
                     profile.save();

                     for (Setting setting : aimAssist().getSettings()) {
                        String text = setting.getName();
                        switch (text) {
                           case "FOV":
                              ((NumberSetting)setting).set(360.0);
                              break;
                           case "Items":
                              ((EnumSetting)setting).set("Any");
                              break;
                           case "Distance":
                              ((NumberSetting)setting).set(8.0);
                        }
                     }

                     TrainingCoordinator.startTest(profile);
                     if (useBaseProfile) {
                        NeuroAim.activate(NeuroProfile.open("Профиль 1"));
                        configureNeuroAim();

                        for (Setting setting2 : NeuroAim.get().getSettings()) {
                           if (setting2.getName().equals("Yield to mouse")) {
                              ((BoolSetting)setting2).set(true);
                           }
                        }

                        NeuroAim.get().setEnabled(true);
                     } else {
                        aimAssist().setEnabled(true);
                     }

                     hasSample = false;
                     nextFlickDelay = 20;
                     phase = 4;
                     phaseStartTick = i;
                     return false;
                  }

                  profile.set("stands.count", 2);
                  profile.set("stands.mode", "Mix");
                  profile.set("trainer.quality", "Fast");
                  profile.save();
                  NeuroAim.activate(profile);
                  TrainingCoordinator.startRecording(profile);
                  nextPhase(i);
                  break;
               case 1:
                  int i4 = i - phaseStartTick;
                  if (TrainingCoordinator.recorder() != null && TrainingCoordinator.recorder().paused) {
                     pauseCounts.merge(TrainingCoordinator.recorder().pauseReason, 1, Integer::sum);
                  }

                  simulateHumanAim(arg, player);
                  if (i4 == 200) {
                     screenshot(arg, "neuro-01-recording");
                  }

                  if (i4 >= recordTicks) {
                     System.out
                        .println(
                           "neuro test recorder: hits "
                              + TrainingCoordinator.recorder().hits
                              + " filtered "
                              + TrainingCoordinator.recorder().failures
                              + " ticks "
                              + TrainingCoordinator.recorder().recorded
                              + " pauses "
                              + pauseCounts
                        );
                     TrainingCoordinator.stop();
                     System.out.println("neuro test " + humanStats.report());
                     TrainingCoordinator.train(profile);
                     nextPhase(i);
                  }
                  break;
               case 2:
                  TrainingJob tct2 = TrainingCoordinator.job();
                  if ((i - phaseStartTick) % 100 == 0) {
                     System.out
                        .println(
                           "neuro test training "
                              + tct2.progress.phase
                              + " "
                              + (tct2.progress.epoch + 1)
                              + "/"
                              + tct2.progress.epochs
                              + " val "
                              + tct2.progress.valLoss
                        );
                  }

                  if (tct2.done) {
                     if (tct2.result == null) {
                        System.out.println("neuro test FAIL training: " + tct2.error);
                        return true;
                     }

                     AimModel tck2 = tct2.result;
                     System.out
                        .println(
                           String.format(
                              Locale.ROOT,
                              "neuro test trained in %.1f s: epochs %d hits %d steps %d similarity %.1f speed %.2f time %.2f shape %.2f overshoot user %.2f model %.2f peak %.2f/%.2f entry %.2f/%.2f",
                              (tct2.finished - tct2.started) / 1000.0,
                              tck2.epochs,
                              tck2.hits,
                              tck2.steps,
                              tck2.similarity,
                              tck2.speedMatch,
                              tck2.timeMatch,
                              tck2.shapeMatch,
                              tck2.overshootUser,
                              tck2.overshootModel,
                              tck2.userPeak,
                              tck2.modelPeak,
                              tck2.userEntry,
                              tck2.modelEntry
                           )
                        );
                     nextPhase(i);
                  }
                  break;
               case 3:
                  int i3 = i - phaseStartTick;
                  if (i3 == 1) {
                     arg.setScreen(new ClickGuiScreen());
                  }

                  if (i3 == 10) {
                     NeuroStudioOverlay.open();
                  }

                  if (i3 == 40) {
                     screenshot(arg, "neuro-02-studio");
                  }

                  if (i3 == 50) {
                     arg.setScreen(null);
                  }

                  if (i3 == 70) {
                     configureNeuroAim();
                     TrainingCoordinator.startTest(profile);
                     NeuroAim neuroAim = NeuroAim.get();
                     neuroAim.setEnabled(true);
                     hasSample = false;
                     nextFlickDelay = 20;
                     nextPhase(i);
                  }
                  break;
               case 4:
                  int i2 = i - phaseStartTick;
                  evaluateModel(arg, player);
                  if (i2 == 300) {
                     screenshot(arg, "neuro-03-test");
                  }

                  if (i2 >= 1600) {
                     System.out.println("neuro test " + humanStats.report());
                     System.out.println("neuro test " + modelStats.report());
                     System.out
                        .println(
                           String.format(
                              Locale.ROOT,
                              "neuro test crosshair on a stand %.1f%% of all ticks, let go %d times",
                              100.0 * onTargetTicks / Math.max(1, totalTicks),
                              lostTargetCount
                           )
                        );
                     Files.write(arg.gameDirectory.toPath().resolve("jldlc-neuro-test.csv"), csvLines);
                     TrainingCoordinator.stop();
                     NeuroAim.get().setEnabled(false);
                     aimAssist().setEnabled(false);
                     boolean flag = modelStats.overshoots <= Math.max(2, humanStats.overshoots / 4) && modelStats.acquired >= modelStats.episodes * 0.8 && modelStats.offGrid == 0;
                     System.out
                        .println(
                           "neuro test "
                              + (flag ? "PASS" : "CHECK")
                        );
                     return true;
                  }
                  break;
               default:
                  return true;
            }

            return false;
         }
      }
   }

   private static AimAssist aimAssist() {
      return (AimAssist)Jldlc.getInstance().getModuleManager().getByName("AimAssist");
   }

   private static void nextPhase(int i) {
      phase++;
      phaseStartTick = i;
   }

   private static void setupWorld(Minecraft arg) {
      arg.options.pauseOnLostFocus = false;
      sendCommand(arg, "gamemode survival");
      sendCommand(arg, "time set noon");
      sendCommand(arg, "gamerule doDaylightCycle false");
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
      GLFW.glfwSetScrollCallback(l2, (l, d, e) -> {});
      arg.player.getInventory().setSelectedSlot(0);

      for (String text : new String[]{
         "TriggerBot",
         "AimAssist",
         "AutoMace",
         "AutoSwap"
      }) {
         Module module = Jldlc.getInstance().getModuleManager().getByName(text);
         if (module != null) {
            module.setEnabled(false);
         }
      }
   }

   private static void forceActive(Minecraft arg) throws Exception {
      if (mouseActiveField != null && arg.screen == null) {
         mouseActiveField.setBoolean(arg.mouseHandler, true);
      }

      if (windowActiveField != null) {
         windowActiveField.setBoolean(arg, true);
      }
   }

   private static void configureNeuroAim() {
      for (Setting setting : NeuroAim.get().getSettings()) {
         String text = setting.getName();
         switch (text) {
            case "FOV":
               ((NumberSetting)setting).set(360.0);
               break;
            case "Activation":
               ((EnumSetting)setting).set("Always");
               break;
            case "Items":
               ((EnumSetting)setting).set("Any");
               break;
            case "Yield to mouse":
               ((BoolSetting)setting).set(false);
               break;
            case "Distance":
               ((NumberSetting)setting).set(8.0);
         }
      }
   }

   private static void simulateHumanAim(Minecraft arg, LocalPlayer arg2) {
      List list = TrainingCoordinator.stands();
      if (!list.isEmpty()) {
         if (currentStand == null || currentStand.isRemoved() || --standTimer <= 0) {
            TrainingBotPlayer tkx2 = (TrainingBotPlayer)list.get(random.nextInt(list.size()));
            if (tkx2 != currentStand || currentStand == null) {
               currentStand = tkx2;
               aimHistory.clear();
               flickProgress = flickTicks;
               gle = random.nextGaussian() * 0.3;
               glf = 0.6 + random.nextDouble() * 0.28;
               humanStats.episode();
            }

            standTimer = 40 + random.nextInt(70);
         }

         Vec3 vec = arg2.getEyePosition();
         AABB box = currentStand.getBoundingBox();
         AimTargetWindow tbm2 = new AimTargetWindow();
         if (AimAngleMath.aim(
            vec.x,
            vec.y,
            vec.z,
            (box.minX + box.maxX) * 0.5,
            box.minY,
            (box.minZ + box.maxZ) * 0.5,
            (box.maxX - box.minX) * 0.5,
            box.maxY - box.minY,
            gle,
            glf,
            tbm2
         )) {
            aimHistory.addLast(new double[]{tbm2.yaw, tbm2.pitch});
            if (aimHistory.size() > 6) {
               aimHistory.removeFirst();
            }

            double[] ds = aimHistory.size() >= 4 ? aimHistory.get(aimHistory.size() - 4) : aimHistory.getFirst();
            double[] ds2 = aimHistory.size() >= 5 ? aimHistory.get(aimHistory.size() - 5) : ds;
            double d = AimAngleMath.wrap(ds[0] - ds2[0]);
            double d2 = ds[1] - ds2[1];
            double d3 = AimAngleMath.wrap(ds[0] + d * 3.0 - arg2.getYRot());
            double d4 = ds[1] + d2 * 3.0 - arg2.getXRot();
            double d5 = 0.0;
            double d6 = 0.0;
            if (flickProgress < flickTicks) {
               double d7 = smoothstep((double)flickProgress / flickTicks);
               double d8 = smoothstep((double)(flickProgress + 1) / flickTicks);
               d5 += stepX * (d8 - d7);
               d6 += stepY * (d8 - d7);
               flickProgress++;
            } else {
               double d13 = Math.hypot(d3, d4);
               if (d13 > Math.max(0.5, tbm2.halfYawWidth * 0.55)) {
                  double d15 = 1.02 + random.nextGaussian() * 0.08;
                  stepX = d3 * d15;
                  stepY = d4 * d15 * 0.9;
                  flickTicks = Math.max(2, (int)Math.round(2.0 + 1.5 * Math.log(1.0 + d13 / 2.0) / Math.log(2.0)));
                  flickProgress = 0;
                  double d9 = smoothstep(1.0 / flickTicks);
                  d5 += stepX * d9;
                  d6 += stepY * d9;
                  flickProgress = 1;
               }
            }

            d5 += d * 0.8;
            d6 += d2 * 0.6;
            wobbleX = 0.6 * wobbleX + random.nextGaussian() * 0.07;
            wobbleY = 0.6 * wobbleY + random.nextGaussian() * 0.04;
            d5 += wobbleX;
            d6 += wobbleY;
            double d14 = TrainingCoordinator.unit(arg);
            accX += d5 / d14;
            accY += d6 / d14;
            long l = (long)accX;
            long l2 = (long)accY;
            accX -= l;
            accY -= l2;
            float f = arg2.getYRot();
            float f2 = arg2.getXRot();
            arg2.turn(l * d14 / 0.15, l2 * d14 / 0.15);
            double d10 = arg2.getYRot() - f;
            double d11 = arg2.getXRot() - f2;
            boolean flag = isLookingAt(arg2, box);
            double d12 = AimAngleMath.wrap(arg2.getYRot() - tbm2.yaw);
            humanStats.sample(d10, d11, flag, d12, tbm2.leftYawBound, tbm2.rightYawBound, tbm2.halfYawWidth, AimAngleMath.wrap(ds[0] - ds2[0]));
            boolean flag2 = false;

            for (TrainingBotPlayer tkx3 : (Iterable<TrainingBotPlayer>)(list)) {
               flag2 |= isLookingAt(arg2, tkx3.getBoundingBox());
            }

            if (arg2.getAttackStrengthScale(0.5F) >= 0.9F && (flag && random.nextDouble() < 0.75 || flag2 && random.nextDouble() < 0.3) || random.nextDouble() < 0.02) {
               clickAttack(arg);
            }
         }
      }
   }

   private static void evaluateModel(Minecraft arg, LocalPlayer arg2) {
      float f = arg2.getYRot();
      float f2 = arg2.getXRot();
      if (hasSample) {
         double d2 = f - lastYaw;
         double d3 = f2 - lastPitch;
         Entity entity = pilotAimAssist && !useBaseProfile ? aimAssist().pilotTarget() : NeuroAim.get().target();
         double d4 = TrainingCoordinator.unit(arg);
         double d5 = d2 / d4;
         modelStats.gridTicks++;
         if (Math.abs(d5 - Math.rint(d5)) > 0.01 && Math.abs(d2) > 1.0E-4) {
            modelStats.offGrid++;
         }

         if (entity != null) {
            AABB box = entity.getBoundingBox();
            Vec3 vec = arg2.getEyePosition();
            AimTargetWindow tbm2 = new AimTargetWindow();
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
               0.7,
               tbm2
            )) {
               boolean flag = isLookingAt(arg2, box);
               modelStats.sample(d2, d3, flag, AimAngleMath.wrap(f - tbm2.yaw), tbm2.leftYawBound, tbm2.rightYawBound, tbm2.halfYawWidth, 0.0);
               csvLines.add(
                  String.format(
                     Locale.ROOT,
                     "%d,%.4f,%.4f,%.3f,%.3f,%d",
                     csvLines.size(),
                     d2,
                     d3,
                     AimAngleMath.wrap(tbm2.yaw - f),
                     tbm2.pitch - f2,
                     flag ? 1 : 0
                  )
               );
            }
         }
      }

      if (--nextFlickDelay <= 0) {
         nextFlickDelay = 50 + random.nextInt(60);
         double d6 = (random.nextBoolean() ? 1 : -1) * (35.0 + random.nextDouble() * 70.0);
         double d8 = TrainingCoordinator.unit(arg);
         long l2 = Math.round(d6 / d8);
         arg2.turn(l2 * d8 / 0.15, 0.0);
         modelStats.episode();
      } else if (wobble) {
         wobbleX = 0.85 * wobbleX + random.nextGaussian() * 0.9;
         wobbleY = 0.85 * wobbleY + random.nextGaussian() * 0.35;
         if (random.nextDouble() < 0.04) {
            wobbleX = wobbleX + (random.nextBoolean() ? 1 : -1) * (4.0 + random.nextDouble() * 4.0);
         }

         double d7 = TrainingCoordinator.unit(arg);
         accX = accX + wobbleX / d7;
         accY = accY + wobbleY / d7;
         long l = (long)accX;
         long l3 = (long)accY;
         accX -= l;
         accY -= l3;
         arg2.turn(l * d7 / 0.15, l3 * d7 / 0.15);
      }

      lastYaw = arg2.getYRot();
      lastPitch = arg2.getXRot();
      hasSample = true;
      totalTicks++;

      for (TrainingBotPlayer tkx2 : TrainingCoordinator.stands()) {
         if (isLookingAt(arg2, tkx2.getBoundingBox())) {
            onTargetTicks++;
            break;
         }
      }

      Entity entity2 = pilotAimAssist && !useBaseProfile ? aimAssist().pilotTarget() : NeuroAim.get().target();
      if (entity2 == null && hadTarget) {
         lostTargetCount++;
      }

      hadTarget = entity2 != null;
      if (arg2.getAttackStrengthScale(0.5F) >= 0.9F && arg.crosshairPickEntity instanceof TrainingBotPlayer) {
         clickAttack(arg);
      }
   }

   private static boolean isLookingAt(LocalPlayer arg, AABB arg2) {
      Vec3 vec = arg.getEyePosition();
      Vec3 vec2 = vec.add(arg.getViewVector(1.0F).scale(6.0));
      return arg2.clip(vec, vec2).isPresent() || arg2.contains(vec);
   }

   private static void clickAttack(Minecraft arg) {
      KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyAttack));
   }

   private static double smoothstep(double d) {
      d = Math.max(0.0, Math.min(1.0, d));
      return d * d * d * (10.0 - 15.0 * d + 6.0 * d * d);
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out.println("self test " + string);
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
