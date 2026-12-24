package jldlc.internal;

public final class AimTrainResult {
   public MineChoiceNet net;
   public double top1;
   public double top3;
   public double nll;
   public double base1;
   public int trainEvents;
   public int valEvents;
   public int epochs;
}
