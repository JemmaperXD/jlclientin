package jldlc.internal;

import com.mojang.authlib.GameProfile;
import java.util.Random;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.player.LocalPlayer;

public final class TrainingBotPlayer extends RemotePlayer {
   private double xOld;
   private double yOld;
   private double zOld;

   private static final double walkSpeed = 0.216;
   private static final double duelSpeed = 0.28;
   private final Random random;
   private final String baseStyle;
   private final double minDistance;
   private final double maxDistance;
   private final double speedFactor;
   private String currentStyle;
   private int styleTicks;
   private double velocityX;
   private double velocityY;
   private double velocityZ;
   private double strafeDir = 1.0;
   private int strafeTicks;
   private int pauseTicks;
   private double preferredDistance;
   private int distanceTicks;
   private double walkTargetX;
   private double walkTargetZ;
   private boolean hasWalkTarget;
   private int stuckTicks;
   private float smoothYaw;
   private float smoothPitch;
   private int knockTicks;

   public TrainingBotPlayer(ClientLevel arg, String string, long l, String string2, double d, double e, double f) {
      super(arg, new GameProfile(UUID.nameUUIDFromBytes(("jldlc-stand-" + string).getBytes()), string));
      this.random = new Random(l);
      this.baseStyle = string2;
      this.minDistance = d;
      this.maxDistance = e;
      this.speedFactor = f;
      this.currentStyle = string2;
      this.preferredDistance = d + this.random.nextDouble() * (e - d);
      this.pickStyle();
   }

   public boolean isPushable() {
      return false;
   }

   public void push(Entity arg) {
   }

   protected void pushEntities() {
   }

   public void tick() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && !this.isRemoved()) {
         this.updateAiTimers(player);
         this.updateMovement();
      }

      super.tick();
      this.noPhysics = true;
      if (player != null) {
         this.facePlayer(player);
      }
   }

   public void knock(Vec3 arg, boolean bl) {
      double d = this.getX() - arg.x;
      double d2 = this.getZ() - arg.z;
      double d3 = Math.max(0.001, Math.sqrt(d * d + d2 * d2));
      double d4 = bl ? 0.55 : 0.4;
      this.velocityX = this.velocityX * 0.5 + d / d3 * d4;
      this.velocityZ = this.velocityZ * 0.5 + d2 / d3 * d4;
      if (this.onGround()) {
         this.velocityY = Math.min(0.4, this.velocityY * 0.5 + 0.36);
      }

      this.knockTicks = 8 + this.random.nextInt(8);
      this.animateHurt((float)Math.toDegrees(Math.atan2(d2, d)));
   }

   private void pickStyle() {
      if (this.baseStyle.equals("Mix")) {
         String[] texts = new String[]{
            "Duel",
            "Strafe",
            "Jumpy",
            "Walk",
            "Duel",
            "Strafe",
            "Still"
         };
         this.currentStyle = texts[this.random.nextInt(texts.length)];
         this.styleTicks = 60 + this.random.nextInt(140);
      } else {
         this.currentStyle = this.baseStyle;
         this.styleTicks = Integer.MAX_VALUE;
      }
   }

   private void updateAiTimers(LocalPlayer arg) {
      if (--this.styleTicks <= 0) {
         this.pickStyle();
      }

      if (--this.strafeTicks <= 0) {
         double d = this.random.nextDouble();
         this.strafeDir = d < 0.12 ? 0.0 : (d < 0.56 ? -this.strafeDir : this.strafeDir);
         if (this.strafeDir == 0.0 && d >= 0.12) {
            this.strafeDir = this.random.nextBoolean() ? 1.0 : -1.0;
         }

         this.strafeTicks = 5 + (int)(-Math.log(1.0 - this.random.nextDouble()) * 14.0);
      }

      if (--this.distanceTicks <= 0) {
         this.preferredDistance = this.minDistance + this.random.nextDouble() * (this.maxDistance - this.minDistance);
         this.distanceTicks = 30 + this.random.nextInt(80);
      }

      if (this.knockTicks > 0) {
         this.knockTicks--;
      }
   }

   private void updateMovement() {
      LocalPlayer player = Minecraft.getInstance().player;
      double d = player.getX();
      double d2 = player.getZ();
      double d3 = this.getX() - d;
      double d4 = this.getZ() - d2;
      double d5 = Math.max(0.05, Math.sqrt(d3 * d3 + d4 * d4));
      double d6 = d3 / d5;
      double d7 = d4 / d5;
      double d8 = -d7;
      double d9 = 0.0;
      double d10 = 0.0;
      double d11 = 0.0;
      boolean flag = false;
      String text = this.currentStyle;
      switch (text) {
         case "Still":
            d10 = 0.0;
            d11 = 0.0;
            break;
         case "Walk":
            if (!this.hasWalkTarget || Math.hypot(this.walkTargetX - this.getX(), this.walkTargetZ - this.getZ()) < 0.4) {
               double d16 = this.random.nextDouble() * Math.PI * 2.0;
               double d19 = this.minDistance + this.random.nextDouble() * (this.maxDistance - this.minDistance);
               this.walkTargetX = d + Math.cos(d16) * d19;
               this.walkTargetZ = d2 + Math.sin(d16) * d19;
               this.hasWalkTarget = true;
            }

            double d17 = this.walkTargetX - this.getX();
            double d20 = this.walkTargetZ - this.getZ();
            double d22 = Math.max(0.001, Math.sqrt(d17 * d17 + d20 * d20));
            d10 = d17 / d22;
            d11 = d20 / d22;
            d9 = 0.216;
            break;
         default:
            double d12 = Mth.clamp((this.preferredDistance - d5) * 0.9, -1.0, 1.0);
            d10 = d8 * this.strafeDir + d6 * d12;
            d11 = d6 * this.strafeDir + d7 * d12;
            double d13 = Math.sqrt(d10 * d10 + d11 * d11);
            if (d13 > 1.0) {
               d10 /= d13;
               d11 /= d13;
            }

            d9 = this.currentStyle.equals("Duel") ? 0.28 : 0.216;
            if (this.currentStyle.equals("Duel") && this.knockTicks > 0) {
               d10 = d6 * 0.8 + d8 * this.strafeDir * 0.4;
               d11 = d7 * 0.8 + d6 * this.strafeDir * 0.4;
            }

            String text2 = this.currentStyle;

            double d14 = switch (text2) {
               case "Jumpy" -> 0.55;
               case "Duel" -> d5 < 3.6 ? 0.2 : 0.04;
               default -> 0.03;
            };
            flag = this.random.nextDouble() < d14;
      }

      if (d5 > this.maxDistance + 2.5) {
         d10 = -d6;
         d11 = -d7;
         d9 = 0.28;
      } else if (d5 < 1.2) {
         d10 = d6;
         d11 = d7;
         d9 = 0.216;
      }

      if (this.pauseTicks > 0) {
         this.pauseTicks--;
         d9 = 0.0;
      } else if (!this.currentStyle.equals("Still") && this.random.nextDouble() < 0.012) {
         this.pauseTicks = 3 + this.random.nextInt(6);
      }

      d9 *= this.speedFactor;
      double d15 = d10 * d9;
      double d18 = d11 * d9;
      double d21 = this.onGround() ? 0.42 : 0.08;
      this.velocityX = this.velocityX + (d15 - this.velocityX) * d21;
      this.velocityZ = this.velocityZ + (d18 - this.velocityZ) * d21;
      if (flag && this.onGround()) {
         this.velocityY = 0.42;
      }

      this.velocityY = (this.velocityY - 0.08) * 0.98;
      Vec3 vec2 = this.position();
      this.noPhysics = false;
      this.move(MoverType.SELF, new Vec3(this.velocityX, this.velocityY, this.velocityZ));
      this.noPhysics = true;
      if (this.verticalCollision && this.velocityY < 0.0) {
         this.velocityY = 0.0;
      }

      if (this.verticalCollision && this.velocityY > 0.0) {
         this.velocityY = 0.0;
      }

      if (this.horizontalCollision) {
         Vec3 vec = this.position().subtract(vec2);
         if (Math.abs(vec.x) < Math.abs(this.velocityX) * 0.5) {
            this.velocityX = 0.0;
         }

         if (Math.abs(vec.z) < Math.abs(this.velocityZ) * 0.5) {
            this.velocityZ = 0.0;
         }

         if (this.onGround()) {
            this.velocityY = 0.42;
         }

         this.strafeDir = -this.strafeDir;
         this.hasWalkTarget = false;
         this.stuckTicks++;
      } else {
         this.stuckTicks = Math.max(0, this.stuckTicks - 1);
      }

      if (this.getY() < player.getY() - 6.0 || d5 > this.maxDistance + 10.0 || this.stuckTicks > 40) {
         this.relocate(player);
      }
   }

   private void facePlayer(LocalPlayer arg) {
      Vec3 vec = arg.getEyePosition();
      double d = vec.x - this.getX();
      double d2 = vec.z - this.getZ();
      double d3 = vec.y - this.getEyeY();
      float f = (float)(Math.toDegrees(Math.atan2(d2, d)) - 90.0);
      float f2 = (float)(-Math.toDegrees(Math.atan2(d3, Math.sqrt(d * d + d2 * d2))));
      this.smoothYaw = this.smoothYaw + Mth.wrapDegrees(f + (float)this.random.nextGaussian() * 4.0F - this.smoothYaw) * 0.45F;
      this.smoothPitch = this.smoothPitch + (f2 + (float)this.random.nextGaussian() * 2.0F - this.smoothPitch) * 0.4F;
      this.setYRot(this.smoothYaw);
      this.setXRot(Mth.clamp(this.smoothPitch, -60.0F, 60.0F));
      this.setYHeadRot(this.smoothYaw);
   }

   public void relocate(LocalPlayer arg) {
      double d = Math.toRadians(arg.getYRot() + 90.0);

      for (int i = 0; i < 24; i++) {
         double d2 = d + (this.random.nextDouble() - 0.5) * Math.PI * (i < 12 ? 1.2 : 2.0);
         double d3 = this.minDistance + this.random.nextDouble() * (this.maxDistance - this.minDistance);
         double d4 = arg.getX() + Math.cos(d2) * d3;
         double d5 = arg.getZ() + Math.sin(d2) * d3;
         Double num = this.findGroundY(arg, d4, d5);
         if (num != null) {
            this.snapPositionTo(d4, num, d5);
            return;
         }
      }

      this.snapPositionTo(arg.getX() + Math.cos(d) * this.minDistance, arg.getY(), arg.getZ() + Math.sin(d) * this.minDistance);
   }

   private Double findGroundY(LocalPlayer arg, double d, double e) {
      double d2 = this.getBbWidth() * 0.5;

      for (int i = 2; i >= -4; i--) {
         double d3 = Math.floor(arg.getY()) + i;
         AABB box = new AABB(d - d2, d3, e - d2, d + d2, d3 + this.getBbHeight(), e + d2);
         AABB box2 = box.move(0.0, -0.2, 0.0);
         if (this.level().noCollision(this, box) && !this.level().noCollision(this, box2)) {
            return d3;
         }
      }

      return null;
   }

   private void snapPositionTo(double d, double e, double f) {
      this.velocityX = this.velocityY = this.velocityZ = 0.0;
      this.snapTo(d, e, f, this.getYRot(), this.getXRot());
      this.xOld = d;
      this.yOld = e;
      this.zOld = f;
      this.stuckTicks = 0;
      this.hasWalkTarget = false;
   }
}
