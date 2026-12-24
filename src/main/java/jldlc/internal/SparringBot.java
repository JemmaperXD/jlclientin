package jldlc.internal;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.MinecraftServer;

public final class SparringBot {
   static final String NAME = "JldlcBot";
   private static final double fnr = 3.0;
   private static final float fns = 30.0F;
   static volatile boolean active;
   static volatile double aggression;
   static volatile boolean jumping;
   static volatile boolean strafing;
   static volatile int hits;
   static volatile int critHits;
   static volatile int spawned;
   static volatile int orbit;
   static volatile double orbitMin = 2.6;
   static volatile double orbitMax = 2.8;
   static volatile double orbitRadiusSum;
   static volatile double orbitTurnSum;
   static volatile int orbitTicks;
   private static ServerPlayer bot;
   private static BotServerConnection connection;
   private static UUID targetId;
   private static boolean hooked;
   private static final Random random = new Random(5L);
   private static int strafeTimer;
   private static float strafeDir;
   private static int aimTimer;
   private static float yawJitter;
   private static float aimHeight;
   private static int attackCooldown;
   private static int orbitDir = 1;
   private static int orbitTimer;
   private static double lastAngle = Double.NaN;
   private static double orbitRadius = 2.5;
   private static double smoothDist = Double.NaN;

   private SparringBot() {
   }

   static void spawn(MinecraftServer minecraftServer, UUID uUID, double d, double e, double f) {
      if (!hooked) {
         hooked = true;
         ServerTickEvents.END_SERVER_TICK.register(SparringBot::botTick);
      }

      targetId = uUID;
      ServerLevel world = minecraftServer.overworld();
      UUID uUID2 = UUID.nameUUIDFromBytes("OfflinePlayer:JldlcBot".getBytes(StandardCharsets.UTF_8));
      GameProfile gameProfile = new GameProfile(uUID2, "JldlcBot");
      ServerPlayer player = new ServerPlayer(minecraftServer, world, gameProfile, ClientInformation.createDefault());
      player.snapTo(d, e, f, 90.0F, 0.0F);
      connection = new BotServerConnection();
      minecraftServer.getPlayerList().placeNewPlayer(connection, player, new CommonListenerCookie(gameProfile, 0, player.clientInformation(), false));
      player.setGameMode(GameType.SURVIVAL);
      player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0);
      player.setHealth(1024.0F);
      player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
      player.getInventory().setSelectedSlot(0);
      bot = player;
      spawned = player.getId();
   }

   private static void botTick(MinecraftServer minecraftServer) {
      if (bot != null) {
         connection.drain();
         if (bot.isRemoved()) {
            bot = null;
         } else {
            bot.getFoodData().setFoodLevel(20);
            if (bot.getHealth() < 600.0F) {
               bot.setHealth(1024.0F);
            }

            ServerPlayer player = targetId == null ? null : minecraftServer.getPlayerList().getPlayer(targetId);
            if (player != null && active && orbit != 0) {
               orbit(player);
            } else if (player != null && active) {
               chase(player);
            } else {
               bot.zza = 0.0F;
               bot.xxa = 0.0F;
               bot.setJumping(false);
               bot.setSprinting(false);
            }

            double d = bot.getY();
            bot.doTick();
            double d2 = bot.getY() - d;
            if (bot.onGround() || d2 > 0.0) {
               bot.fallDistance = 0.0;
            } else if (d2 < 0.0) {
               bot.fallDistance -= d2;
            }
         }
      }
   }

   private static void orbit(ServerPlayer arg) {
      if (--orbitTimer <= 0) {
         orbitTimer = 25 + random.nextInt(60);
         orbitDir = random.nextBoolean() ? 1 : -1;
      }

      double d = arg.getX() - bot.getX();
      double d2 = arg.getZ() - bot.getZ();
      double d3 = Math.max(0.001, Math.hypot(d, d2));
      float f = (float)Math.toDegrees(Math.atan2(d2, d)) - 90.0F;
      double d4 = Mth.clamp((d3 - (orbitMin + orbitMax) * 0.5) / 0.3, -1.0, 1.0);
      double d5 = Math.toDegrees(Math.atan2(-d2, -d));
      if (!Double.isNaN(lastAngle)) {
         orbitTurnSum = orbitTurnSum + Math.abs(Mth.wrapDegrees(d5 - lastAngle));
         orbitRadiusSum += d3;
         orbitTicks++;
      }

      lastAngle = d5;
      float f2;
      if (orbit == 1) {
         f2 = f;
         bot.zza = (float)d4;
         bot.xxa = orbitDir;
         bot.setSprinting(false);
      } else {
         smoothDist = Double.isNaN(smoothDist) ? d3 : smoothDist + (d3 - smoothDist) * 0.02;
         double d6 = (orbitMin + orbitMax) * 0.5;
         orbitRadius = Mth.clamp(orbitRadius + (d6 - smoothDist) * 0.01, 1.6, d6);
         double d8 = Mth.clamp((d3 - orbitRadius) / 0.25, -1.0, 1.0);
         f2 = f + orbitDir * (float)(90.0 - d8 * 60.0);
         bot.zza = 1.0F;
         bot.xxa = 0.0F;
         bot.setSprinting(true);
      }

      Vec3 vec = bot.getEyePosition();
      double d7 = arg.getEyeY() - vec.y;
      bot.setYRot(f2);
      bot.setYHeadRot(orbit == 1 ? f2 : f);
      bot.setYBodyRot(f2);
      bot.setXRot((float)(-Math.toDegrees(Math.atan2(d7, d3))));
      bot.setJumping(jumping);
      if (!(aggression <= 0.0)) {
         if (attackCooldown > 0) {
            attackCooldown--;
         }

         double d9 = arg.getBoundingBox().distanceToSqr(vec);
         boolean flag = bot.fallDistance > 0.0 && !bot.onGround();
         boolean flag2 = flag || random.nextDouble() < aggression * 0.08;
         if (d9 <= 9.0 && bot.getAttackStrengthScale(0.5F) > 0.9F && attackCooldown == 0 && flag2 && random.nextDouble() < 0.2 + 0.8 * aggression) {
            boolean flag3 = bot.isSprinting();
            if (flag) {
               bot.setSprinting(false);
            }

            boolean flag4 = flag && !bot.isSprinting();
            bot.attack(arg);
            bot.swing(InteractionHand.MAIN_HAND);
            hits++;
            if (flag4) {
               critHits++;
            }

            bot.setSprinting(flag3);
            attackCooldown = aggression < 0.5 ? 10 + random.nextInt(20) : 0;
         }
      }
   }

   private static void chase(ServerPlayer arg) {
      if (--aimTimer <= 0) {
         aimTimer = 5 + random.nextInt(12);
         yawJitter = (float)random.nextGaussian() * 5.0F;
         aimHeight = 0.7F + random.nextFloat() * 0.8F;
      }

      Vec3 vec = bot.getEyePosition();
      Vec3 vec2 = arg.position().add(0.0, aimHeight, 0.0);
      double d = vec2.x - vec.x;
      double d2 = vec2.y - vec.y;
      double d3 = vec2.z - vec.z;
      double d4 = Math.sqrt(d * d + d3 * d3);
      float f = (float)(Mth.atan2(d3, d) * 180.0F / (float)Math.PI) - 90.0F + yawJitter;
      float f2 = (float)(-(Mth.atan2(d2, d4) * 180.0F / (float)Math.PI));
      float f3 = bot.getYRot() + Mth.clamp(Mth.wrapDegrees(f - bot.getYRot()), -30.0F, 30.0F);
      float f4 = Mth.clamp(bot.getXRot() + Mth.clamp(f2 - bot.getXRot(), -20.0F, 20.0F), -90.0F, 90.0F);
      bot.setYRot(f3);
      bot.setYHeadRot(f3);
      bot.setYBodyRot(f3);
      bot.setXRot(f4);
      if (--strafeTimer <= 0) {
         strafeTimer = 10 + random.nextInt(30);
         int i = random.nextInt(3);
         strafeDir = i == 0 ? 0.0F : (i == 1 ? 1.0F : -1.0F);
      }

      float f7 = d4 > 2.7 ? 1.0F : (d4 < 1.5 ? -0.7F : 0.3F);
      bot.zza = f7;
      bot.xxa = strafing ? strafeDir : 0.0F;
      bot.setJumping(jumping);
      boolean flag = f7 > 0.5F && d4 > 2.2;
      double d5 = arg.getBoundingBox().distanceToSqr(vec);
      float f5 = bot.getAttackStrengthScale(0.5F);
      boolean flag2 = bot.fallDistance > 0.0 && !bot.onGround();
      float f6 = Math.abs(Mth.wrapDegrees(f - yawJitter - f3));
      if (attackCooldown > 0) {
         attackCooldown--;
      }

      boolean flag3 = flag2 || !jumping || random.nextDouble() < aggression * 0.08;
      if (d5 <= 9.0 && f5 > 0.9F && f6 < 30.0F && attackCooldown == 0 && flag3 && random.nextDouble() < 0.2 + 0.8 * aggression) {
         if (flag2) {
            flag = false;
         }

         bot.setSprinting(flag);
         boolean flag4 = flag2 && !bot.isSprinting();
         bot.attack(arg);
         bot.swing(InteractionHand.MAIN_HAND);
         hits++;
         if (flag4) {
            critHits++;
         }

         attackCooldown = aggression < 0.5 ? 10 + random.nextInt(20) : 0;
      } else {
         bot.setSprinting(flag);
      }
   }
}
