package jldlc.internal;

import jldlc.Jldlc;
import jldlc.modules.Module;
import jldlc.modules.combat.AutoMace;
import jldlc.modules.combat.KillAura;
import jldlc.modules.combat.NeuroRotation;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.FreeCam;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class TrainingCoordinator {
   private static final int tda = -789577728;
   private static final String[] standNames = new String[]{
      "Dummy_Ace",
      "Dummy_Bolt",
      "Dummy_Crow",
      "Dummy_Dusk"
   };
   private static final List<TrainingBotPlayer> stands = new ArrayList<>();
   private static final Random tdd = new Random();
   private static TrainingMode mode = TrainingMode.NONE;
   private static NeuroProfile profile;
   private static TapeRecorder recorder;
   private static MineTapeRecorder mineRecorder;
   private static WalkTapeRecorder walkRecorder;
   private static Module autoEnabledModule;
   private static TapeRecorder fightRecorder;
   private static ClientLevel level;
   private static Field tdm;
   private static boolean tdn;
   private static boolean tdo;
   private static volatile TrainingJob job;
   private static volatile NeuroProfile analyzing;

   private TrainingCoordinator() {
   }

   public static void install() {
      ClientTickEvents.START_CLIENT_TICK.register(TrainingCoordinator::onStartTick);
      ClientTickEvents.END_CLIENT_TICK.register(TrainingCoordinator::onEndTick);

      try {
         AttackBlockCallback.EVENT.register((AttackBlockCallback)(arg, arg2, arg3, arg4, arg5) -> {
            MineTapeRecorder ttl3 = mineRecorder;
            Minecraft client = Minecraft.getInstance();
            if (ttl3 != null && arg2.isClientSide() && arg == client.player && !BotSessionState.isActive()) {
               ttl3.attack(client, arg4, arg5);
            }

            return InteractionResult.PASS;
         });
         ClientPlayerBlockBreakEvents.AFTER.register((After)(arg, arg2, arg3, arg4) -> {
            MineTapeRecorder ttl2 = mineRecorder;
            if (ttl2 != null && arg2 == Minecraft.getInstance().player && !BotSessionState.isActive()) {
               ttl2.broken(arg4);
            }
         });
      } catch (Throwable throwable) {
         System.out.println("mine recording hooks unavailable: " + throwable);
      }
   }

   public static MineTapeRecorder mineRecorder() {
      return mineRecorder;
   }

   public static WalkTapeRecorder walkRecorder() {
      return walkRecorder;
   }

   public static boolean walkGuide() {
      return walkRecorder != null && !EmergencyShutdown.armed();
   }

   public static void startWalking(NeuroProfile arg, String string) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null && arg != null) {
         stop();
         tdw();
         profile = arg;
         mode = TrainingMode.RECORD;
         level = client.level;
         String text = "AutoWarden".equals(string)
            ? "AutoWarden"
            : "AutoEnd";
         walkRecorder = new WalkTapeRecorder(arg, text, (float)unit(client));
         Module module = tee(text);
         autoEnabledModule = null;
         if (module != null && !module.isEnabled()) {
            module.setEnabled(true);
            autoEnabledModule = module;
         }
      }
   }

   private static String tdt(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (arg.screen != null) {
         return "screen";
      } else if (!arg.isWindowActive()) {
         return "focus";
      } else if (!player.isAlive() || player.isSpectator()) {
         return "dead";
      } else {
         return FreeCam.active() ? "freecam" : null;
      }
   }

   public static boolean mining() {
      return mineRecorder != null;
   }

   public static void startMining(NeuroProfile arg) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null && arg != null) {
         stop();
         tdw();
         profile = arg;
         mode = TrainingMode.RECORD;
         level = client.level;
         mineRecorder = new MineTapeRecorder(arg, (float)unit(client));
      }
   }

   private static String tdu(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (arg.screen != null) {
         return "screen";
      } else if (!arg.isWindowActive()) {
         return "focus";
      } else if (player.isAlive() && !player.isSpectator()) {
         Module module = tee("AutoMine");
         if (!AutoMine.busy() && (module == null || !module.isEnabled())) {
            if (AncientFarmerModule.busy()) {
               return "farmer";
            } else if (FreeCam.active()) {
               return "freecam";
            } else {
               return !InventoryJobRunner.holdsPickaxe(player) ? "pickaxe" : null;
            }
         } else {
            return "automine";
         }
      } else {
         return "dead";
      }
   }

   public static TrainingMode mode() {
      return mode;
   }

   public static NeuroProfile sessionProfile() {
      return profile;
   }

   public static TapeRecorder recorder() {
      return recorder;
   }

   public static TapeRecorder fightRecorder() {
      return fightRecorder;
   }

   public static boolean recording() {
      return mode == TrainingMode.RECORD || fightRecorder != null;
   }

   public static boolean standsOut() {
      return mode != TrainingMode.NONE;
   }

   public static List<TrainingBotPlayer> stands() {
      return stands;
   }

   public static TrainingJob job() {
      return job;
   }

   public static boolean training() {
      TrainingJob tct2 = job;
      return tct2 != null && !tct2.done;
   }

   public static void startRecording(NeuroProfile arg) {
      tdv(arg, TrainingMode.RECORD);
   }

   public static void startTest(NeuroProfile arg) {
      tdv(arg, TrainingMode.TEST);
   }

   private static void tdv(NeuroProfile arg, TrainingMode arg2) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null && arg != null) {
         stop();
         tdw();
         profile = arg;
         mode = arg2;
         level = client.level;
         tdx(client, arg);
         if (arg2 == TrainingMode.RECORD) {
            recorder = new TapeRecorder(arg, 0, client.player.position(), (float)unit(client));
         }
      }
   }

   public static void stop() {
      if (recorder != null) {
         recorder.finish();
         recorder = null;
      }

      if (mineRecorder != null) {
         mineRecorder.finish();
         mineRecorder = null;
      }

      if (walkRecorder != null) {
         walkRecorder.finish();
         walkRecorder = null;
         Module module = autoEnabledModule;
         autoEnabledModule = null;
         if (module != null && module.isEnabled()) {
            module.setEnabled(false);
         }
      }

      tdy(Minecraft.getInstance());
      mode = TrainingMode.NONE;
      profile = null;
   }

   private static void tdw() {
      if (fightRecorder != null) {
         fightRecorder.finish();
         fightRecorder = null;
      }
   }

   public static double unit(Minecraft arg) {
      double d = (Double)arg.options.sensitivity().get() * 0.6 + 0.2;
      return d * d * d * 8.0 * 0.15;
   }

   private static void tdx(Minecraft arg, NeuroProfile arg2) {
      tdy(arg);
      int i = arg2.standCount();

      for (int i2 = 0; i2 < i; i2++) {
         TrainingBotPlayer tkx2 = new TrainingBotPlayer(arg.level, standNames[i2 % standNames.length], tdd.nextLong(), arg2.standMode(), arg2.standNear(), arg2.standFar(), arg2.standSpeed());
         tkx2.setId(-789577728 - i2);
         tkx2.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
         tkx2.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
         tkx2.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
         tkx2.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
         tkx2.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
         tkx2.relocate(arg.player);
         arg.level.addEntity(tkx2);
         stands.add(tkx2);
      }
   }

   private static void tdy(Minecraft arg) {
      if (arg.level != null && arg.level == level) {
         for (TrainingBotPlayer tkx2 : stands) {
            if (!tkx2.isRemoved()) {
               arg.level.removeEntity(tkx2.getId(), RemovalReason.DISCARDED);
            }
         }
      }

      stands.clear();
   }

   public static boolean onAttack(Player arg, Entity arg2, EntityHitResult arg3) {
      Minecraft client = Minecraft.getInstance();
      if (arg instanceof LocalPlayer player) {
         Vec3 vec = arg3 != null ? arg3.getLocation() : arg2.getBoundingBox().getCenter();
         if (arg2 instanceof TrainingBotPlayer tkx2) {
            if (recorder != null) {
               recorder.hit(arg2, vec, player);
            }

            boolean flag = player.fallDistance > 0.0 && !player.onGround() && !player.onClimbable() && !player.isInWater() && !player.isSprinting();
            tkx2.knock(player.position(), player.isSprinting());
            player.resetAttackStrengthTicker();
            if (client.level != null) {
               client.level
                  .playLocalSound(
                     tkx2.getX(),
                     tkx2.getEyeY(),
                     tkx2.getZ(),
                     flag ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                     SoundSource.PLAYERS,
                     0.8F,
                     0.95F + tdd.nextFloat() * 0.1F,
                     false
                  );
               client.level
                  .playLocalSound(
                     tkx2.getX(),
                     tkx2.getEyeY(),
                     tkx2.getZ(),
                     SoundEvents.PLAYER_HURT,
                     SoundSource.PLAYERS,
                     0.6F,
                     0.9F + tdd.nextFloat() * 0.2F,
                     false
                  );
               if (flag) {
                  client.particleEngine.createTrackingEmitter(tkx2, ParticleTypes.CRIT);
               }
            }

            return true;
         } else {
            if (fightRecorder != null && isTargetable(player, arg2)) {
               fightRecorder.hit(arg2, vec, player);
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static int tdz(Minecraft arg) {
      if (!tdn) {
         tdn = true;
         tdm = MappedFieldAccess.find(
            KeyMapping.class,
            "net.minecraft.class_304",
            "field_1661",
            "I"
         );
      }

      return Math.max(0, MappedFieldAccess.getInt(tdm, arg.options.keyAttack, 0));
   }

   private static void onStartTick(Minecraft arg) {
      if (arg.player != null && arg.screen == null) {
         int i = recorder == null && fightRecorder == null ? 0 : tdz(arg);
         if (i > 0) {
            if (recorder != null) {
               recorder.presses(i);
               recorder.aim(arg, stands);
            }

            if (fightRecorder != null) {
               fightRecorder.presses(i);
               fightRecorder.aim(arg, nearbyTargets(arg));
            }
         }
      }
   }

   private static void onEndTick(Minecraft arg) {
      if ((mineRecorder != null || walkRecorder != null) && EmergencyShutdown.armed()) {
         stop();
      }

      if ((mineRecorder != null || walkRecorder != null) && arg.level != null && arg.level != level) {
         level = arg.level;
      }

      if (arg.level != level && mode != TrainingMode.NONE && mineRecorder == null && walkRecorder == null) {
         if (recorder != null) {
            recorder.finish();
            recorder = null;
         }

         stands.clear();
         mode = TrainingMode.NONE;
         profile = null;
      }

      if (arg.player != null && arg.level != null) {
         if (mode != TrainingMode.NONE) {
            respawnStands(arg);
         }

         TrainingJob tct2 = job;
         if (tct2 != null && tct2.done && !tct2.applied) {
            tct2.applied = true;
            if (tct2.mineResult != null) {
               if (NeuroRotation.mineProfile() == null) {
                  NeuroRotation.activateMine(tct2.profile);
               }
            } else if (tct2.walkResult != null) {
               if (NeuroRotation.walkProfile() == null) {
                  NeuroRotation.activateWalk(tct2.profile);
               }
            } else if (tct2.result != null && tct2.aura && KillAura.studioProfile() == null) {
               KillAura.useStudio(tct2.profile);
            } else if (tct2.result != null && !tct2.aura && NeuroRotation.activeProfile() == null) {
               NeuroRotation.activate(tct2.profile);
            }
         }

         checkStopKey(arg);
         if (recorder != null) {
            String text = combatPauseReason(arg);
            if (text != null) {
               recorder.pause(text);
            } else {
               recorder.tick(arg, stands);
            }
         }

         MineTapeRecorder ttl2 = mineRecorder;
         if (ttl2 != null) {
            String text2 = tdu(arg);
            if (text2 != null) {
               ttl2.pause(text2);
            } else {
               ttl2.tick(arg);
            }
         }

         WalkTapeRecorder tyd2 = walkRecorder;
         if (tyd2 != null) {
            String text3 = tdt(arg);
            if (text3 != null) {
               tyd2.pause(text3);
            } else {
               tyd2.tick(arg);
            }
         }

         tickFightRecorder(arg);
      } else {
         tdw();
      }
   }

   private static void respawnStands(Minecraft arg) {
      for (int i = 0; i < stands.size(); i++) {
         TrainingBotPlayer tkx2 = stands.get(i);
         if (tkx2.isRemoved() || arg.level.getEntity(tkx2.getId()) != tkx2) {
            TrainingBotPlayer tkx3 = new TrainingBotPlayer(arg.level, standNames[i % standNames.length], tdd.nextLong(), profile.standMode(), profile.standNear(), profile.standFar(), profile.standSpeed());
            tkx3.setId(-789577728 - i);

            for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
               tkx3.setItemSlot(equipmentSlot, tkx2.getItemBySlot(equipmentSlot).copy());
            }

            tkx3.relocate(arg.player);
            arg.level.addEntity(tkx3);
            stands.set(i, tkx3);
         }
      }
   }

   private static String combatPauseReason(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (arg.screen != null) {
         return "screen";
      } else if (!arg.isWindowActive()) {
         return "focus";
      } else if (player.isAlive() && !player.isSpectator()) {
         Module module = tee("AimAssist");
         if (module != null && module.isEnabled()) {
            return "aimassist";
         } else {
            return AutoMace.busy() ? "mace" : null;
         }
      } else {
         return "dead";
      }
   }

   private static Module tee(String string) {
      Jldlc client = Jldlc.getInstance();
      return client.getModuleManager() == null ? null : client.getModuleManager().getByName(string);
   }

   private static void tickFightRecorder(Minecraft arg) {
      NeuroProfile tiq2 = NeuroRotation.activeProfile();
      boolean flag = mode == TrainingMode.NONE && tiq2 != null && tiq2.fights() && !NeuroRotation.turning();
      if (!flag) {
         tdw();
      } else {
         if (fightRecorder != null && fightRecorder.profile != tiq2) {
            tdw();
         }

         if (fightRecorder == null) {
            fightRecorder = new TapeRecorder(tiq2, 1, arg.player.position(), (float)unit(arg));
         }

         String text = combatPauseReason(arg);
         List list = nearbyTargets(arg);
         if (text != null) {
            fightRecorder.pause(text);
         } else if (list.isEmpty()) {
            fightRecorder.pause("idle");
         } else {
            fightRecorder.tick(arg, list);
         }
      }
   }

   private static boolean isTargetable(LocalPlayer arg, Entity arg2) {
      return arg2 instanceof Player player && player != arg && player.isAlive() && !player.isSpectator() && !(arg2 instanceof TrainingBotPlayer) && !FriendList.protects(player);
   }

   private static List<Entity> nearbyTargets(Minecraft arg) {
      LocalPlayer player = arg.player;
      ArrayList<Player> list = new ArrayList<>();

      for (Player player2 : arg.level.players()) {
         if (isTargetable(player, player2) && player2.distanceToSqr(player) < 64.0) {
            list.add(player2);
         }
      }

      list.sort(Comparator.comparingDouble(arg2 -> arg2.distanceToSqr(player)));
      if (list.size() > 4) {
         list = new ArrayList<>(list.subList(0, 4));
      }

      return (List<Entity>)(List<?>)list;
   }

   private static void checkStopKey(Minecraft arg) {
      int i = NeuroRotation.stopKey();
      boolean flag = arg.screen == null && i != -1 && KeyCodes.isDown(arg, i);
      if (flag && !tdo && mode != TrainingMode.NONE) {
         stop();
      }

      tdo = flag;
   }

   public static void train(NeuroProfile arg) {
      if (!training() && arg != null) {
         if (mode == TrainingMode.RECORD && profile == arg) {
            stop();
         }

         if (fightRecorder != null && fightRecorder.profile == arg) {
            fightRecorder.save();
         }

         TrainingJob tct2 = new TrainingJob(arg);
         job = tct2;
         if (tct2.mine) {
            startMineTraining(tct2);
         } else if (tct2.walk) {
            startWalkTraining(tct2);
         } else {
            Thread thread = new Thread(() -> {
               try {
                  AsyncFileWriter.flush();
                  tct2.progress.phase = "cloud";
                  arg.loadRecordings(true);
                  List var2x = arg.tapes();
                  if (var2x.isEmpty()) {
                     throw new TrainingAbortException("none");
                  }

                  AimTrainConfig tmk2 = arg.trainerConfig();
                  tmk2.track = tct2.aura;
                  tmk2.dropOvershoot = !tct2.aura && arg.clean();
                  AimModel tck2 = AimModelTrainer.run(var2x, tmk2, tct2.progress);
                  arg.saveModel(tck2, tct2.aura);
                  arg.set(tct2.aura ? "aura.trained" : "model.trained", tck2.created);
                  arg.save();
                  tct2.result = tck2;
               } catch (TrainingAbortException tmt2) {
                  tct2.error = tmt2.code;
               } catch (Throwable throwable) {
                  tct2.error = "error";
                  System.out.println("neuro training failed: " + throwable);
                  throwable.printStackTrace();
               }

               tct2.finished = System.currentTimeMillis();
               tct2.done = true;
            }, "jldlc neuro trainer");
            thread.setDaemon(true);
            thread.setPriority(1);
            thread.start();
         }
      }
   }

   private static void startMineTraining(TrainingJob arg) {
      NeuroProfile tiq2 = arg.profile;
      Thread thread = new Thread(() -> {
         try {
            AsyncFileWriter.flush();
            arg.progress.phase = "cloud";
            tiq2.loadRecordings(true);
            List var2x = tiq2.mineTapes();
            if (var2x.isEmpty()) {
               throw new TrainingAbortException("none");
            }

            AimTrainConfig tmk2 = tiq2.trainerConfig();
            String text = tiq2.quality();

            byte b = switch (text) {
               case "Fast" -> 25;
               case "Max" -> 70;
               default -> 45;
            };
            String text2 = tiq2.quality();

            byte b2 = switch (text2) {
               case "Fast" -> 12;
               case "Max" -> 30;
               default -> 20;
            };
            MineModel ttb2 = MineTrainingPipeline.run(var2x, tmk2, b, b2, tiq2.mineBoost(), arg.progress);
            tiq2.saveMineModel(ttb2);
            tiq2.set("mine.trained", ttb2.created);
            tiq2.save();
            arg.mineResult = ttb2;
            arg.result = ttb2.hand;
         } catch (TrainingAbortException tmt2) {
            arg.error = tmt2.code;
         } catch (Throwable throwable) {
            arg.error = "error";
            System.out.println("mine training failed: " + throwable);
            throwable.printStackTrace();
         }

         arg.finished = System.currentTimeMillis();
         arg.done = true;
      }, "mine trainer");
      thread.setDaemon(true);
      thread.setPriority(1);
      thread.start();
   }

   private static void startWalkTraining(TrainingJob arg) {
      NeuroProfile tiq2 = arg.profile;
      Thread thread = new Thread(() -> {
         try {
            AsyncFileWriter.flush();
            arg.progress.phase = "cloud";
            tiq2.loadRecordings(true);
            List var2x = tiq2.walkTapes();
            if (var2x.isEmpty()) {
               throw new TrainingAbortException("none");
            }

            String text = tiq2.size();

            byte b = switch (text) {
               case "Small" -> 48;
               case "Large" -> 96;
               default -> 64;
            };
            String text2 = tiq2.quality();

            byte b2 = switch (text2) {
               case "Fast" -> 25;
               case "Max" -> 70;
               default -> 45;
            };
            WalkModel txs2 = WalkModelTrainer.run(var2x, b, b2, System.nanoTime(), tiq2.mirror(), arg.progress);
            tiq2.saveWalkModel(txs2);
            tiq2.set("walk.trained", txs2.created);
            tiq2.save();
            arg.walkResult = txs2;
         } catch (TrainingAbortException tmt2) {
            arg.error = tmt2.code;
         } catch (Throwable throwable) {
            arg.error = "error";
            System.out.println("walk training failed: " + throwable);
            throwable.printStackTrace();
         }

         arg.finished = System.currentTimeMillis();
         arg.done = true;
      }, "walk trainer");
      thread.setDaemon(true);
      thread.setPriority(1);
      thread.start();
   }

   public static boolean analyzing(NeuroProfile arg) {
      return analyzing == arg;
   }

   public static void analyze(NeuroProfile arg) {
      if (arg != null && analyzing == null) {
         String text = arg.dataStamp();
         if (!text.equals(arg.get("data.stamp", ""))) {
            analyzing = arg;
            Thread thread = new Thread(() -> {
               try {
                  AsyncFileWriter.flush();
                  List var2x = arg.tapes();
                  AimDatasetBuilder szk2 = arg.aura() ? AimDatasetBuilder.track(var2x, false) : AimDatasetBuilder.build(var2x, arg.clean());
                  arg.set("data.samples", szk2.stats.steps);
                  arg.set("data.flicks", szk2.stats.flicks);
                  arg.set("data.tracking", szk2.stats.tracking);
                  arg.set("data.vertical", szk2.stats.vertical);
                  arg.set("data.used", szk2.stats.usedHits);
                  arg.set("data.overshoots", szk2.stats.overshoots);
                  arg.set("data.stamp", text);
                  arg.save();
               } catch (Throwable throwable) {
                  System.out.println("neuro data analysis failed: " + throwable);
               } finally {
                  analyzing = null;
               }
            }, "jldlc neuro analysis");
            thread.setDaemon(true);
            thread.setPriority(1);
            thread.start();
         }
      }
   }

   public static void cancelTraining() {
      TrainingJob tct2 = job;
      if (tct2 != null && !tct2.done) {
         tct2.progress.cancel = true;
      }
   }
}
