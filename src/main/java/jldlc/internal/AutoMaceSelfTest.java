package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.combat.AutoMace;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Items;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class AutoMaceSelfTest {
   private static final int gay = 40;
   private static final int gaz = 24;
   private static final int gba = 140;
   private static final List<MaceDropScenario> cases = new ArrayList<>();
   private static final Field sentYawField = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3941", "F"
   );
   private static final Field sentPitchField = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3925",
      "F"
   );
   private static final double gbe = 25.0;
   private static final double gbf = 45.0;
   private static final double gbg = 10.0;
   private static final double gbh = 10.0;
   private static final double[] maxTurnPerTick = new double[256];
   private static final double[] maxTurnAtAttack = new double[256];
   private static final double[] maxTurnAfterAttack = new double[256];
   private static float prevSentYaw = Float.NaN;
   private static float prevSentPitch;
   private static int lastStrikes;
   private static int stableStrikesTicks = 99;
   private static final int[] attacks = new int[256];
   private static final int[] smashes = new int[256];
   private static final int[] crits = new int[256];
   private static final double[] fallDistances = new double[256];
   private static final boolean[] viewReturned = new boolean[256];
   private static final boolean[] slotReturned = new boolean[256];
   private static final double[] maxViewOffset = new double[256];
   private static final double[] maxCamDrift = new double[256];
   private static final int[] awayTicks = new int[256];
   private static final int[] landings = new int[256];
   private static volatile int activeCase = -1;
   private static volatile int huskId = -1;
   private static boolean attackHookRegistered;
   private static int tick;
   private static double huskX;
   private static double huskY;
   private static double huskZ;
   private static int caseIndex = -1;
   private static int phase;
   private static int caseTick;
   private static int doneTicks;
   private static float spawnYaw;
   private static float spawnPitch;
   private static float prevYaw;
   private static float prevPitch;
   private static double orbitAngle;
   private static boolean wasOnGround;
   private static boolean leftGround;
   private static boolean sweepFired;
   private static final List<Double> rotationSteps = new ArrayList<>();
   private static final FallDistanceTracker gct = new FallDistanceTracker();
   private static final FallTrajectory gcu = new FallTrajectory();
   private static final Random random = new Random(11L);

   private AutoMaceSelfTest() {
   }

   static boolean tick(Minecraft arg) {
      tick++;
      LocalPlayer player2 = arg.player;
      registerAttackHook();
      if (tick == 1) {
         buildCases();
         int i2 = Mth.floor(player2.getX());
         int i3 = Mth.floor(player2.getY());
         int i = Mth.floor(player2.getZ());
         huskX = i2 + 4.5;
         huskY = i3;
         huskZ = i + 0.5;
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "time set day");
         sendCommand(arg, "effect give @s resistance 900 4 true");
         sendCommand(arg, "effect give @s saturation 900 4 true");
         sendCommand(arg, "clear @s");
         sendCommand(arg, "kill @e[type=!player]");
         sendCommand(
            arg,
            System.getenv("JLDLC_MACE_INV") != null
               ? "item replace entity @s inventory.0 with minecraft:mace"
               : "item replace entity @s hotbar.0 with minecraft:mace"
         );
         sendCommand(arg, "item replace entity @s hotbar.1 with minecraft:diamond_sword");
         sendCommand(arg, String.format(Locale.ROOT, "tp @s %.1f %d %.1f -90 0", i2 + 0.5, i3, i + 0.5));
         sendCommand(
            arg,
            String.format(
               Locale.ROOT,
               "summon minecraft:husk %.2f %d %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,attributes:[{id:\"minecraft:max_health\",base:1024.0}],Health:1024f}",
               huskX,
               i3,
               huskZ
            )
         );
         sendCommand(arg, "effect give @e[type=minecraft:husk] resistance infinite 3 true");
         player2.getInventory().setSelectedSlot(1);
         return false;
      } else if (tick == 30) {
         for (Entity entity2 : arg.level.entitiesForRendering()) {
            if (entity2 instanceof Husk) {
               huskId = entity2.getId();
               huskX = entity2.getX();
               huskY = entity2.getY();
               huskZ = entity2.getZ();
            }
         }

         if (huskId < 0) {
            System.out.println("automace test FAIL no husk");
            return true;
         } else {
            disableModule("TriggerBot");
            disableModule("AimAssist");
            disableModule("AutoSprint");
            return false;
         }
      } else if (tick < 40) {
         return false;
      } else {
         gct.update(player2);
         if (arg.mouseHandler.isMouseGrabbed()) {
            arg.mouseHandler.releaseMouse();
         }

         if (caseIndex >= 0 && phase != 3) {
            runCase(arg, player2, cases.get(caseIndex));
            return false;
         } else {
            caseIndex++;
            if (caseIndex >= cases.size()) {
               return report();
            } else {
               startCase(arg, player2, cases.get(caseIndex));
               return false;
            }
         }
      }
   }

   private static void buildCases() {
      String text = System.getenv("JLDLC_MACE_ONLY");
      if (text == null || text.contains("sweep")) {
         for (int i = 1; i <= 4; i++) {
            for (int i2 = 0; i2 < 3; i2++) {
               cases.add(new MaceDropScenario("sweep", 8.0, 0.15, i));
            }
         }
      }

      double[] ds = new double[]{6.0, 9.0, 13.0, 20.0};
      double[] ds2 = new double[]{0.3, 1.5, 2.3};
      if (text == null || text.contains("client")) {
         for (double d : ds) {
            for (double d2 : ds2) {
               cases.add(new MaceDropScenario("client", d, d2, 0));
            }
         }
      }

      if (text == null || text.contains("silent")) {
         for (double d3 : ds) {
            for (double d6 : ds2) {
               cases.add(new MaceDropScenario("silent", d3, d6, 0));
            }
         }
      }

      if (text == null || text.contains("moving")) {
         for (int i3 = 0; i3 < 8; i3++) {
            cases.add(new MaceDropScenario("moving", 12.0, 0.0, 0));
         }
      }

      if (text == null || text.contains("burst")) {
         cases.add(new MaceDropScenario("burst", 12.0, 0.4, 0));
      }

      if (text == null || text.contains("slow")) {
         for (double d4 : new double[]{9.0, 13.0, 20.0}) {
            for (double d7 : ds2) {
               cases.add(new MaceDropScenario("slow", d4, d7, 0));
            }
         }
      }

      if (text == null || text.contains("height")) {
         for (double d5 : new double[]{6.0, 9.0, 13.0, 20.0}) {
            for (double d8 : new double[]{0.3, 1.5}) {
               cases.add(new MaceDropScenario("height", d5, d8, 0));
            }
         }
      }
   }

   private static void startCase(Minecraft arg, LocalPlayer arg2, MaceDropScenario arg3) {
      boolean flag = arg3.phase().equals("sweep");
      Module module = Jldlc.getInstance().getModuleManager().getByName("AutoMace");
      configureModule(
         module,
         arg3.phase().equals("silent") || arg3.phase().equals("slow"),
         arg3.phase().equals("slow"),
         arg3.phase().equals("height") ? 10.0 : 1.5
      );
      module.setEnabled(!flag);
      if (arg3.phase().equals("burst")) {
         sendCommand(
            arg,
            "item replace entity @s hotbar.0 with minecraft:mace[enchantments={\"minecraft:wind_burst\":3}]"
         );
      }

      arg2.getInventory().setSelectedSlot(flag ? 0 : 1);
      double d = random.nextDouble() * Math.PI * 2.0;
      double d2 = huskX + Math.cos(d) * arg3.offset();
      double d3 = huskZ + Math.sin(d) * arg3.offset();
      spawnYaw = flag ? 0.0F : (float)Math.round(random.nextDouble() * 3600.0 - 1800.0) / 10.0F;
      spawnPitch = flag ? 90.0F : -90.0F;
      sendCommand(
         arg,
         String.format(Locale.ROOT, "tp @s %.3f %.3f %.3f %.1f %.1f", d2, huskY + arg3.height(), d3, spawnYaw, spawnPitch)
      );
      activeCase = caseIndex;
      phase = 0;
      caseTick = 0;
      doneTicks = 0;
      leftGround = false;
      sweepFired = false;
      wasOnGround = true;
      maxViewOffset[caseIndex] = 0.0;
      maxCamDrift[caseIndex] = 0.0;
      prevSentYaw = Float.NaN;
   }

   private static void runCase(Minecraft arg, LocalPlayer arg2, MaceDropScenario arg3) {
      caseTick++;
      if (arg3.phase().equals("moving")) {
         orbitAngle += 0.1388888888888889;
         sendCommand(
            arg,
            String.format(
               Locale.ROOT,
               "tp @e[type=minecraft:husk] %.3f %.3f %.3f",
               huskX + Math.cos(orbitAngle) * 1.8,
               huskY,
               huskZ + Math.sin(orbitAngle) * 1.8
            )
         );
      }

      if (phase == 0) {
         if (arg2.getY() > huskY + arg3.height() - 0.5 || caseTick > 20) {
            phase = 1;
            caseTick = 0;
            prevYaw = arg2.getYRot();
            prevPitch = arg2.getXRot();
         }
      } else {
         boolean flag = arg2.onGround();
         if (!flag) {
            leftGround = true;
         }

         float f = readFloat(sentYawField, arg2);
         float f2 = readFloat(sentPitchField, arg2);
         int i = AutoMace.strikes();
         stableStrikesTicks = i != lastStrikes ? 0 : stableStrikesTicks + 1;
         lastStrikes = i;
         if (!Float.isNaN(prevSentYaw) && caseTick > 2 && arg3.sweep() == 0) {
            double d2 = Math.sqrt(Mth.square(Mth.wrapDegrees(f - prevSentYaw)) + Mth.square(f2 - prevSentPitch));
            maxTurnPerTick[caseIndex] = Math.max(maxTurnPerTick[caseIndex], d2);
            if (stableStrikesTicks == 0) {
               maxTurnAtAttack[caseIndex] = Math.max(maxTurnAtAttack[caseIndex], d2);
            } else if (stableStrikesTicks == 1) {
               maxTurnAfterAttack[caseIndex] = Math.max(maxTurnAfterAttack[caseIndex], d2);
            }
         }

         prevSentYaw = f;
         prevSentPitch = f2;
         if (flag && !wasOnGround && leftGround) {
            landings[caseIndex]++;
         }

         wasOnGround = flag;
         float f4 = arg2.getYRot();
         float f3 = arg2.getXRot();
         double d3 = Mth.wrapDegrees(f4 - spawnYaw);
         double d4 = f3 - spawnPitch;
         double d5 = Math.sqrt(d3 * d3 + d4 * d4);
         if (arg3.phase().equals("silent")) {
            maxCamDrift[caseIndex] = Math.max(maxCamDrift[caseIndex], d5);
            if (!flag && System.getenv("JLDLC_MACE_TRACE") != null) {
               System.out
                  .println(
                     String.format(
                        Locale.ROOT,
                        "automace trace drop=%d t=%d sent=%.1f/%.1f | %s",
                        caseIndex,
                        caseTick,
                        f,
                        f2,
                        AutoMace.debug()
                     )
                  );
            }
         } else if (!arg3.phase().equals("sweep")) {
            maxViewOffset[caseIndex] = Math.max(maxViewOffset[caseIndex], d5);
            if (d5 > 0.5) {
               awayTicks[caseIndex]++;
            }

            double d6 = Math.sqrt(Mth.square(Mth.wrapDegrees(f4 - prevYaw)) + Mth.square(f3 - prevPitch));
            if (d6 > 2.0) {
               rotationSteps.add(d6);
            }

            if (d6 > 0.5 && System.getenv("JLDLC_MACE_TRACE") != null) {
               System.out
                  .println(
                     String.format(
                        Locale.ROOT,
                        "automace trace drop=%d t=%d yaw=%.1f pitch=%.1f step=%.1f ground=%s | %s",
                        caseIndex,
                        caseTick,
                        f4,
                        f3,
                        d6,
                        flag,
                        AutoMace.debug()
                     )
                  );
            }
         }

         prevYaw = f4;
         prevPitch = f3;
         if (arg3.sweep() > 0) {
            gcu.predict(arg2, arg.level, gct.get());
            if (!flag && !sweepFired && gcu.landing() == arg3.sweep()) {
               sweepFired = true;
               KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyAttack));
            }
         }

         boolean flag2 = arg3.phase().equals("burst") ? caseTick > 420 : leftGround && flag;
         if (flag2) {
            doneTicks++;
         } else {
            doneTicks = 0;
         }

         if (doneTicks > 24 || caseTick > (arg3.phase().equals("burst") ? 440 : 140)) {
            viewReturned[caseIndex] = d5 < 1.5;
            slotReturned[caseIndex] = arg2.getInventory().getSelectedSlot() == (arg3.sweep() > 0 ? 0 : 1);
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "automace drop %d %s h=%.0f off=%.1f sweep=%d: attacks=%d smash=%d crit=%d fall=%.2f returned=%s slot=%s maxOff=%.1f away=%d cam=%.2f landings=%d sent=%.1f atk=%.1f after=%.1f | %s",
                     caseIndex,
                     arg3.phase(),
                     arg3.height(),
                     arg3.offset(),
                     arg3.sweep(),
                     attacks[caseIndex],
                     smashes[caseIndex],
                     crits[caseIndex],
                     fallDistances[caseIndex],
                     viewReturned[caseIndex],
                     slotReturned[caseIndex],
                     maxViewOffset[caseIndex],
                     awayTicks[caseIndex],
                     maxCamDrift[caseIndex],
                     landings[caseIndex],
                     maxTurnPerTick[caseIndex],
                     maxTurnAtAttack[caseIndex],
                     maxTurnAfterAttack[caseIndex],
                     AutoMace.debug()
                  )
               );
            activeCase = -1;
            phase = 3;
         }
      }
   }

   private static boolean report() {
      disableModule("AutoMace");
      int i = 0;

      for (String text : new String[]{
         "sweep",
         "client",
         "silent",
         "moving",
         "burst",
         "slow",
         "height"
      }) {
         if (text.equals("height")) {
            int i11 = 0;
            boolean flag2 = true;
            StringBuilder stringBuilder2 = new StringBuilder();

            for (int i12 = 0; i12 < cases.size(); i12++) {
               MaceDropScenario gaq3 = cases.get(i12);
               if (gaq3.phase().equals("height")) {
                  i11++;
                  boolean flag3 = gaq3.height() > 11.0;
                  boolean flag4 = flag3 ? smashes[i12] > 0 && fallDistances[i12] > 10.0 : attacks[i12] == 0;
                  flag2 &= flag4;
                  stringBuilder2.append(
                     String.format(
                        Locale.ROOT,
                        " h=%.0f:%s(atk=%d fall=%.2f)",
                        gaq3.height(),
                        flag4 ? "ok" : "BAD",
                        attacks[i12],
                        fallDistances[i12]
                     )
                  );
               }
            }

            if (i11 != 0) {
               if (!flag2) {
                  i++;
               }

               System.out
                  .println(
                     "automace height "
                        + (flag2 ? "ok" : "FAIL")
                        + " (strike height "
                        + 10.0
                        + "):"
                        + stringBuilder2
                  );
            }
         } else {
            int i2 = 0;
            int i3 = 0;
            int i4 = 0;
            int i5 = 0;
            int i6 = 0;
            int i7 = 0;
            int i8 = 0;
            double d2 = 0.0;
            int i9 = 0;
            double d3 = 0.0;
            double d4 = 0.0;
            double d5 = 0.0;

            for (int i10 = 0; i10 < cases.size(); i10++) {
               MaceDropScenario gaq2 = cases.get(i10);
               if (gaq2.phase().equals(text)) {
                  i2++;
                  i5 += attacks[i10];
                  i4 += smashes[i10];
                  i6 += crits[i10];
                  if (smashes[i10] > 0) {
                     i3++;
                  }

                  if (viewReturned[i10]) {
                     i7++;
                  }

                  if (slotReturned[i10]) {
                     i8++;
                  }

                  d2 = Math.max(d2, maxCamDrift[i10]);
                  i9 += landings[i10];
                  d3 = Math.max(d3, maxTurnPerTick[i10]);
                  d4 = Math.max(d4, maxTurnAtAttack[i10]);
                  d5 = Math.max(d5, maxTurnAfterAttack[i10]);
               }
            }

            if (i2 != 0) {
               if (text.equals("sweep")) {
                  for (int i13 = 1; i13 <= 4; i13++) {
                     int i14 = 0;
                     int i15 = 0;
                     StringBuilder stringBuilder = new StringBuilder();

                     for (int i16 = 0; i16 < cases.size(); i16++) {
                        if (cases.get(i16).phase().equals("sweep") && cases.get(i16).sweep() == i13) {
                           i14 += attacks[i16];
                           i15 += smashes[i16];
                           stringBuilder.append(String.format(Locale.ROOT, " %.2f", fallDistances[i16]));
                        }
                     }

                     System.out
                        .println(
                           "automace sweep landing-"
                              + i13
                              + ": attacks="
                              + i14
                              + " smash="
                              + i15
                              + " serverFall="
                              + stringBuilder
                        );
                  }
               } else {
                  double d10;
                  boolean flag5;
                  label203: {
                     label202: {
                        d10 = (text.equals("slow") ? 10.0 : 45.0) + 0.5;
                        if (d3 <= d10) {
                           switch (text) {
                              case "client":
                                 if (i3 >= i2 - 1 && i4 == i5 && i7 >= i2 - 1 && i8 == i2) {
                                    break label202;
                                 }
                                 break;
                              case "silent":
                                 if (i3 >= i2 - 1 && i4 == i5 && d2 < 0.01 && i8 == i2) {
                                    break label202;
                                 }
                                 break;
                              case "moving":
                                 if (i3 >= i2 - 1 && i4 == i5) {
                                    break label202;
                                 }
                                 break;
                              case "slow":
                                 if (i4 == i5 && d2 < 0.01) {
                                    break label202;
                                 }
                                 break;
                              default:
                                 if (i4 >= 4 && i9 <= 2) {
                                    break label202;
                                 }
                           }
                        }

                        flag5 = false;
                        break label203;
                     }

                     flag5 = true;
                  }

                  boolean flag = flag5;
                  if (!flag) {
                     i++;
                  }

                  System.out
                     .println(
                        "automace "
                           + text
                           + (flag ? " ok" : " FAIL")
                           + ": drops="
                           + i2
                           + " smashedDrops="
                           + i3
                           + " attacks="
                           + i5
                           + " smash="
                           + i4
                           + " crit="
                           + i6
                           + " viewBack="
                           + i7
                           + " slotBack="
                           + i8
                           + " camDrift="
                           + String.format(Locale.ROOT, "%.3f", d2)
                           + " landings="
                           + i9
                           + String.format(
                              Locale.ROOT,
                              " maxTurn/tick=%.1f atkTick=%.1f afterAtk=%.1f (limit %.0f)",
                              d3,
                              d4,
                              d5,
                              d10 - 0.5
                           )
                     );
               }
            }
         }
      }

      if (!rotationSteps.isEmpty()) {
         double d6 = Double.MAX_VALUE;
         double d7 = 0.0;
         double d8 = 0.0;

         for (double d9 : rotationSteps) {
            d6 = Math.min(d6, d9);
            d7 = Math.max(d7, d9);
            d8 += d9;
         }

         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "automace rotation steps: n=%d min=%.1f avg=%.1f max=%.1f",
                  rotationSteps.size(),
                  d6,
                  d8 / rotationSteps.size(),
                  d7
               )
            );
      }

      System.out
         .println(
            "automace test "
               + (i == 0 ? "PASS" : "FAIL (" + i + ")")
         );
      return true;
   }

   private static float readFloat(Field field, LocalPlayer arg) {
      try {
         return field.getFloat(arg);
      } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
         return 0.0F;
      }
   }

   private static void configureModule(Module module, boolean bl, boolean bl2, double d) {
      for (Setting setting : module.getSettings()) {
         String text = setting.getName();
         switch (text) {
            case "Мин. высота удара":
               ((NumberSetting)setting).set(d);
               break;
            case "Макс. высота удара":
               ((NumberSetting)setting).set(60.0);
               break;
            case "Ротация":
               ((EnumSetting)setting).set(bl ? "Тихая" : "Клиентская");
               break;
            case "Скорость":
               ((NumberSetting)setting).set(bl2 ? 0.3 : 1.0);
               break;
            case "Мобы":
            case "Криты":
            case "Возврат взгляда":
            case "Свап на булаву":
            case "Вернуть слот":
               ((BoolSetting)setting).set(true);
               break;
            case "Дистанция":
               ((NumberSetting)setting).set(3.0);
               break;
            case "Булава в падении":
               ((BoolSetting)setting).set(System.getenv("JLDLC_MACE_NOFALL") == null);
         }
      }
   }

   private static void registerAttackHook() {
      if (!attackHookRegistered) {
         attackHookRegistered = true;
         AttackEntityCallback.EVENT
            .register(
               (AttackEntityCallback)(arg, arg2, arg3, arg4, arg5) -> {
                  int i = activeCase;
                  if (!arg2.isClientSide() && i >= 0 && arg4.getId() == huskId) {
                     float f = arg.getAttackStrengthScale(0.5F);
                     boolean flag = f > 0.9F && arg.fallDistance > 0.0 && !arg.onGround() && !arg.isSprinting();
                     boolean flag2 = arg.getMainHandItem().is(Items.MACE) && arg.fallDistance > 1.5 && !arg.isFallFlying();
                     boolean flag3 = arg4 instanceof LivingEntity living && living.invulnerableTime > 10;
                     attacks[i]++;
                     if (flag2) {
                        smashes[i]++;
                     }

                     if (flag) {
                        crits[i]++;
                     }

                     fallDistances[i] = arg.fallDistance;
                     System.out
                        .println(
                           String.format(
                              Locale.ROOT,
                              "automace server attack drop=%d y=%.2f fall=%.2f ground=%s charge=%.2f smash=%s crit=%s iframes=%s",
                              i,
                              arg.getY() - huskY,
                              arg.fallDistance,
                              arg.onGround(),
                              f,
                              flag2,
                              flag,
                              flag3
                           )
                        );
                     return InteractionResult.PASS;
                  } else {
                     return InteractionResult.PASS;
                  }
               }
            );
      }
   }

   private static void disableModule(String string) {
      Module module = Jldlc.getInstance().getModuleManager().getByName(string);
      if (module != null) {
         module.setEnabled(false);
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
