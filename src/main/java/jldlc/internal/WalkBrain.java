package jldlc.internal;

import java.util.Random;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class WalkBrain {
   private static final double twa = 0.12;
   private static final double twb = 0.03;
   private static final int twc = 10;
   public final WalkModel model;
   private final WalkNetModel net;
   private final Random random = new Random();
   private final double[] features = new double[WalkFeatureEncoder.N];
   private final double[] actionProbs = new double[9];
   private final double[] yawDist = new double[WalkNetModel.YAW.length];
   private final double[] pitchDist = new double[WalkNetModel.PITCH.length];
   private final WalkFeatureState state = new WalkFeatureState();
   private final WalkDecision decision = new WalkDecision();
   private WalkBlockGrid blocks;
   private Level lastLevel;
   private int lastX;
   private int lastY;
   private int lastZ;
   private int refreshCount;
   private long lastDecideMs;
   private float lastYaw;
   private float lastPitch;
   private double lastDyaw;
   private double lastDpitch;
   private int actionIndex = 0;
   private boolean sprintLatched;
   private boolean jumping;
   private boolean prevJumping;
   private int ticksSinceJump = 20;
   private double speedSum;
   private int speedSamples;

   public WalkBrain(WalkModel arg) {
      this.model = arg;
      this.net = arg.net.copy();
   }

   public double speed() {
      return this.speedSamples < 40 ? -1.0 : this.speedSum / this.speedSamples * 20.0;
   }

   public void reset() {
      this.lastDecideMs = 0L;
      this.actionIndex = 0;
      this.sprintLatched = false;
      this.jumping = false;
      this.prevJumping = false;
      this.ticksSinceJump = 20;
   }

   public WalkDecision decide(Level arg, Player arg2, WalkTrack arg3, int i, float f, float g, boolean bl) {
      long l = System.currentTimeMillis();
      boolean flag = l - this.lastDecideMs > 140L;
      this.lastDecideMs = l;
      int i2 = (int)Math.floor(arg2.getX());
      int i3 = (int)Math.floor(arg2.getY() + 0.001);
      int i4 = (int)Math.floor(arg2.getZ());
      if (this.blocks == null || arg != this.lastLevel || i2 != this.lastX || i3 != this.lastY || i4 != this.lastZ || ++this.refreshCount >= 10) {
         this.blocks = BlockSnapshotCodec.snap(arg, i2, i3, i4);
         this.lastLevel = arg;
         this.lastX = i2;
         this.lastY = i3;
         this.lastZ = i4;
         this.refreshCount = 0;
      }

      double d = flag ? 0.0 : WalkTrack.wrap(f - this.lastYaw);
      double d2 = flag ? 0.0 : g - this.lastPitch;
      this.state.dyaw2 = flag ? 0.0 : this.lastDyaw;
      this.state.dpitch2 = flag ? 0.0 : this.lastDpitch;
      this.state.dyaw1 = d;
      this.state.dpitch1 = d2;
      this.lastDyaw = d;
      this.lastDpitch = d2;
      this.lastYaw = f;
      this.lastPitch = g;
      if (flag) {
         this.actionIndex = 0;
         this.ticksSinceJump = 20;
         this.jumping = false;
         this.prevJumping = false;
      } else {
         this.ticksSinceJump = this.jumping && !this.prevJumping ? 0 : Math.min(20, this.ticksSinceJump + 1);
         this.prevJumping = this.jumping;
      }

      this.state.x = arg2.getX();
      this.state.y = arg2.getY();
      this.state.z = arg2.getZ();
      this.state.yaw = f;
      this.state.pitch = g;
      this.state.vx = arg2.getX() - arg2.xo;
      this.state.vy = arg2.getY() - arg2.yo;
      this.state.vz = arg2.getZ() - arg2.zo;
      this.state.ground = arg2.onGround();
      this.state.water = arg2.isInWater();
      this.state.climb = arg2.onClimbable();
      this.state.collide = arg2.horizontalCollision;
      this.state.sprinting = arg2.isSprinting();
      double d3 = arg2.getAttributeValue(Attributes.MOVEMENT_SPEED);
      this.state.speed = arg2.isSprinting() ? d3 / 1.3 : d3;
      this.state.sinceJump = this.ticksSinceJump;
      WalkFeatureEncoder.features(this.state, arg3, i, this.blocks, this.features, 0);
      double[] ds = this.net.forward(this.features);
      WalkNetModel.softmax(ds, 0, 9, 1.0, this.actionProbs);
      int i5 = 0;

      for (int i6 = 1; i6 < 9; i6++) {
         if (this.actionProbs[i6] > this.actionProbs[i5]) {
            i5 = i6;
         }
      }

      double d9 = this.actionIndex == 0 ? 0.03 : 0.12;
      if (i5 != this.actionIndex && this.actionProbs[i5] < this.actionProbs[this.actionIndex] + d9) {
         i5 = this.actionIndex;
      }

      this.actionIndex = i5;
      double d4 = WalkNetModel.sigmoid(ds[9]);
      double d5 = WalkNetModel.sigmoid(ds[10]);
      this.sprintLatched = this.sprintLatched ? d5 > 0.42 : d5 > 0.58;
      double d6 = WalkNetModel.pick(WalkNetModel.YAW, ds, 11, this.model.yawTemp, this.model.yawJitter, this.yawDist, this.random);
      double d7 = WalkNetModel.pick(WalkNetModel.PITCH, ds, WalkNetModel.PITCH0, this.model.pitchTemp, this.model.pitchJitter, this.pitchDist, this.random);
      WalkDecision tvw2 = this.decision;
      tvw2.forward = WalkNetModel.FWD[this.actionIndex] > 0;
      tvw2.back = WalkNetModel.FWD[this.actionIndex] < 0;
      tvw2.left = WalkNetModel.LEFT[this.actionIndex] > 0;
      tvw2.right = WalkNetModel.LEFT[this.actionIndex] < 0;
      tvw2.jump = d4 > this.model.jumpThreshold;
      tvw2.sprint = this.sprintLatched && bl && tvw2.forward;
      tvw2.dyaw = d6;
      tvw2.dpitch = Math.max(-90.0 - g, Math.min(90.0 - g, d7));
      this.jumping = tvw2.jump;
      double d8 = Math.hypot(this.state.vx, this.state.vz);
      if (this.state.ground && this.actionIndex != 0 && d8 > 0.05) {
         if (this.speedSamples >= 2000) {
            this.speedSum *= 0.5;
            this.speedSamples /= 2;
         }

         this.speedSum += d8;
         this.speedSamples++;
      }

      return tvw2;
   }

   public void jumped(boolean bl) {
      this.jumping = bl;
   }
}
