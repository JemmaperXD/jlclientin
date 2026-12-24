package jldlc.internal;

public final class TrainingJob {
   public final NeuroProfile profile;
   public final boolean aura;
   public final boolean mine;
   public final boolean walk;
   public final TrainingProgress progress = new TrainingProgress();
   public final long started = System.currentTimeMillis();
   public volatile String error;
   public volatile boolean done;
   public volatile AimModel result;
   public volatile MineModel mineResult;
   public volatile WalkModel walkResult;
   public volatile long finished;
   boolean applied;

   TrainingJob(NeuroProfile arg) {
      this.profile = arg;
      this.aura = arg.aura();
      this.mine = arg.mine();
      this.walk = arg.walk();
   }
}
