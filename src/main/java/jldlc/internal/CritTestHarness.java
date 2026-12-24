package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;

public final class CritTestHarness {
   private static final int fln = 400;
   private static final int flo = 60;
   private static final String[] PHASE_NAMES = new String[]{
      "steady",
      "steady+run",
      "flick60",
      "flick100",
      "snap",
      "snap+run",
      "glance"
   };
   private static final int[] PHASE_ORDER = fng();
   private static final int flr = PHASE_ORDER.length;
   private static final int fls = 23;
   private static final int flt = 4;
   private static final boolean SWEEP_ENV = System.getenv("JLDLC_CRIT_SWEEP") != null;
   private static final int[] DROP_HEIGHTS = new int[]{4, 6, 10, 16, 6};
   private static final int flw = 300;
   private static final int flx = 80;
   private static final ConcurrentLinkedQueue<CritSample> damageEvents = new ConcurrentLinkedQueue<>();
   private static volatile CritSample lastDamageEvent;
   private static volatile int golemId = -1;
   private static volatile boolean inProgress;
   private static volatile int phase;
   private static volatile int sweepTick = -1;
   private static boolean hooksRegistered;
   private static boolean maceMode;
   private static final int[] attacksByPhase = new int[16];
   private static final int[] critsByPhase = new int[16];
   private static final int[] smashesByPhase = new int[16];
   private static final int[] iframeHitsByPhase = new int[16];
   private static final boolean[] firstCritByPhase = new boolean[16];
   private static final int[] packetHitsByPhase = new int[16];
   private static final int[] packetCritsByPhase = new int[16];
   private static final int[] sweepTries = new int[16];
   private static final int[] sweepCrits = new int[16];
   private static int maceFailures;
   private static int glanceCount;
   private static int glanceHitCount;
   private static int glanceAttackCount;
   private static int glanceStartTick = -1;
   private static int testTick;
   private static double golemX;
   private static double golemY;
   private static double golemZ;
   private static float snapYaw;
   private static boolean wasOnGround;
   private static int jumpStartTick = -1;
   private static int jumpCount;
   private static int sweepDelay = -1;
   private static final Random random = new Random(7L);

   private CritTestHarness() {
   }

   static boolean crit(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (prepare(arg, false)) {
         return testTick == -1;
      } else {
         int i = (testTick - 60) / 400;
         int i2 = (testTick - 60) % 400;
         int i3 = i < flr ? PHASE_ORDER[i] : -1;
         phase = i3 >= 0 ? i3 : 15;
         drainDamageEvents();
         if (i3 < 0) {
            releaseKeys(arg);
            int i6 = 0;
            int i7 = 0;

            for (int i5 : PHASE_ORDER) {
               System.out
                  .println(
                     "crit test phase "
                        + PHASE_NAMES[i5]
                        + ": attacks="
                        + attacksByPhase[i5]
                        + " crits="
                        + critsByPhase[i5]
                        + " (packets: hits="
                        + packetHitsByPhase[i5]
                        + " crits="
                        + packetCritsByPhase[i5]
                        + ")"
                  );
               i6 += attacksByPhase[i5];
               i7 += critsByPhase[i5];
            }

            if (SWEEP_ENV) {
               for (int i8 = 5; i8 <= 10; i8++) {
                  System.out
                     .println(
                        "crit sweep jump tick +"
                           + i8
                           + ": tries="
                           + sweepTries[i8]
                           + " crits="
                           + sweepCrits[i8]
                     );
               }
            }

            System.out
               .println(
                  "crit test RESULT attacks="
                     + i6
                     + " crits="
                     + i7
                     + " non-crits="
                     + (i6 - i7)
               );
            if (glanceCount > 0) {
               System.out.println("crit test glance: glances=" + glanceCount + " hit=" + glanceHitCount);
            }

            return true;
         } else {
            boolean flag = i3 == 1 || i3 == 3 || i3 == 5;
            arg.options.keyJump.setDown(true);
            arg.options.keyUp.setDown(flag);

            float f = switch (i3) {
               case 2 -> 60.0F * Mth.sin(i2 * (float) (Math.PI * 2) / 12.0F);
               case 3 -> 100.0F * Mth.sin(i2 * (float) (Math.PI * 2) / 8.0F);
               case 4, 5 -> {
                  if (i2 % 3 == 0) {
                     snapYaw = random.nextFloat() < 0.5F ? 0.0F : (random.nextBoolean() ? 1 : -1) * (40.0F + random.nextFloat() * 120.0F);
                  }

                  yield snapYaw;
               }
               case 6 -> {
                  int i4 = i2 % 23;
                  if (i4 == 0) {
                     if (glanceStartTick >= 0 && attacksByPhase[6] > glanceAttackCount) {
                        glanceHitCount++;
                     }

                     glanceCount++;
                     glanceStartTick = testTick;
                     glanceAttackCount = attacksByPhase[6];
                  }

                  yield i4 < 4 ? 0.0F : 90.0F;
               }
               default -> 0.0F;
            };
            faceTarget(player, f);
            if (SWEEP_ENV) {
               fnm(arg, player);
            }

            return false;
         }
      }
   }

   static boolean mace(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (prepare(arg, true)) {
         return testTick == -1;
      } else {
         drainDamageEvents();
         faceTarget(player, 0.0F);
         if (testTick < 140) {
            phase = 0;
            arg.options.keyJump.setDown(false);
         } else if (testTick < 290) {
            phase = 1;
            arg.options.keyJump.setDown(true);
         } else if (testTick < 300) {
            phase = 15;
            arg.options.keyJump.setDown(false);
         } else {
            int i = (testTick - 300) / 80;
            int i2 = (testTick - 300) % 80;
            if (i >= DROP_HEIGHTS.length) {
               releaseKeys(arg);
               fnh("ground", 0, false, false);
               fnh("jumping", 1, false, false);

               for (int i3 = 0; i3 < DROP_HEIGHTS.length; i3++) {
                  fnh(
                     "drop " + DROP_HEIGHTS[i3] + (i3 == DROP_HEIGHTS.length - 1 ? " uncharged" : ""),
                     2 + i3,
                     true,
                     i3 != DROP_HEIGHTS.length - 1
                  );
               }

               System.out
                  .println(
                     "mace test "
                        + (maceFailures == 0 ? "PASS" : "FAIL (" + maceFailures + ")")
                  );
               return true;
            }

            phase = 2 + i;
            boolean flag = i == DROP_HEIGHTS.length - 1;
            if (i2 == 0) {
               if (flag) {
                  player.getInventory().setSelectedSlot(1);
               }

               sendCommand(arg, String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f -90 60", golemX - 1.3, golemY + DROP_HEIGHTS[i], golemZ));
            } else if (i2 == 2 && flag) {
               player.getInventory().setSelectedSlot(0);
            }
         }

         return false;
      }
   }

   private static int[] fng() {
      String text = System.getenv("JLDLC_CRIT_ONLY");
      if (text == null) {
         int[] is2 = new int[PHASE_NAMES.length];
         int i2 = 0;

         while (i2 < is2.length) {
            is2[i2] = i2++;
         }

         return is2;
      } else {
         String[] texts = text.split(",");
         int[] is = new int[texts.length];

         for (int i = 0; i < texts.length; i++) {
            is[i] = Arrays.asList(PHASE_NAMES).indexOf(texts[i].trim());
         }

         return is;
      }
   }

   private static void fnh(String string, int i, boolean bl, boolean bl2) {
      boolean flag = bl ? attacksByPhase[i] >= 1 && smashesByPhase[i] == attacksByPhase[i] && iframeHitsByPhase[i] == 0 && (!bl2 || firstCritByPhase[i]) : attacksByPhase[i] == 0;
      if (!flag) {
         maceFailures++;
      }

      System.out
         .println(
            "mace "
               + string
               + (flag ? " ok" : " FAIL")
               + ": attacks="
               + attacksByPhase[i]
               + " smash="
               + smashesByPhase[i]
               + " crit="
               + critsByPhase[i]
               + " firstCrit="
               + firstCritByPhase[i]
               + " intoIFrames="
               + iframeHitsByPhase[i]
               + " (want "
               + (bl ? "smash" + (bl2 ? " + crit first" : "") : "none")
               + ")"
         );
   }

   private static boolean prepare(Minecraft arg, boolean bl) {
      testTick++;
      LocalPlayer player2 = arg.player;
      maceMode = bl;
      registerHooks();
      PacketChannelHook.ensure(arg);
      if (testTick == 1) {
         int i = Mth.floor(player2.getX());
         int i2 = Mth.floor(player2.getY());
         int i3 = Mth.floor(player2.getZ());
         golemX = i + 2.8;
         golemY = i2;
         golemZ = i3 + 0.5;
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "effect give @s resistance 900 4 true");
         sendCommand(arg, "effect give @s saturation 900 4 true");
         sendCommand(arg, "clear @s");
         sendCommand(arg, "kill @e[type=!player]");
         if (bl) {
            sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:mace");
            sendCommand(arg, "item replace entity @s hotbar.1 with minecraft:diamond_sword");
         } else {
            sendCommand(
               arg,
               "item replace entity @s hotbar.0 with minecraft:diamond_sword"
            );
            sendCommand(
               arg,
               String.format(
                  Locale.ROOT,
                  "fill %d %d %d %d %d %d minecraft:stone hollow",
                  i - 3,
                  i2 - 1,
                  i3 - 3,
                  i + 4,
                  i2 + 3,
                  i3 + 3
               )
            );
         }

         sendCommand(arg, String.format(Locale.ROOT, "tp @s %.1f %d %.1f -90 0", i + 0.5, i2, i3 + 0.5));
         sendCommand(
            arg,
            String.format(
               Locale.ROOT,
               "summon minecraft:iron_golem %.2f %d %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,attributes:[{id:\"minecraft:max_health\",base:1024.0}],Health:1024f}",
               golemX,
               i2,
               golemZ
            )
         );
         sendCommand(arg, "effect give @e[type=minecraft:iron_golem] resistance infinite 3 true");
         player2.getInventory().setSelectedSlot(0);
         return true;
      } else if (testTick == 30) {
         Entity entity2 = null;

         for (Entity entity3 : arg.level.entitiesForRendering()) {
            if (entity3 instanceof IronGolem) {
               entity2 = entity3;
            }
         }

         if (entity2 == null) {
            System.out.println("crit test FAIL no golem");
            testTick = -1;
            return true;
         } else {
            golemId = entity2.getId();
            golemX = entity2.getX();
            golemY = entity2.getY();
            golemZ = entity2.getZ();
            configureModules();
            return true;
         }
      } else if (testTick < 60) {
         return true;
      } else {
         inProgress = true;
         return false;
      }
   }

   private static void registerHooks() {
      if (!hooksRegistered) {
         hooksRegistered = true;
         AttackEntityCallback.EVENT
            .register(
               (AttackEntityCallback)(arg, arg2, arg3, arg4, arg5) -> {
                  if (!arg2.isClientSide() && inProgress && arg4.getId() == golemId) {
                     float f = arg.getAttackStrengthScale(0.5F);
                     boolean flag = f > 0.9F
                        && arg.fallDistance > 0.0
                        && !arg.onGround()
                        && !arg.onClimbable()
                        && !arg.isInWater()
                        && !arg.isPassenger()
                        && !arg.isSprinting();
                     boolean flag2 = arg.getMainHandItem().is(Items.MACE) && arg.fallDistance > 1.5 && !arg.isFallFlying();
                     int i = phase;
                     if (attacksByPhase[i] == 0) {
                        firstCritByPhase[i] = flag;
                     }

                     if (arg4 instanceof LivingEntity living && living.invulnerableTime > 10) {
                        iframeHitsByPhase[i]++;
                     }

                     attacksByPhase[i]++;
                     if (flag) {
                        critsByPhase[i]++;
                     }

                     if (flag2) {
                        smashesByPhase[i]++;
                     }

                     int i2 = sweepTick;
                     if (i2 >= 0) {
                        sweepTries[i2]++;
                        if (flag) {
                           sweepCrits[i2]++;
                        }

                        sweepTick = -1;
                     }

                     if (!flag || maceMode) {
                        System.out
                           .println(
                              String.format(
                                 Locale.ROOT,
                                 "crit server attack slot=%d y=%.3f fall=%.3f ground=%s sprint=%s charge=%.3f smash=%s -> %s",
                                 i,
                                 arg.getY() - golemY,
                                 arg.fallDistance,
                                 arg.onGround(),
                                 arg.isSprinting(),
                                 f,
                                 flag2,
                                 flag ? "CRIT" : "no crit"
                              )
                           );
                     }

                     return InteractionResult.PASS;
                  } else {
                     return InteractionResult.PASS;
                  }
               }
            );
         PacketChannelHook.listen(arg -> {
            if (arg instanceof ClientboundDamageEventPacket entityDamageS2CPacket && entityDamageS2CPacket.entityId() == golemId) {
               CritSample flj2 = new CritSample();
               lastDamageEvent = flj2;
               damageEvents.add(flj2);
            } else if (arg instanceof ClientboundAnimatePacket entityAnimationS2CPacket && entityAnimationS2CPacket.getId() == golemId && entityAnimationS2CPacket.getAction() == 4 && lastDamageEvent != null) {
               lastDamageEvent.crit = true;
            }
         });
      }
   }

   private static void faceTarget(LocalPlayer arg, float f) {
      Vec3 vec = arg.getEyePosition();
      double d = golemX - vec.x;
      double d2 = golemY + 1.35 - vec.y;
      double d3 = golemZ - vec.z;
      float f2 = (float)(Mth.atan2(d3, d) * 180.0F / (float)Math.PI) - 90.0F;
      float f3 = (float)(-(Mth.atan2(d2, Math.sqrt(d * d + d3 * d3)) * 180.0F / (float)Math.PI));
      arg.setYRot(f2 + f);
      arg.setXRot(f3);
   }

   private static void drainDamageEvents() {
      long l = System.nanoTime();

      CritSample flj2;
      while ((flj2 = damageEvents.peek()) != null && l - flj2.at > 60000000L) {
         damageEvents.poll();
         packetHitsByPhase[phase]++;
         if (flj2.crit) {
            packetCritsByPhase[phase]++;
         }
      }
   }

   private static void fnm(Minecraft arg, LocalPlayer arg2) {
      boolean flag = arg2.onGround();
      if (wasOnGround && !flag && arg2.getDeltaMovement().y > 0.0) {
         jumpStartTick = testTick;
         jumpCount++;
         sweepDelay = jumpCount % 2 == 0 ? 5 + jumpCount / 2 % 6 : -1;
      }

      wasOnGround = flag;
      if (sweepDelay > 0 && testTick - jumpStartTick == sweepDelay - 1) {
         sweepTick = sweepDelay;
         KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyAttack));
      }
   }

   private static void releaseKeys(Minecraft arg) {
      arg.options.keyJump.setDown(false);
      arg.options.keyUp.setDown(false);
   }

   private static void configureModules() {
      Module module = Jldlc.getInstance().getModuleManager().getByName("TriggerBot");

      for (Setting setting : module.getSettings()) {
         String text = setting.getName();
         switch (text) {
            case "Crits":
               ((EnumSetting)setting).set("Smart");
               break;
            case "Predict":
            case "SprintReset":
            case "Sprint reset":
            case "MaceSmash":
            case "Players":
            case "Mobs":
               ((BoolSetting)setting).set(true);
               break;
            case "Record":
               ((BoolSetting)setting).set(false);
               break;
            case "Reaction":
            case "Delay":
               ((NumberSetting)setting).set(0.0);
         }
      }

      module.setEnabled(!SWEEP_ENV);
      Jldlc.getInstance().getModuleManager().getByName("AutoSprint").setEnabled(true);
      Module module2 = Jldlc.getInstance().getModuleManager().getByName("AimAssist");
      if (module2 != null) {
         module2.setEnabled(false);
      }

      Jldlc.getInstance()
         .getModuleManager()
         .getByName("NoJumpDelay")
         .setEnabled("1".equals(System.getenv("JLDLC_NJD")));
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
