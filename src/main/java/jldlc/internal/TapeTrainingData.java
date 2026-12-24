package jldlc.internal;

import java.util.Arrays;

public final class TapeTrainingData {
   public final MineRecording tape;
   public final int[] reach;
   public final int[] reachDia;
   public final double[] rate;
   public final double[] weight;

   TapeTrainingData(MineRecording arg) {
      this.tape = arg;
      int i = arg.ticks.size();
      this.reach = new int[i];
      this.reachDia = new int[i];
      this.rate = new double[i];
      this.weight = new double[i];
      Arrays.fill(this.weight, 1.0);
   }
}
