package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.combat.KillAura;
import java.lang.reflect.Field;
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
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class OrbitSelfTest {
   private static final OrbitPattern[] ALL_SCENARIOS = new OrbitPattern[]{
      new OrbitPattern("strafe-stand", 500, 1, false, 0.0, false),
      new OrbitPattern("strafe-jump", 700, 1, true, 0.0, false),
      new OrbitPattern("sprint-jump", 700, 2, true, 0.0, false),
      new OrbitPattern("sprint-stand", 500, 2, false, 0.0, false),
      new OrbitPattern("fight-jump", 700, 1, true, 0.7, false),
      new OrbitPattern("fight-move", 700, 1, true, 0.7, true),
      new OrbitPattern("fight-sprint-move", 700, 2, true, 0.7, true),
      new OrbitPattern("fight-sprint-jump", 700, 2, true, 1.0, false)
   };
   private static final OrbitPattern[] SCENARIOS = filterScenarios();
   private static final int gnu = 100;
   private static final int gnv = 20;
   private static final boolean TRACE_ENABLED = System.getenv("JLDLC_ORBIT_TRACE") != null;
   private static final Field SERVER_YAW_FIELD = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3941",
      "F"
   );
   private static final Field SERVER_PITCH_FIELD = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3925", "F"
   );
   private static final OrbitScenarioStats[] SCENARIO_STATS = new OrbitScenarioStats[SCENARIOS.length];
   private static final ConcurrentLinkedQueue<ServerHitRecord> serverHits = new ConcurrentLinkedQueue<>();
   private static final Random random = new Random(23L);
   private static volatile boolean running;
   private static volatile int attackTicks;
   private static volatile int botEntityId = -1;
   private static volatile UUID playerUuid;
   private static volatile int currentScenario = -1;
   private static boolean listenersRegistered;
   private static int ticks;
   private static int scenarioStartTick;
   private static double arenaX;
   private static double arenaY;
   private static double arenaZ;
   private static int lastAttackTick = -1;
   private static AttackTickState lastAttackState;
   private static int readySinceTick = -1;
   private static boolean wasOnGround = true;
   private static boolean inJump;
   private static boolean jumpHit;
   private static boolean jumpChance;
   private static float lastServerYaw = Float.NaN;
   private static float lastServerPitch;
   private static double turnDelta;
   private static int turnChangeCountdown;
   private static long lastHitNanos;
   private static boolean jumpServerCrit;
   private static final Set<Integer> simulatedKeys = new HashSet<>();
   private static volatile int playerEntityId = -1;
   private static final ConcurrentLinkedQueue<Integer> knockbackTicks = new ConcurrentLinkedQueue<>();
   private static int strafeCountdown;
   private static int strafeDirection;

   private OrbitSelfTest() {
   }

   private static OrbitPattern[] filterScenarios() {
      String text = System.getenv("JLDLC_ORBIT_ONLY");
      if (text != null && !text.isBlank()) {
         List list = Arrays.asList(text.split(","));
         return Arrays.stream(ALL_SCENARIOS).filter(arg -> list.contains(arg.gmy)).toArray(OrbitPattern[]::new);
      } else {
         return ALL_SCENARIOS;
      }
   }

   static boolean tick(Minecraft arg) {
      ticks++;
      LocalPlayer player2 = arg.player;
      registerListeners();
      if (ticks == 1) {
         int i4 = Mth.floor(player2.getX());
         int i5 = Mth.floor(player2.getY());
         int i6 = Mth.floor(player2.getZ());
         arenaX = i4 + 0.5;
         arenaY = i5;
         arenaZ = i6 + 0.5;
         playerUuid = player2.getUUID();
         playerEntityId = player2.getId();
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "time set day");
         sendCommand(arg, "weather clear");
         sendCommand(arg, "effect give @s resistance 99999 4 true");
         sendCommand(arg, "effect give @s saturation 99999 4 true");
         sendCommand(arg, "clear @s");
         sendCommand(arg, "kill @e[type=!player]");
         sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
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
      } else if (ticks == 8) {
         double d4 = arenaX + 2.7;
         arg.getSingleplayerServer().execute(() -> SparringBot.spawn(arg.getSingleplayerServer(), playerUuid, d4, arenaY, arenaZ));
         return false;
      } else {
         if (ticks == 40) {
            configureKillAura();
         }

         if (ticks < 100) {
            if (ticks > 20) {
               findBot(arg);
            }

            return false;
         } else {
            PacketChannelHook.ensure(arg);
            Entity entity2 = findBot(arg);
            if (entity2 == null) {
               System.out.println("orbit test FAIL no bot");
               return true;
            } else {
               if (arg.mouseHandler.isMouseGrabbed()) {
                  arg.mouseHandler.releaseMouse();
               }

               int i = ticks - 100;
               int i2 = 0;

               for (int i3 = 0; i2 < SCENARIOS.length && i >= i3 + SCENARIOS[i2].gmz; i2++) {
                  i3 += SCENARIOS[i2].gmz;
               }

               if (i2 >= SCENARIOS.length) {
                  running = false;
                  SparringBot.active = false;
                  SparringBot.orbit = 0;
                  arg.options.keyJump.setDown(false);
                  releaseAllKeys(arg);
                  printReport();
                  return true;
               } else {
                  OrbitPattern gmx2 = SCENARIOS[i2];
                  if (i2 != currentScenario) {
                     snapshotStats();
                     if (inJump && currentScenario >= 0) {
                        recordJumpOutcome(SCENARIO_STATS[currentScenario]);
                     }

                     inJump = false;
                     currentScenario = i2;
                     scenarioStartTick = ticks;
                     SCENARIO_STATS[i2] = new OrbitScenarioStats();
                     SparringBot.orbit = gmx2.gna;
                     SparringBot.jumping = true;
                     SparringBot.aggression = gmx2.gnc;
                     SparringBot.active = true;
                     SparringBot.orbitRadiusSum = 0.0;
                     SparringBot.orbitTurnSum = 0.0;
                     SparringBot.orbitTicks = 0;
                     lastAttackState = null;
                     readySinceTick = -1;
                     running = true;
                     System.out.println("orbit phase " + gmx2.gmy);
                  }

                  if (--turnChangeCountdown <= 0) {
                     turnChangeCountdown = 30 + random.nextInt(60);
                     turnDelta = (random.nextDouble() - 0.5) * 6.0;
                  }

                  player2.turn(turnDelta / 0.15, 0.0);
                  arg.options.keyJump.setDown(gmx2.gnb && ticks - scenarioStartTick >= 20);
                  simulateKeys(arg, player2, entity2, gmx2.gnd && ticks - scenarioStartTick >= 20);
                  float f = MappedFieldAccess.getFloat(SERVER_YAW_FIELD, player2, player2.getYRot());
                  float f2 = MappedFieldAccess.getFloat(SERVER_PITCH_FIELD, player2, player2.getXRot());
                  if (!Float.isNaN(lastServerYaw) && ticks - scenarioStartTick >= 20) {
                     double d2 = Mth.wrapDegrees(f - lastServerYaw);
                     double d3 = f2 - lastServerPitch;
                     SCENARIO_STATS[i2].turns.add(Math.sqrt(d2 * d2 + d3 * d3));
                  }

                  lastServerYaw = f;
                  lastServerPitch = f2;
                  return false;
               }
            }
         }
      }
   }

   private static void simulateKeys(Minecraft arg, LocalPlayer arg2, Entity arg3, boolean bl) {
      simulatedKeys.clear();
      if (!bl) {
         pressKey(arg.options.keyUp, false);
         pressKey(arg.options.keyDown, false);
         pressKey(arg.options.keyLeft, false);
         pressKey(arg.options.keyRight, false);
         KeyCodes.simulated = simulatedKeys::contains;
      } else {
         double d = arg3.getX() - arg2.getX();
         double d2 = arg3.getZ() - arg2.getZ();
         double d3 = Math.max(0.001, Math.sqrt(d * d + d2 * d2));
         if (--strafeCountdown <= 0) {
            strafeCountdown = 15 + random.nextInt(30);
            strafeDirection = random.nextInt(3) - 1;
         }

         boolean flag = Math.abs(arg2.getX() - arenaX) > 11.0 || Math.abs(arg2.getZ() - arenaZ) > 11.0;
         double d4 = d3 > 3.0 ? 1.0 : (d3 < 2.0 ? -1.0 : 0.0);
         double d5 = flag ? 0.0 : strafeDirection;
         double d6 = d / d3 * d4 + d2 / d3 * d5;
         double d7 = d2 / d3 * d4 - d / d3 * d5;
         if (flag) {
            d6 = arenaX - arg2.getX();
            d7 = arenaZ - arg2.getZ();
         }

         double d8 = Math.hypot(d6, d7);
         double d9 = 0.0;
         double d10 = 0.0;
         if (d8 > 1.0E-6) {
            double d11 = Math.toRadians(arg2.getYRot());
            d9 = (d7 * Math.cos(d11) - d6 * Math.sin(d11)) / d8;
            d10 = (d6 * Math.cos(d11) + d7 * Math.sin(d11)) / d8;
         }

         double d12 = Math.sin(Math.toRadians(22.5));
         pressKey(arg.options.keyUp, d9 > d12);
         pressKey(arg.options.keyDown, d9 < -d12);
         pressKey(arg.options.keyLeft, d10 > d12);
         pressKey(arg.options.keyRight, d10 < -d12);
         KeyCodes.simulated = simulatedKeys::contains;
      }
   }

   private static void pressKey(KeyMapping arg, boolean bl) {
      arg.setDown(bl);
      if (bl) {
         simulatedKeys.add(KeyBindingHelper.getBoundKeyOf(arg).getValue());
      }
   }

   private static void releaseAllKeys(Minecraft arg) {
      arg.options.keyUp.setDown(false);
      arg.options.keyDown.setDown(false);
      arg.options.keyLeft.setDown(false);
      arg.options.keyRight.setDown(false);
      KeyCodes.simulated = null;
   }

   private static void snapshotStats() {
      if (currentScenario >= 0 && SCENARIO_STATS[currentScenario] != null) {
         OrbitScenarioStats gnl2 = SCENARIO_STATS[currentScenario];
         gnl2.radius = SparringBot.orbitRadiusSum;
         gnl2.spin = SparringBot.orbitTurnSum;
         gnl2.orbitTicks = SparringBot.orbitTicks;
      }
   }

   private static void onClientTick(Minecraft arg) {
      attackTicks++;
      LocalPlayer player = arg.player;
      if (running && player != null && botEntityId >= 0 && currentScenario >= 0) {
         Entity entity = arg.level.getEntity(botEntityId);
         if (entity != null) {
            OrbitScenarioStats gnl2 = SCENARIO_STATS[currentScenario];
            long l = System.nanoTime();
            if (lastHitNanos != 0L && l - lastHitNanos < 10000000L) {
               gnl2.bursts++;
            }

            lastHitNanos = l;

            ServerHitRecord gng2;
            while ((gng2 = serverHits.poll()) != null) {
               gnl2.serverHits++;
               if (gng2.crit) {
                  gnl2.serverCrits++;
                  if (inJump) {
                     jumpServerCrit = true;
                  }
               }
            }

            while (knockbackTicks.poll() != null) {
               gnl2.knocks++;
            }

            if (lastAttackState != null && lastAttackState.phase == currentScenario) {
               recordAttack(lastAttackState, lastAttackTick == lastAttackState.tick);
            }

            if (ticks - scenarioStartTick < 20) {
               lastAttackState = null;
            } else {
               Vec3 vec = player.getEyePosition();
               AABB box = entity.getBoundingBox();
               Vec3 vec2 = vec.add(player.getViewVector(1.0F).scale(3.0));
               AttackTickState gno2 = new AttackTickState();
               gno2.tick = attackTicks;
               gno2.phase = currentScenario;
               gno2.charged = player.getAttackStrengthScale(0.5F) > 0.9F;
               gno2.reach = box.distanceToSqr(vec) <= 9.0;
               gno2.aimed = box.contains(vec) || box.clip(vec, vec2).isPresent();
               gno2.ground = player.onGround();
               gno2.crit = !gno2.ground && player.fallDistance > 0.0;
               gno2.why = KillAura.debug();
               double d = box.distanceToSqr(vec);
               if (d <= 16.0) {
                  gnl2.nearTicks++;
                  if (KillAura.target() == null) {
                     gnl2.lostTicks++;
                  }
               }

               if (d > 9.0) {
                  gnl2.farTicks++;
               }

               Vec3 vec3 = box.getCenter();
               double d2 = vec3.x - vec.x;
               double d3 = vec3.z - vec.z;
               gno2.yawErr = Mth.wrapDegrees(Math.toDegrees(Math.atan2(d3, d2)) - 90.0 - player.getYRot());
               gno2.pitchErr = -Math.toDegrees(Math.atan2(vec3.y - vec.y, Math.hypot(d2, d3))) - player.getXRot();
               if (wasOnGround && !gno2.ground && player.getDeltaMovement().y > 0.0) {
                  if (inJump) {
                     recordJumpOutcome(gnl2);
                  }

                  inJump = true;
                  jumpHit = false;
                  jumpChance = false;
                  jumpServerCrit = false;
                  gnl2.jumps++;
               }

               wasOnGround = gno2.ground;
               lastAttackState = gno2;
            }
         }
      }
   }

   private static void recordAttack(AttackTickState arg, boolean bl) {
      OrbitScenarioStats gnl2 = SCENARIO_STATS[arg.phase];
      gnl2.ticks++;
      if (arg.aimed) {
         gnl2.aimedTicks++;
      }

      if (bl) {
         gnl2.hits++;
         if (inJump) {
            jumpHit = true;
         }
      }

      if (arg.crit && arg.charged && arg.reach && inJump) {
         jumpChance = true;
      }

      if (arg.charged && arg.reach) {
         gnl2.ready++;
         if (readySinceTick < 0) {
            readySinceTick = arg.tick;
         }

         if (bl) {
            gnl2.readyHit++;
         } else if (arg.aimed) {
            gnl2.heldAimed++;
            if (arg.why.contains("crit=")
               && !arg.why.contains("crit=-1")
               && !arg.why.contains("crit=0 ")) {
               gnl2.heldCrit++;
            } else {
               gnl2.heldOther++;
            }
         } else {
            gnl2.notAimed++;
         }
      }

      if (bl && readySinceTick >= 0) {
         int i = arg.tick - readySinceTick;
         gnl2.wait[i <= 0 ? 0 : (i == 1 ? 1 : (i == 2 ? 2 : (i <= 5 ? 3 : (i <= 10 ? 4 : (i <= 20 ? 5 : 6)))))]++;
         readySinceTick = -1;
      }

      if (TRACE_ENABLED) {
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "orbit t=%d %s charged=%s reach=%s aimed=%s ground=%s crit=%s attack=%s err=%.1f/%.1f %s",
                  arg.tick,
                  SCENARIOS[arg.phase].gmy,
                  arg.charged,
                  arg.reach,
                  arg.aimed,
                  arg.ground,
                  arg.crit,
                  bl,
                  arg.yawErr,
                  arg.pitchErr,
                  arg.why
               )
            );
      }
   }

   private static void recordJumpOutcome(OrbitScenarioStats arg) {
      if (jumpHit) {
         arg.jumpsHit++;
      }

      if (jumpServerCrit) {
         arg.jumpsCrit++;
      }

      if (jumpChance) {
         arg.jumpsChance++;
         if (jumpHit) {
            arg.jumpsChanceHit++;
         }
      }
   }

   private static void printReport() {
      snapshotStats();
      int i = 0;
      int i2 = 0;
      int i3 = 0;
      int i4 = 0;
      int i5 = 0;
      int i6 = 0;
      int i7 = 0;

      for (int i8 = 0; i8 < SCENARIOS.length; i8++) {
         OrbitScenarioStats gnl2 = SCENARIO_STATS[i8];
         if (gnl2 != null) {
            gnl2.turns.sort(Double::compare);
            double d2 = gnl2.turns.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double d3 = gnl2.turns.isEmpty() ? 0.0 : gnl2.turns.get((int)(gnl2.turns.size() * 0.95));
            double d4 = gnl2.turns.isEmpty() ? 0.0 : gnl2.turns.get(gnl2.turns.size() - 1);
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "orbit %s: hits=%d (%.2f/s) server=%d crits=%d | ready=%d hitOnReady=%d heldAimed=%d (crit wait %d, other %d) notAimed=%d | aimed %.0f%% of ticks",
                     SCENARIOS[i8].gmy,
                     gnl2.hits,
                     gnl2.ticks == 0 ? 0.0 : gnl2.hits * 20.0 / gnl2.ticks,
                     gnl2.serverHits,
                     gnl2.serverCrits,
                     gnl2.ready,
                     gnl2.readyHit,
                     gnl2.heldAimed,
                     gnl2.heldCrit,
                     gnl2.heldOther,
                     gnl2.notAimed,
                     gnl2.ticks == 0 ? 0.0 : 100.0 * gnl2.aimedTicks / gnl2.ticks
                  )
               );
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "orbit %s: wait charged->hit 0t=%d 1t=%d 2t=%d 3-5t=%d 6-10t=%d 11-20t=%d 21+t=%d | jumps=%d hit=%d crit=%d chance=%d chanceHit=%d",
                     SCENARIOS[i8].gmy,
                     gnl2.wait[0],
                     gnl2.wait[1],
                     gnl2.wait[2],
                     gnl2.wait[3],
                     gnl2.wait[4],
                     gnl2.wait[5],
                     gnl2.wait[6],
                     gnl2.jumps,
                     gnl2.jumpsHit,
                     gnl2.jumpsCrit,
                     gnl2.jumpsChance,
                     gnl2.jumpsChanceHit
                  )
               );
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "orbit %s: knockbacks=%d | out of reach %.0f%% of ticks | target lost %d of %d ticks within 4 m",
                     SCENARIOS[i8].gmy,
                     gnl2.knocks,
                     gnl2.ticks == 0 ? 0.0 : 100.0 * gnl2.farTicks / gnl2.ticks,
                     gnl2.lostTicks,
                     gnl2.nearTicks
                  )
               );
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "orbit %s: sent turn avg=%.1f p95=%.1f max=%.1f deg/tick | bot radius %.2f spin %.1f deg/tick | ticks <10ms apart %d",
                     SCENARIOS[i8].gmy,
                     d2,
                     d3,
                     d4,
                     gnl2.orbitTicks == 0 ? 0.0 : gnl2.radius / gnl2.orbitTicks,
                     gnl2.orbitTicks == 0 ? 0.0 : gnl2.spin / gnl2.orbitTicks,
                     gnl2.bursts
                  )
               );
            i += gnl2.hits;
            i2 += gnl2.serverHits;
            i3 += gnl2.serverCrits;
            i4 += gnl2.ready;
            i5 += gnl2.notAimed;
            i6 += gnl2.heldAimed;
            i7 += gnl2.ticks;
         }
      }

      System.out
         .println(
            String.format(
               Locale.ROOT,
               "orbit RESULT hits=%d (%.2f/s) server=%d crits=%d ready=%d notAimed=%d heldAimed=%d",
               i,
               i7 == 0 ? 0.0 : i * 20.0 / i7,
               i2,
               i3,
               i4,
               i5,
               i6
            )
         );
   }

   private static void configureKillAura() {
      String text = System.getenv().getOrDefault("JLDLC_ORBIT_AIM", "shard");
      String text2 = System.getenv().getOrDefault("JLDLC_ORBIT_ROT", "silent");
      Module module = Jldlc.getInstance().getModuleManager().getByName("KillAura");

      for (Setting setting : module.getSettings()) {
         String text3 = setting.getName();
         switch (text3) {
            case "Rotation":
               ((EnumSetting)setting)
                  .set("client".equals(text2) ? "Client" : "Silent");
               break;
            case "Aim":
               ((EnumSetting)setting)
                  .set("neural".equals(text) ? "Neural" : "Shard");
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
            case "Priority":
               ((EnumSetting)setting).set("Angle");
               break;
            case "Items":
               ((EnumSetting)setting).set("Weapons");
         }
      }

      KillAura.useStudio(null);
      module.setEnabled(true);
      Jldlc.getInstance().getModuleManager().getByName("AutoSprint").setEnabled(true);

      for (String text4 : new String[]{
         "TriggerBot",
         "AimAssist",
         "NoJumpDelay",
         "AutoMace",
         "AutoTotem"
      }) {
         Module module2 = Jldlc.getInstance().getModuleManager().getByName(text4);
         if (module2 != null) {
            module2.setEnabled(false);
         }
      }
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

   private static void registerListeners() {
      if (!listenersRegistered) {
         listenersRegistered = true;
         ClientTickEvents.START_CLIENT_TICK.register(OrbitSelfTest::onClientTick);
         PacketChannelHook.listen(arg -> {
            if (running && arg instanceof ClientboundSetEntityMotionPacket entityVelocityUpdateS2CPacket && entityVelocityUpdateS2CPacket.getId() == playerEntityId) {
               knockbackTicks.add(attackTicks);
            }
         });
         AttackEntityCallback.EVENT
            .register(
               (AttackEntityCallback)(arg, arg2, arg3, arg4, arg5) -> {
                  if (arg2.isClientSide()) {
                     if (running && arg4.getId() == botEntityId) {
                        lastAttackTick = attackTicks;
                     }

                     return InteractionResult.PASS;
                  } else if (running && arg4.getId() == SparringBot.spawned && arg.getUUID().equals(playerUuid)) {
                     boolean flag = arg.getAttackStrengthScale(0.5F) > 0.9F
                        && arg.fallDistance > 0.0
                        && !arg.onGround()
                        && !arg.onClimbable()
                        && !arg.isInWater()
                        && !arg.isPassenger()
                        && !arg.isSprinting();
                     serverHits.add(new ServerHitRecord(attackTicks, flag));
                     return InteractionResult.PASS;
                  } else {
                     return InteractionResult.PASS;
                  }
               }
            );
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
