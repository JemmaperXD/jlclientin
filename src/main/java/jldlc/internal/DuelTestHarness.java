package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.combat.KillAura;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult.Type;
import com.mojang.blaze3d.platform.InputConstants.Key;

public final class DuelTestHarness {
   private static final FightStyle[] DEFAULT_PHASES = new FightStyle[]{
      new FightStyle("duel", 900, true, 0.6, true, 16.0F),
      new FightStyle("aggro", 700, true, 1.0, true, 16.0F),
      new FightStyle("calm", 600, true, 0.1, false, 14.0F),
      new FightStyle("ground", 500, false, 0.5, true, 16.0F)
   };
   private static final FightStyle[] PHASES = selectPhases();
   private static final int WARMUP_TICKS = 100;
   private static final int fps = 8;
   private static final boolean TRACE = System.getenv("JLDLC_DUEL_TRACE") != null;
   private static final String AURA_MODE = System.getenv("JLDLC_DUEL_AURA");
   private static final Field lastYawField = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3941",
      "F"
   );
   private static final Field lastPitchField = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3925", "F"
   );
   private static final Set<Integer> heldKeys = new HashSet<>();
   private static final List<Double> sentTurns = new ArrayList<>();
   private static final List<double[]> fpz = new ArrayList<>();
   private static final List<double[]> pitchDeltaBatches = new ArrayList<>();
   private static final List<Double> yawDeltas = new ArrayList<>();
   private static final List<Double> pitchDeltas = new ArrayList<>();
   private static float lastSentYaw = Float.NaN;
   private static float lastSentPitch;
   private static double driftYaw;
   private static int awayTicks;
   private static int trackedTicks;
   private static double distanceSum;
   private static final List<Double> hitHeights = new ArrayList<>();
   private static final boolean TOGGLE_TEST = System.getenv("JLDLC_DUEL_AURA_TOGGLE") != null;
   private static int offTick = -1;
   private static double offViewOffset;
   private static double maxTurnThisOff;
   private static int backInTicks = -1;
   private static int offCount;
   private static int snapCount;
   private static int neverBackCount;
   private static double maxTurnOverall;
   private static double backTickSum;
   private static final ConcurrentLinkedQueue<AttackEvent> serverAttacks = new ConcurrentLinkedQueue<>();
   private static final ConcurrentLinkedQueue<ServerDamageEvent> serverDamageEvents = new ConcurrentLinkedQueue<>();
   private static final ConcurrentLinkedQueue<Integer> seenCritTicks = new ConcurrentLinkedQueue<>();
   private static final ConcurrentLinkedQueue<Integer> knockbackTicks = new ConcurrentLinkedQueue<>();
   private static final List<DuelAttackSample> attacks = new ArrayList<>();
   private static final ArrayDeque<DuelAttackSample> recentAttacks = new ArrayDeque<>();
   private static volatile int tickCounter;
   private static volatile int botEntityId = -1;
   private static volatile int ownEntityId = -1;
   private static volatile UUID ownUuid;
   private static volatile boolean running;
   private static volatile int phaseIndex = -1;
   private static boolean hooksRegistered;
   private static int setupTick;
   private static double arenaX;
   private static double arenaY;
   private static double arenaZ;
   private static int phaseStartTick;
   private static int phaseStartHits;
   private static int phaseStartCrits;
   private static final Random random = new Random(17L);
   private static boolean wasOnGround = true;
   private static int fallTicks;
   private static int airHits;
   private static boolean chargedInAir;
   private static int lastKnockTick = -1000;
   private static boolean knockedAirborne;
   private static float lastBotHealth = -1.0F;
   private static boolean crosshairReady;
   private static String hitTrace = "";
   private static int lastAttackTick = -1;
   private static int missTicks = 99;
   private static int contactTick = -1;
   private static boolean contactCharged;
   private static boolean contactCounted;
   private static final Vec3[] botPositions = new Vec3[12];
   private static float aimSpeedScale = 1.0F;
   private static float strafeOffset;
   private static float aimHeightOffset = 1.2F;
   private static int jitterCooldown;
   private static int flailTicks;
   private static int flailInterval = 80;
   private static float flailYaw;
   private static int strafeCooldown;
   private static int strafeDir;
   private static final int[] jumpCounts = new int[8];
   private static final int[] jumpsWithHit = new int[8];
   private static final int[] jumpsWithDoubleHit = new int[8];
   private static final int[] chanceJumps = new int[8];
   private static final int[] chanceJumpsWithHit = new int[8];
   private static final int[] contactCounts = new int[8];
   private static final int[] chargedContactCounts = new int[8];
   private static final int[] hitContactCounts = new int[8];
   private static final int[][] reactionHist = new int[8][6];
   private static final int[] knockCounts = new int[8];
   private static final int[] midairKnockCounts = new int[8];
   private static final int[] recritCounts = new int[8];
   private static final int[] recritDelaySum = new int[8];
   private static final int[] fastMidairRecrits = new int[8];
   private static final double[] turnSum = new double[8];
   private static final double[] turnMax = new double[8];
   private static final int[] turnSamples = new int[8];
   private static final int[] crosshairTicks = new int[8];
   private static final int[] ftf = new int[8];
   private static final int[] ftg = new int[8];
   private static final List<Double> allTurns = new ArrayList<>();

   private DuelTestHarness() {
   }

   static boolean tick(Minecraft arg) {
      setupTick++;
      LocalPlayer player2 = arg.player;
      registerHooks(arg);
      PacketChannelHook.ensure(arg);
      if (setupTick == 1) {
         int i4 = Mth.floor(player2.getX());
         int i5 = Mth.floor(player2.getY());
         int i6 = Mth.floor(player2.getZ());
         arenaX = i4 + 0.5;
         arenaY = i5;
         arenaZ = i6 + 0.5;
         ownUuid = player2.getUUID();
         ownEntityId = player2.getId();
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "time set day");
         sendCommand(arg, "weather clear");
         sendCommand(arg, "effect give @s resistance 99999 4 true");
         sendCommand(arg, "effect give @s saturation 99999 4 true");
         sendCommand(arg, "clear @s");
         sendCommand(arg, "kill @e[type=!player]");
         sendCommand(
            arg,
            "item replace entity @s hotbar.0 with minecraft:diamond_sword"
         );
         sendCommand(
            arg,
            String.format(
               Locale.ROOT,
               "fill %d %d %d %d %d %d minecraft:glass hollow",
               i4 - 16,
               i5 - 1,
               i6 - 16,
               i4 + 16,
               i5 + 9,
               i6 + 16
            )
         );
         sendCommand(arg, String.format(Locale.ROOT, "tp @s %.1f %d %.1f -90 0", arenaX, i5, arenaZ));
         player2.getInventory().setSelectedSlot(0);
         return false;
      } else if (setupTick == 8) {
         double d2 = arenaX + 3.0;
         arg.getSingleplayerServer().execute(() -> SparringBot.spawn(arg.getSingleplayerServer(), ownUuid, d2, arenaY, arenaZ));
         return false;
      } else {
         if (setupTick == 40) {
            configureModules();
         }

         if (setupTick < 100) {
            if (setupTick > 20) {
               findBot(arg);
            }

            return false;
         } else {
            Entity entity2 = findBot(arg);
            if (entity2 == null) {
               System.out.println("duel test FAIL no bot");
               return true;
            } else {
               if (arg.mouseHandler.isMouseGrabbed()) {
                  arg.mouseHandler.releaseMouse();
               }

               int i = setupTick - 100;
               int i2 = 0;

               for (int i3 = 0; i2 < PHASES.length && i >= i3 + PHASES[i2].fov; i2++) {
                  i3 += PHASES[i2].fov;
               }

               if (i2 >= PHASES.length) {
                  running = false;
                  SparringBot.active = false;
                  releaseKeys(arg);
                  KeyCodes.simulated = null;
                  tallyRecrits();
                  printReport();
                  return true;
               } else {
                  FightStyle fot2 = PHASES[i2];
                  if (i2 != phaseIndex) {
                     if (phaseIndex >= 0) {
                        ftf[phaseIndex] = SparringBot.hits - phaseStartHits;
                        ftg[phaseIndex] = SparringBot.critHits - phaseStartCrits;
                     }

                     phaseIndex = i2;
                     phaseStartTick = setupTick;
                     phaseStartHits = SparringBot.hits;
                     phaseStartCrits = SparringBot.critHits;
                     SparringBot.aggression = fot2.fox;
                     SparringBot.jumping = fot2.foy;
                     SparringBot.strafing = true;
                     SparringBot.active = true;
                     running = true;
                     System.out.println("duel phase " + fot2.fou);
                  }

                  ftf[i2] = SparringBot.hits - phaseStartHits;
                  ftg[i2] = SparringBot.critHits - phaseStartCrits;
                  if (TRACE && crosshairReady && lastAttackTick != tickCounter) {
                     System.out.println("duel skip " + fot2.fou + " " + hitTrace);
                  }

                  crosshairReady = false;
                  if (AURA_MODE == null) {
                     if (setupTick - phaseStartTick < 20) {
                        aimAtBot(arg, player2, entity2, fot2, i2);
                        walkToward(arg, player2, entity2, false);
                        return false;
                     } else {
                        aimAtBot(arg, player2, entity2, fot2, i2);
                        walkToward(arg, player2, entity2, fot2.fow);
                        return false;
                     }
                  } else {
                     driveAuraMode(arg, player2, entity2, fot2.fow && setupTick - phaseStartTick >= 20);
                     return false;
                  }
               }
            }
         }
      }
   }

   private static void driveAuraMode(Minecraft arg, LocalPlayer arg2, Entity arg3, boolean bl) {
      float f = MappedFieldAccess.getFloat(lastYawField, arg2, arg2.getYRot());
      float f2 = MappedFieldAccess.getFloat(lastPitchField, arg2, arg2.getXRot());
      if (!Float.isNaN(lastSentYaw)) {
         double d2 = Mth.wrapDegrees(f - lastSentYaw);
         double d3 = f2 - lastSentPitch;
         sentTurns.add(Math.sqrt(d2 * d2 + d3 * d3));
         if (KillAura.target() != null) {
            yawDeltas.add(d2);
            pitchDeltas.add(d3);
         } else {
            flushTurnBatch();
         }

         if (System.getenv("JLDLC_DUEL_AURA_TRACE") != null || Math.sqrt(d2 * d2 + d3 * d3) > 30.0) {
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "duel AURA big turn t=%d sent %.1f/%.1f -> %.1f/%.1f camera %.1f/%.1f target=%s %s",
                     tickCounter,
                     lastSentYaw,
                     lastSentPitch,
                     f,
                     f2,
                     arg2.getYRot(),
                     arg2.getXRot(),
                     KillAura.target(),
                     KillAura.debug()
                  )
               );
         }
      }

      lastSentYaw = f;
      lastSentPitch = f2;
      if (TOGGLE_TEST) {
         trackAuraToggle(arg2, f, f2);
      }

      Vec3 vec2 = arg2.getEyePosition();
      Vec3 vec = arg3.position();
      double d15 = Math.toDegrees(Math.atan2(vec.z - vec2.z, vec.x - vec2.x)) - 90.0;
      if ("silent".equals(AURA_MODE)) {
         if (--jitterCooldown <= 0) {
            jitterCooldown = 30 + random.nextInt(60);
            driftYaw = (random.nextDouble() - 0.5) * 6.0;
         }

         arg2.turn(driftYaw / 0.15, 0.0);
         if (Math.abs(Mth.wrapDegrees(d15 - arg2.getYRot())) > 90.0) {
            awayTicks++;
         }
      }

      trackedTicks++;
      double d4 = vec.x - arg2.getX();
      double d5 = vec.z - arg2.getZ();
      double d6 = Math.max(0.001, Math.sqrt(d4 * d4 + d5 * d5));
      distanceSum += d6;
      if (--strafeCooldown <= 0) {
         strafeCooldown = 15 + random.nextInt(30);
         strafeDir = random.nextInt(3) - 1;
      }

      boolean flag = Math.abs(arg2.getX() - arenaX) > 12.0 || Math.abs(arg2.getZ() - arenaZ) > 12.0;
      double d7 = d6 > 2.6 ? 1.0 : (d6 < 1.4 ? -1.0 : 0.0);
      double d8 = flag ? 0.0 : strafeDir;
      double d9 = d4 / d6 * d7 + d5 / d6 * d8;
      double d10 = d5 / d6 * d7 - d4 / d6 * d8;
      double d11 = Math.hypot(d9, d10);
      double d12 = 0.0;
      double d13 = 0.0;
      if (d11 > 1.0E-6) {
         double d14 = Math.toRadians(arg2.getYRot());
         d12 = (d10 * Math.cos(d14) - d9 * Math.sin(d14)) / d11;
         d13 = (d9 * Math.cos(d14) + d10 * Math.sin(d14)) / d11;
      }

      double d16 = Math.sin(Math.toRadians(22.5));
      heldKeys.clear();
      pressKey(arg, arg.options.keyUp, d12 > d16);
      pressKey(arg, arg.options.keyDown, d12 < -d16);
      pressKey(arg, arg.options.keyLeft, d13 > d16);
      pressKey(arg, arg.options.keyRight, d13 < -d16);
      arg.options.keyJump.setDown(bl);
      KeyCodes.simulated = heldKeys::contains;
   }

   private static void flushTurnBatch() {
      if (yawDeltas.size() >= 8) {
         fpz.add(yawDeltas.stream().mapToDouble(Double::doubleValue).toArray());
         pitchDeltaBatches.add(pitchDeltas.stream().mapToDouble(Double::doubleValue).toArray());
      }

      yawDeltas.clear();
      pitchDeltas.clear();
   }

   private static void trackAuraToggle(LocalPlayer arg, float f, float g) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("KillAura");
      int i = trackedTicks % 100;
      if (offTick >= 0) {
         int i2 = tickCounter - offTick;
         if (i2 > 0 && sentTurns.size() > 0) {
            maxTurnThisOff = Math.max(maxTurnThisOff, sentTurns.get(sentTurns.size() - 1));
         }

         double d2 = Math.hypot(Mth.wrapDegrees(f - arg.getYRot()), g - arg.getXRot());
         if (backInTicks < 0 && i2 > 0 && d2 < 1.0) {
            backInTicks = i2;
         }
      }

      if (i == 59 && offTick >= 0) {
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel AURA off #%d: view was %.1f deg from camera, back in %d ticks, max turn %.1f deg/tick",
                  offCount,
                  offViewOffset,
                  backInTicks,
                  maxTurnThisOff
               )
            );
         offCount++;
         if (maxTurnThisOff > 35.0) {
            snapCount++;
         }

         if (backInTicks < 0) {
            neverBackCount++;
         } else {
            backTickSum = backTickSum + backInTicks;
         }

         maxTurnOverall = Math.max(maxTurnOverall, maxTurnThisOff);
         offTick = -1;
      }

      if (i == 0 && module.isEnabled()) {
         offTick = tickCounter;
         offViewOffset = Math.hypot(Mth.wrapDegrees(f - arg.getYRot()), g - arg.getXRot());
         maxTurnThisOff = 0.0;
         backInTicks = -1;
         module.setEnabled(false);
      } else if (i == 60 && !module.isEnabled()) {
         module.setEnabled(true);
      }
   }

   private static void pressKey(Minecraft arg, KeyMapping arg2, boolean bl) {
      arg2.setDown(bl);
      Key obj = KeyBindingHelper.getBoundKeyOf(arg2);
      if (bl) {
         heldKeys.add(obj.getValue());
      }
   }

   private static void onClientTick(Minecraft arg) {
      tickCounter++;
      LocalPlayer player = arg.player;
      if (running && player != null && botEntityId >= 0) {
         int i = phaseIndex;
         Entity entity = arg.level.getEntity(botEntityId);
         if (entity != null) {
            if (System.getenv("JLDLC_DUEL_AURA_TRACE") != null) {
               System.out
                  .println(
                     String.format(
                        Locale.ROOT,
                        "duel AURA start t=%d yaw=%.1f sent=%.1f last=%.1f",
                        tickCounter,
                        player.getYRot(),
                        MappedFieldAccess.getFloat(lastYawField, player, Float.NaN),
                        player.yRotO
                     )
                  );
            }

            Integer num;
            while ((num = knockbackTicks.poll()) != null) {
               lastKnockTick = num;
               knockedAirborne = !player.onGround() && player.fallDistance > 0.0;
               knockCounts[i]++;
               if (knockedAirborne) {
                  midairKnockCounts[i]++;
               }
            }

            double d2 = player.getY() - player.yo;
            boolean flag = player.onGround();
            if (!flag && d2 < 0.0) {
               fallTicks++;
            } else {
               fallTicks = 0;
            }

            for (DuelAttackSample fpc2 : recentAttacks) {
               if (fpc2.land < 0 && flag) {
                  fpc2.land = tickCounter - fpc2.tick;
               }
            }

            if (wasOnGround && !flag && d2 > 0.0) {
               tallyJump(i);
               airHits = 0;
               chargedInAir = false;
               jumpCounts[i]++;
            }

            wasOnGround = flag;
            HitResult hit = arg.hitResult;
            boolean flag3 = hit != null && hit.getType() == Type.ENTITY && ((EntityHitResult)hit).getEntity() == entity;
            boolean flag2 = player.getAttackStrengthScale(0.5F) > 0.9F;
            crosshairReady = flag3 && flag2;
            if (TRACE && crosshairReady) {
               hitTrace = String.format(
                  Locale.ROOT,
                  "t=%d ground=%s fallTick=%d dy=%.3f fall=%.2f vy=%.3f sprintSent=%s charge=%.2f knock=%d contact=%d",
                  tickCounter,
                  flag,
                  fallTicks,
                  d2,
                  player.fallDistance,
                  player.getDeltaMovement().y,
                  ForwardKeyHold.serverSprinting(player),
                  player.getAttackStrengthScale(0.5F),
                  tickCounter - lastKnockTick,
                  contactTick < 0 ? -1 : tickCounter - contactTick
               );
            }

            if (flag3) {
               crosshairTicks[i]++;
               if (!flag && flag2) {
                  chargedInAir = true;
               }

               if (missTicks >= 5) {
                  endContact(i);
                  contactTick = tickCounter;
                  contactCharged = flag2;
                  contactCounted = false;
                  contactCounts[i]++;
                  if (flag2) {
                     chargedContactCounts[i]++;
                  }
               }

               missTicks = 0;
            } else {
               missTicks++;
               if (missTicks == 5) {
                  endContact(i);
               }
            }

            float f = entity instanceof LivingEntity living ? living.getHealth() : 0.0F;
            if (lastBotHealth >= 0.0F && f < lastBotHealth - 0.01F) {
               DuelAttackSample fpc6 = attackNearTick(tickCounter);
               if (fpc6 != null && fpc6.damage == 0.0F) {
                  fpc6.damage = lastBotHealth - f;
               }
            }

            lastBotHealth = f;

            Integer num2;
            while ((num2 = seenCritTicks.poll()) != null) {
               DuelAttackSample fpc3 = attackNearTick(num2);
               if (fpc3 != null) {
                  fpc3.seenCrit = true;
               }
            }

            long l = System.nanoTime();

            AttackEvent fpf2;
            while ((fpf2 = serverAttacks.peek()) != null) {
               serverAttacks.poll();
               DuelAttackSample fpc4 = attackNearNanos(fpf2.nanos);
               if (fpc4 != null && fpc4.serverCrit == null) {
                  fpc4.serverCrit = fpf2.crit;
                  if (fpc4.clientCrit && !fpf2.crit) {
                     System.out
                        .println(
                           String.format(
                              Locale.ROOT,
                              "duel client-crit rejected: fallTick=%d land=%d charge=%.2f server fall=%.3f ground=%s sprint=%s charge=%.2f",
                              fpc4.fallTick,
                              fpc4.land,
                              fpc4.charge,
                              fpf2.fall,
                              fpf2.ground,
                              fpf2.sprint,
                              fpf2.charge
                           )
                        );
                  }
               }
            }

            ServerDamageEvent foo2;
            while ((foo2 = serverDamageEvents.peek()) != null) {
               serverDamageEvents.poll();
               DuelAttackSample fpc5 = attackNearNanos(foo2.fop);
               if (fpc5 != null) {
                  fpc5.serverDamage = fpc5.serverDamage + foo2.foq;
               }
            }

            while (!recentAttacks.isEmpty() && tickCounter - recentAttacks.peekFirst().tick > 40 && l - recentAttacks.peekFirst().nanos > 1000000000L) {
               recentAttacks.pollFirst();
            }
         }
      }
   }

   private static double envDouble(String string, double d) {
      return envDoubleAt(string, d, 0);
   }

   private static double envDoubleAt(String string, double d, int i) {
      String text = System.getenv(string);
      if (text == null) {
         return d;
      } else {
         String[] texts = text.split(",");
         return Double.parseDouble(texts[Math.min(i, texts.length - 1)].trim());
      }
   }

   private static void recordAttack(Minecraft arg, Entity arg2) {
      LocalPlayer player = arg.player;
      if (running && arg2.getId() == botEntityId && player != null) {
         if (arg.hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() == arg2) {
            AABB box = arg2.getBoundingBox();
            hitHeights.add((entityHitResult.getLocation().y - box.minY) / (box.maxY - box.minY));
         }

         DuelAttackSample fpc2 = new DuelAttackSample();
         fpc2.phase = phaseIndex;
         fpc2.tick = tickCounter;
         fpc2.nanos = System.nanoTime();
         fpc2.charge = player.getAttackStrengthScale(0.5F);
         fpc2.sprintSent = ForwardKeyHold.serverSprinting(player);
         fpc2.clientCrit = fpc2.charge > 0.9F
            && player.fallDistance > 0.0
            && !player.onGround()
            && !player.onClimbable()
            && !player.isInWater()
            && !player.hasEffect(MobEffects.BLINDNESS)
            && !player.isPassenger()
            && !fpc2.sprintSent;
         fpc2.fallTick = fallTicks;
         lastAttackTick = tickCounter;
         fpc2.sinceKnock = tickCounter - lastKnockTick;
         fpc2.midAirKnock = knockedAirborne;
         attacks.add(fpc2);
         recentAttacks.add(fpc2);
         airHits++;
         if (contactTick >= 0 && !contactCounted) {
            contactCounted = true;
            if (contactCharged) {
               int i = tickCounter - contactTick;
               reactionHist[fpc2.phase][i <= 0 ? 0 : (i == 1 ? 1 : (i == 2 ? 2 : (i <= 5 ? 3 : 4)))]++;
            }

            hitContactCounts[fpc2.phase]++;
         }
      }
   }

   private static DuelAttackSample attackNearTick(int i) {
      DuelAttackSample fpc2 = null;

      for (DuelAttackSample fpc3 : recentAttacks) {
         if (fpc3.tick <= i && i - fpc3.tick <= 8) {
            fpc2 = fpc3;
         }
      }

      return fpc2;
   }

   private static DuelAttackSample attackNearNanos(long l) {
      DuelAttackSample fpc2 = null;

      for (DuelAttackSample fpc3 : recentAttacks) {
         if (fpc3.nanos <= l && l - fpc3.nanos < 400000000L) {
            fpc2 = fpc3;
         }
      }

      return fpc2;
   }

   private static void tallyJump(int i) {
      if (i >= 0 && jumpCounts[i] != 0) {
         if (airHits > 0) {
            jumpsWithHit[i]++;
         }

         if (airHits > 1) {
            jumpsWithDoubleHit[i]++;
         }

         if (chargedInAir) {
            chanceJumps[i]++;
            if (airHits > 0) {
               chanceJumpsWithHit[i]++;
            }
         }
      }
   }

   private static void endContact(int i) {
      if (contactTick >= 0 && contactCharged && !contactCounted && i >= 0) {
         reactionHist[i][5]++;
      }

      contactTick = -1;
   }

   private static void tallyRecrits() {
      for (DuelAttackSample fpc2 : attacks) {
         if (fpc2.sinceKnock >= 0 && fpc2.sinceKnock <= 15) {
            boolean flag = fpc2.serverCrit != null ? fpc2.serverCrit : fpc2.seenCrit;
            if (flag) {
               recritCounts[fpc2.phase]++;
               recritDelaySum[fpc2.phase] = recritDelaySum[fpc2.phase] + fpc2.sinceKnock;
               if (fpc2.midAirKnock && fpc2.sinceKnock <= 2) {
                  fastMidairRecrits[fpc2.phase]++;
               }
            }
         }
      }
   }

   private static void aimAtBot(Minecraft arg, LocalPlayer arg2, Entity arg3, FightStyle arg4, int i) {
      System.arraycopy(botPositions, 0, botPositions, 1, botPositions.length - 1);
      botPositions[0] = arg3.position();

      for (int i2 = 1; i2 < botPositions.length; i2++) {
         if (botPositions[i2] == null) {
            botPositions[i2] = botPositions[0];
         }
      }

      if (--jitterCooldown <= 0) {
         jitterCooldown = 6 + random.nextInt(14);
         strafeOffset = (random.nextFloat() - 0.5F) * 0.5F;
         aimHeightOffset = 0.8F + random.nextFloat() * 0.8F;
         aimSpeedScale = 0.7F + random.nextFloat() * 0.6F;
      }

      int i3 = 2 + random.nextInt(2);
      Vec3 vec = botPositions[i3];
      Vec3 vec2 = botPositions[i3].subtract(botPositions[i3 + 1]);
      Vec3 vec3 = vec.add(vec2.scale(i3 * 0.6));
      Vec3 vec4 = arg2.getEyePosition();
      double d = vec3.x - vec4.x;
      double d2 = vec3.z - vec4.z;
      double d3 = Math.max(0.001, Math.sqrt(d * d + d2 * d2));
      double d4 = -d2 / d3;
      double d5 = d / d3;
      double d6 = vec3.x + d4 * strafeOffset - vec4.x;
      double d7 = vec3.z + d5 * strafeOffset - vec4.z;
      double d8 = vec3.y + aimHeightOffset - vec4.y;
      float f = (float)(Mth.atan2(d7, d6) * 180.0F / (float)Math.PI) - 90.0F;
      float f2 = (float)(-(Mth.atan2(d8, Math.sqrt(d6 * d6 + d7 * d7)) * 180.0F / (float)Math.PI));
      if (flailTicks > 0) {
         flailTicks--;
         f += flailYaw;
      } else if (--flailInterval <= 0) {
         flailInterval = 90 + random.nextInt(120);
         flailTicks = 5 + random.nextInt(10);
         flailYaw = (random.nextBoolean() ? 1 : -1) * (35.0F + random.nextFloat() * 40.0F);
      }

      float f3 = arg4.foz * aimSpeedScale;
      float f4 = Mth.wrapDegrees(f - arg2.getYRot());
      float f5 = f2 - arg2.getXRot();
      float f6 = Mth.clamp(f4 * 0.55F, -f3, f3) + (float)random.nextGaussian() * 0.35F;
      float f7 = Mth.clamp(f5 * 0.35F, -f3 * 0.6F, f3 * 0.6F) + (float)random.nextGaussian() * 0.2F;
      arg2.turn(f6 / 0.15F, f7 / 0.15F);
      double d9 = Math.sqrt(f6 * f6 + f7 * f7);
      turnSum[i] = turnSum[i] + d9;
      turnMax[i] = Math.max(turnMax[i], d9);
      turnSamples[i]++;
      allTurns.add(d9);
   }

   private static void walkToward(Minecraft arg, LocalPlayer arg2, Entity arg3, boolean bl) {
      double d = arg3.getX() - arg2.getX();
      double d2 = arg3.getZ() - arg2.getZ();
      double d3 = Math.sqrt(d * d + d2 * d2);
      if (--strafeCooldown <= 0) {
         strafeCooldown = 15 + random.nextInt(30);
         strafeDir = random.nextInt(3) - 1;
      }

      boolean flag = Math.abs(arg2.getX() - arenaX) > 12.0 || Math.abs(arg2.getZ() - arenaZ) > 12.0;
      arg.options.keyUp.setDown(d3 > 2.6);
      arg.options.keyDown.setDown(d3 < 1.4);
      arg.options.keyLeft.setDown(!flag && strafeDir < 0);
      arg.options.keyRight.setDown(!flag && strafeDir > 0);
      arg.options.keyJump.setDown(bl);
   }

   private static void releaseKeys(Minecraft arg) {
      arg.options.keyUp.setDown(false);
      arg.options.keyDown.setDown(false);
      arg.options.keyLeft.setDown(false);
      arg.options.keyRight.setDown(false);
      arg.options.keyJump.setDown(false);
   }

   private static Entity findBot(Minecraft arg) {
      if (botEntityId >= 0) {
         Entity entity = arg.level.getEntity(botEntityId);
         if (entity != null) {
            return entity;
         }
      }

      for (Player player : arg.level.players()) {
         if ("JldlcBot".equals(player.getGameProfile().name())) {
            botEntityId = player.getId();
            return player;
         }
      }

      return null;
   }

   private static void registerHooks(Minecraft arg) {
      if (!hooksRegistered) {
         hooksRegistered = true;
         ClientTickEvents.START_CLIENT_TICK.register(DuelTestHarness::onClientTick);
         AttackEntityCallback.EVENT
            .register(
               (AttackEntityCallback)(argx, arg2, arg3, arg4, arg5) -> {
                  if (arg2.isClientSide()) {
                     recordAttack(Minecraft.getInstance(), arg4);
                     return InteractionResult.PASS;
                  } else if (running && arg4.getId() == SparringBot.spawned && argx.getUUID().equals(ownUuid)) {
                     float f2 = argx.getAttackStrengthScale(0.5F);
                     boolean flag = f2 > 0.9F
                        && argx.fallDistance > 0.0
                        && !argx.onGround()
                        && !argx.onClimbable()
                        && !argx.isInWater()
                        && !argx.isPassenger()
                        && !argx.isSprinting();
                     serverAttacks.add(new AttackEvent(System.nanoTime(), flag, f2, argx.fallDistance, argx.onGround(), argx.isSprinting()));
                     return InteractionResult.PASS;
                  } else {
                     return InteractionResult.PASS;
                  }
               }
            );
         ServerLivingEntityEvents.AFTER_DAMAGE.register((AfterDamage)(argx, arg2, f, g, bl) -> {
            if (running && argx.getId() == SparringBot.spawned) {
               serverDamageEvents.add(new ServerDamageEvent(System.nanoTime(), g));
            }
         });
         PacketChannelHook.listen(argx -> {
            if (argx instanceof ClientboundAnimatePacket entityAnimationS2CPacket && entityAnimationS2CPacket.getId() == botEntityId && entityAnimationS2CPacket.getAction() == 4) {
               seenCritTicks.add(tickCounter);
            } else if (argx instanceof ClientboundSetEntityMotionPacket entityVelocityUpdateS2CPacket && entityVelocityUpdateS2CPacket.getId() == ownEntityId && running) {
               knockbackTicks.add(tickCounter);
            }
         });
      }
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
               ((BoolSetting)setting).set(true);
               break;
            case "Mobs":
            case "Record":
               ((BoolSetting)setting).set(false);
               break;
            case "Reaction":
            case "Delay":
               ((NumberSetting)setting).set(0.0);
         }
      }

      module.setEnabled(AURA_MODE == null && !"1".equals(System.getenv("JLDLC_DUEL_OFF")));
      if (AURA_MODE != null) {
         Module module2 = Jldlc.getInstance().getModuleManager().getByName("KillAura");

         for (Setting setting2 : module2.getSettings()) {
            String text3 = setting2.getName();
            switch (text3) {
               case "Rotation":
                  ((EnumSetting)setting2)
                     .set("client".equals(AURA_MODE) ? "Client" : "Silent");
                  break;
               case "Crits":
               case "Move fix":
               case "Players":
                  ((BoolSetting)setting2).set(true);
                  break;
               case "Mobs":
               case "Through walls":
                  ((BoolSetting)setting2).set(false);
                  break;
               case "Aim":
                  ((EnumSetting)setting2)
                     .set(
                        "shard".equals(System.getenv("JLDLC_DUEL_AURA_AIM"))
                           ? "Shard"
                           : "Neural"
                     );
                  break;
               case "Priority":
                  ((EnumSetting)setting2).set("Angle");
                  break;
               case "Items":
                  ((EnumSetting)setting2).set("Weapons");
                  break;
               case "Vertical":
                  ((NumberSetting)setting2).set(envDouble("JLDLC_DUEL_AURA_VERTICAL", 1.0));
                  break;
               case "Aim height":
                  ((EnumSetting)setting2)
                     .set(
                        System.getenv("JLDLC_DUEL_AURA_HEIGHT") == null
                           ? "Model"
                           : "Custom"
                     );
                  break;
               case "Height from":
                  ((NumberSetting)setting2).set(envDoubleAt("JLDLC_DUEL_AURA_HEIGHT", 0.45, 0));
                  break;
               case "Height to":
                  ((NumberSetting)setting2).set(envDoubleAt("JLDLC_DUEL_AURA_HEIGHT", 0.85, 1));
            }
         }

         String text2 = System.getenv("JLDLC_DUEL_AURA_MODEL");
         NeuroProfile tiq2 = text2 == null ? null : NeuroProfile.open(text2);
         KillAura.useStudio(tiq2);
         System.out
            .println(
               "duel AURA model: "
                  + (
                     tiq2 == null
                        ? "Profile 1"
                        : tiq2.name
                           + " ("
                           + (tiq2.auraModel() == null ? "NO aura.f2m" : "aura.f2m")
                           + ")"
                  )
            );
         module2.setEnabled(true);
      }

      Jldlc.getInstance().getModuleManager().getByName("AutoSprint").setEnabled(true);

      for (String text4 : new String[]{
         "AimAssist", "NoJumpDelay", "AutoMace", "AutoTotem"
      }) {
         Module module3 = Jldlc.getInstance().getModuleManager().getByName(text4);
         if (module3 != null) {
            module3.setEnabled(false);
         }
      }
   }

   private static void printReport() {
      StringBuilder stringBuilder = new StringBuilder(
         "phase,tick,clientCrit,serverCrit,seenCrit,charge,fallTick,land,sinceKnock,midAirKnock,sprintSent,damage,serverDamage\n"
      );
      int[] is = new int[8];

      for (int i = 0; i < PHASES.length; i++) {
         int i2 = 0;
         int i3 = 0;
         int i4 = 0;
         int i5 = 0;
         int i6 = 0;
         int i7 = 0;
         int i8 = 0;
         int i9 = 0;
         double d2 = 0.0;
         int i10 = 0;
         double d3 = 0.0;
         int i11 = 0;
         double d4 = 0.0;
         double d5 = 0.0;
         float f = 1.0F;
         int[] is2 = new int[8];

         for (DuelAttackSample fpc2 : attacks) {
            if (fpc2.phase == i) {
               i2++;
               d5 += fpc2.charge;
               f = Math.min(f, fpc2.charge);
               if (fpc2.clientCrit) {
                  i3++;
                  is2[Math.min(7, fpc2.fallTick)]++;
               }

               if (fpc2.serverCrit != null) {
                  i5++;
                  if (fpc2.serverCrit) {
                     i4++;
                  } else if (fpc2.clientCrit) {
                     i9++;
                  }
               }

               if (fpc2.seenCrit) {
                  i6++;
               }

               if (fpc2.clientCrit && fpc2.land >= 1 && fpc2.land <= 2) {
                  i7++;
                  if (Boolean.FALSE.equals(fpc2.serverCrit)) {
                     i8++;
                  }
               }

               if (fpc2.damage > 0.0F) {
                  if (fpc2.seenCrit) {
                     d2 += fpc2.damage;
                     i10++;
                  } else {
                     d3 += fpc2.damage;
                     i11++;
                  }
               }

               d4 += fpc2.serverDamage;
               stringBuilder.append(
                  String.format(
                     Locale.ROOT,
                     "%s,%d,%s,%s,%s,%.3f,%d,%d,%d,%s,%s,%.2f,%.2f%n",
                     PHASES[i].fou,
                     fpc2.tick,
                     fpc2.clientCrit,
                     fpc2.serverCrit,
                     fpc2.seenCrit,
                     fpc2.charge,
                     fpc2.fallTick,
                     fpc2.land,
                     fpc2.sinceKnock,
                     fpc2.midAirKnock,
                     fpc2.sprintSent,
                     fpc2.damage,
                     fpc2.serverDamage
                  )
               );
            }
         }

         is[0] += i2;
         is[1] += i3;
         is[2] += i4;
         is[3] += i6;
         is[4] += i9;
         double d10 = PHASES[i].fov / 20.0;
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel %s: hits=%d (%.2f/s) crit client=%d seen=%d server=%d/%d rejected=%d late=%d lateFail=%d charge avg=%.3f min=%.3f",
                  PHASES[i].fou,
                  i2,
                  i2 / d10,
                  i3,
                  i6,
                  i4,
                  i5,
                  i9,
                  i7,
                  i8,
                  i2 == 0 ? 0.0 : d5 / i2,
                  f
               )
            );
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel %s: damage crit avg=%.2f (%d) plain avg=%.2f (%d) server total=%.1f  crit fall tick hist=%s",
                  PHASES[i].fou,
                  i10 == 0 ? 0.0 : d2 / i10,
                  i10,
                  i11 == 0 ? 0.0 : d3 / i11,
                  i11,
                  d4,
                  Arrays.toString(Arrays.copyOfRange(is2, 1, 8))
               )
            );
         if (PHASES[i].fow) {
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "duel %s: jumps=%d with hit=%d double=%d | jumps with a chance=%d hit=%d (%.0f%%)",
                     PHASES[i].fou,
                     jumpCounts[i],
                     jumpsWithHit[i],
                     jumpsWithDoubleHit[i],
                     chanceJumps[i],
                     chanceJumpsWithHit[i],
                     chanceJumps[i] == 0 ? 0.0 : 100.0 * chanceJumpsWithHit[i] / chanceJumps[i]
                  )
               );
         }

         int[] is3 = reactionHist[i];
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel %s: contacts=%d charged=%d hit=%d reaction(charged) 0t=%d 1t=%d 2t=%d 3-5t=%d 6+t=%d none=%d",
                  PHASES[i].fou,
                  contactCounts[i],
                  chargedContactCounts[i],
                  hitContactCounts[i],
                  is3[0],
                  is3[1],
                  is3[2],
                  is3[3],
                  is3[4],
                  is3[5]
               )
            );
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel %s: knockbacks=%d midair=%d recrits(<=15t)=%d avg delay=%.1f fast midair recrits=%d | bot hits=%d crits=%d",
                  PHASES[i].fou,
                  knockCounts[i],
                  midairKnockCounts[i],
                  recritCounts[i],
                  recritCounts[i] == 0 ? 0.0 : (double)recritDelaySum[i] / recritCounts[i],
                  fastMidairRecrits[i],
                  ftf[i],
                  ftg[i]
               )
            );
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel %s: aim turn avg=%.1f max=%.1f deg/tick, crosshair on bot %.0f%% of ticks",
                  PHASES[i].fou,
                  turnSamples[i] == 0 ? 0.0 : turnSum[i] / turnSamples[i],
                  turnMax[i],
                  turnSamples[i] == 0 ? 0.0 : 100.0 * crosshairTicks[i] / turnSamples[i]
               )
            );
      }

      allTurns.sort(Double::compare);
      double d6 = allTurns.isEmpty() ? 0.0 : allTurns.get((int)(allTurns.size() * 0.95));
      System.out
         .println(
            String.format(
               Locale.ROOT,
               "duel RESULT hits=%d crits client=%d seen=%d server=%d rejected=%d aim p95=%.1f deg/tick",
               is[0],
               is[1],
               is[3],
               is[2],
               is[4],
               d6
            )
         );
      if (AURA_MODE != null) {
         sentTurns.sort(Double::compare);
         double d7 = sentTurns.isEmpty() ? 0.0 : sentTurns.get((int)(sentTurns.size() * 0.95));
         double d8 = sentTurns.isEmpty() ? 0.0 : sentTurns.get(sentTurns.size() - 1);
         double d9 = sentTurns.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel AURA %s: sent turn avg=%.1f p95=%.1f max=%.1f deg/tick, camera away from bot %.0f%%, avg distance %.2f",
                  AURA_MODE,
                  d9,
                  d7,
                  d8,
                  trackedTicks == 0 ? 0.0 : 100.0 * awayTicks / trackedTicks,
                  trackedTicks == 0 ? 0.0 : distanceSum / trackedTicks
               )
            );
         if (TOGGLE_TEST) {
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "duel AURA OFF RESULT turned off %d times: snaps(>35/tick)=%d not back in 59 ticks=%d avg back in %.1f ticks, max turn after off %.1f deg/tick",
                     offCount,
                     snapCount,
                     neverBackCount,
                     offCount - neverBackCount == 0 ? 0.0 : backTickSum / (offCount - neverBackCount),
                     maxTurnOverall
                  )
               );
         }

         hitHeights.sort(Double::compare);
         if (!hitHeights.isEmpty()) {
            int i12 = hitHeights.size();
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "duel AURA hit height (0 feet, 1 top): p10=%.2f median=%.2f p90=%.2f min=%.2f max=%.2f of %d",
                     hitHeights.get(i12 / 10),
                     hitHeights.get(i12 / 2),
                     hitHeights.get(i12 * 9 / 10),
                     hitHeights.get(0),
                     hitHeights.get(i12 - 1),
                     i12
                  )
               );
         }

         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "duel AURA turns >20=%d >30=%d >40=%d of %d",
                  sentTurns.stream().filter(double_ -> double_ > 20.0).count(),
                  sentTurns.stream().filter(double_ -> double_ > 30.0).count(),
                  sentTurns.stream().filter(double_ -> double_ > 40.0).count(),
                  sentTurns.size()
               )
            );
         flushTurnBatch();
         NeuroProfile tiq2 = KillAura.studioProfile();
         if (tiq2 == null && System.getenv("JLDLC_DUEL_AURA_REF") != null) {
            tiq2 = NeuroProfile.open(System.getenv("JLDLC_DUEL_AURA_REF"));
         }

         ArrayList list = new ArrayList();
         if (tiq2 != null) {
            list.addAll(tiq2.tapes());
         }

         for (String text : (Iterable<String>)(AimSimilarityAnalyzer.report(fpz, pitchDeltaBatches, list))) {
            System.out.println("duel AURA motion " + text);
         }
      }

      try {
         Path path = Path.of("jldlc-duel.csv");
         Files.writeString(path, stringBuilder.toString(), StandardCharsets.UTF_8);
         System.out.println("duel csv " + path.toAbsolutePath());
      } catch (IOException iOException) {
         System.out.println("duel csv failed " + iOException);
      }
   }

   private static FightStyle[] selectPhases() {
      String text = System.getenv("JLDLC_DUEL_ONLY");
      if (text == null) {
         return DEFAULT_PHASES;
      } else {
         ArrayList list = new ArrayList();

         for (String text2 : text.split(",")) {
            for (FightStyle fot2 : DEFAULT_PHASES) {
               if (fot2.fou.equals(text2.trim())) {
                  list.add(fot2);
               }
            }
         }

         return (FightStyle[])list.toArray(new FightStyle[0]);
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
