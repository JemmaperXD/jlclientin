package jldlc.internal;

public final class MaceAttackParams {
   private final double reach;
   private final boolean crits;
   private final boolean serverSprinting;
   private final boolean lateSmash;
   private final double spread;
   private final float lookYaw;
   private final float lookPitch;
   private final double maxTurn;
   private final double minFall;
   private final double maxFall;

   public MaceAttackParams(
      double reach,
      boolean crits,
      boolean serverSprinting,
      boolean lateSmash,
      double spread,
      float lookYaw,
      float lookPitch,
      double maxTurn,
      double minFall,
      double maxFall
   ) {
      this.reach = reach;
      this.crits = crits;
      this.serverSprinting = serverSprinting;
      this.lateSmash = lateSmash;
      this.spread = spread;
      this.lookYaw = lookYaw;
      this.lookPitch = lookPitch;
      this.maxTurn = maxTurn;
      this.minFall = minFall;
      this.maxFall = maxFall;
   }

   public double reach() {
      return this.reach;
   }

   public boolean crits() {
      return this.crits;
   }

   public boolean serverSprinting() {
      return this.serverSprinting;
   }

   public boolean lateSmash() {
      return this.lateSmash;
   }

   public double spread() {
      return this.spread;
   }

   public float lookYaw() {
      return this.lookYaw;
   }

   public float lookPitch() {
      return this.lookPitch;
   }

   public double maxTurn() {
      return this.maxTurn;
   }

   public double minFall() {
      return this.minFall;
   }

   public double maxFall() {
      return this.maxFall;
   }
}
