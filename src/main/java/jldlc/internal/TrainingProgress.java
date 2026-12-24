package jldlc.internal;


public final class TrainingProgress {
   public volatile String phase = "data";
   public volatile int epoch;
   public volatile int epochs;
   public volatile int member;
   public volatile int members = 1;
   public volatile int horizon;
   public volatile double trainLoss = Double.NaN;
   public volatile double valLoss = Double.NaN;
   public volatile float[] curve = new float[0];
   public volatile boolean cancel;
}
