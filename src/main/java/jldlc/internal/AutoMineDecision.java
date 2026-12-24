package jldlc.internal;

public final class AutoMineDecision {
   private final MineTargetAction qqh;
   private final int qqi;
   private final MineTargetEntry qqj;

   public AutoMineDecision(MineTargetAction kind, int id, MineTargetEntry entry) {
      this.qqh = kind;
      this.qqi = id;
      this.qqj = entry;
   }

   public MineTargetAction kind() {
      return this.qqh;
   }

   public int id() {
      return this.qqi;
   }

   public MineTargetEntry entry() {
      return this.qqj;
   }
}
