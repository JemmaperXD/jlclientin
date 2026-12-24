package jldlc.internal;

import java.util.Locale;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class HumanAimSolver {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final double YAW_WOBBLE = 33.5;
   private static final double PITCH_WOBBLE = 15.0;
   private static final double PHASE_TIME_SCALE = 0.021321961620469083;
   private static final double MIN_RATE = 0.8;
   private static final double lkn = 1.25;
   private static final int RATE_STEPS = 24;
   private static final double RATE_PENALTY = 1.5;
   private static final int MAX_STRIKE_TICKS = 12;
   private static final int EXTRA_TICKS = 2;
   private static final double HITBOX_FRACTION = 0.4;
   private static final long lkt = 50L;
   private final AuraTargetState aimContext;
   private final MouseTurnQuantizer mouseGrid = new MouseTurnQuantizer();
   private final float[] yawAt = new float[16];
   private final float[] pitchAt = new float[16];
   private double phase;
   private long startMs;
   private double bestRate;
   private double bestError;
   private float outYaw;
   private float outPitch;
   private int etaTicks = -1;

   public HumanAimSolver(AuraTargetState arg) {
      this.aimContext = arg;
   }

   public String debug() {
      return String.format(Locale.ROOT, "eta=%d rate=%.2f miss=%.1f", this.etaTicks, this.bestRate, this.bestError);
   }

   public float yaw() {
      return this.outYaw;
   }

   public float pitch() {
      return this.outPitch;
   }

   public boolean rotate(float f, float g) {
      if (mc.player != null && this.aimContext.target != null) {
         double d = 1.0;
         if (this.aimContext.attackReady) {
            d = 0.5;
         }

         float f2 = Mth.wrapDegrees(this.aimContext.yawToTarget - f);
         float f3 = Mth.clamp(this.aimContext.pitchToTarget - g, -90.0F, 90.0F);
         f2 += Math.signum(f2) * 25.0F;
         double d2 = this.advancePhase(f, g, d);
         float f4 = (float)(Math.sin(d2) * 33.5 * d + f2 * 0.2);
         float f5 = (float)(Math.cos(d2) * 15.0 * d + f3 * 0.1);
         this.outYaw = f + this.mouseGrid.fix(f4, true);
         this.outPitch = Mth.clamp(g + this.mouseGrid.fix(f5, false), -90.0F, 90.0F);
         return true;
      } else {
         return false;
      }
   }

   private double advancePhase(float f, float g, double d) {
      if (this.startMs == 0L) {
         this.startMs = System.currentTimeMillis();
         this.phase = this.startMs * 0.021321961620469083;
         return this.phase;
      } else {
         double d2 = 1.0660980810234542;
         int i = this.strikeTicks();
         this.etaTicks = i;
         this.predictAngles(Math.min(i + 2, 15));
         double d3 = this.angularSize(true);
         double d4 = this.angularSize(false);
         this.optimizeRate(d2, f, g, d, i, i, d3, d4);
         if (this.bestError > 0.0) {
            this.optimizeRate(d2, f, g, d, i, i + 2, d3, d4);
         }

         this.phase = this.phase + d2 * this.bestRate;
         return this.phase;
      }
   }

   private void optimizeRate(double d, float f, float g, double e, int i, int j, double h, double k) {
      double d2 = 1.0;
      double d3 = Double.MAX_VALUE;
      double d4 = Double.MAX_VALUE;

      for (int i2 = 0; i2 <= 24; i2++) {
         double d5 = 0.8 + 0.44999999999999996 * i2 / 24.0;
         double d6 = this.simulateError(d * d5, f, g, e, i, j, h, k);
         double d7 = d6 + Math.abs(d5 - 1.0) * 1.5;
         if (d7 < d3) {
            d3 = d7;
            d2 = d5;
            d4 = d6;
         }
      }

      this.bestRate = d2;
      this.bestError = d4;
   }

   private double simulateError(double d, float f, float g, double e, int i, int j, double h, double k) {
      double d2 = this.phase;
      float f2 = f;
      float f3 = g;
      double d3 = Double.MAX_VALUE;

      for (int i2 = 0; i2 <= j; i2++) {
         d2 += d;
         double d4 = i2 >= i ? Math.min(e, 0.5) : e;
         float f4 = Mth.wrapDegrees(this.yawAt[i2] - f2);
         float f5 = Mth.clamp(this.pitchAt[i2] - f3, -90.0F, 90.0F);
         f2 += (float)(Math.sin(d2) * 33.5 * d4 + (f4 + Math.signum(f4) * 25.0F) * 0.2);
         f3 = Mth.clamp(f3 + (float)(Math.cos(d2) * 15.0 * d4 + f5 * 0.1), -90.0F, 90.0F);
         if (i2 >= i) {
            double d5 = Math.max(0.0, Math.abs(Mth.wrapDegrees(this.yawAt[i2] - f2)) - h);
            double d6 = Math.max(0.0, Math.abs(this.pitchAt[i2] - f3) - k);
            d3 = Math.min(d3, d5 + d6);
         }
      }

      return d3;
   }

   private int strikeTicks() {
      return Mth.clamp(this.aimContext.strikeIn, 0, 12);
   }

   private void predictAngles(int i) {
      this.yawAt[0] = this.aimContext.yawToTarget;
      this.pitchAt[0] = this.aimContext.pitchToTarget;

      for (int i2 = 1; i2 <= i; i2++) {
         Vec3 vec = this.aimContext.eyeAt[i2];
         Vec3 vec2 = this.aimContext.targetAt[i2];
         if (vec != null && vec2 != null) {
            double d = vec2.x - vec.x;
            double d2 = vec2.y - vec.y;
            double d3 = vec2.z - vec.z;
            this.yawAt[i2] = (float)(Math.toDegrees(Math.atan2(d3, d)) - 90.0);
            this.pitchAt[i2] = (float)(-Math.toDegrees(Math.atan2(d2, Math.hypot(d, d3))));
         } else {
            this.yawAt[i2] = this.yawAt[i2 - 1];
            this.pitchAt[i2] = this.pitchAt[i2 - 1];
         }
      }
   }

   private double angularSize(boolean bl) {
      AABB box2 = this.aimContext.box;
      double d = bl ? Math.min(box2.getXsize(), box2.getZsize()) : box2.getYsize();
      Vec3 vec = mc.player.getEyePosition();
      Vec3 vec2 = box2.getCenter();
      double d2 = Math.max(0.05, Math.hypot(vec2.x - vec.x, vec2.z - vec.z));
      return Math.toDegrees(Math.atan2(d * 0.4, d2));
   }

   public void enabled() {
      this.mouseGrid.reset();
      this.startMs = 0L;
   }

   public void targetNull() {
      this.mouseGrid.reset();
      this.startMs = 0L;
   }
}
