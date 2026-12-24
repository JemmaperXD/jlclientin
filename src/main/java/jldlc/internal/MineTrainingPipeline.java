package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class MineTrainingPipeline {
   public static final int MIN_EVENTS = 80;
   public static final int MIN_LEGS = 2000;
   private static final int tvg = 24;
   private static final int MAX_REACTIONS = 600;
   private static final int MAX_RESIDUALS = 14000;
   private static final int MAX_AIM_POINTS = 1500;

   private MineTrainingPipeline() {
   }

   public static double beta(int i) {
      return i <= 0 ? 0.0 : (i >= 20 ? 1.0 : 0.5);
   }

   public static MineModel run(List<MineRecording> list, AimTrainConfig arg, int i, int j, int k, TrainingProgress arg2) {
      arg2.phase = "data";
      List list2 = MineDataset.prepare(list, beta(k), arg2);
      ChoiceTrainingStats tsl2 = MineDataset.events(list2, arg2);
      if (tsl2.list.size() < 80) {
         throw new TrainingAbortException("few");
      } else {
         LegsTrainingBuffer trp2 = MineDataset.legs(list2, arg2);
         List list3 = MineDataset.rotation(list);
         AimTrainResult tqj2 = AimNetTrainer.train(tsl2.list, 24, i, arg.seed, arg2);
         WalkTrainResult trm2 = trp2.n >= 2000 ? WalkNetTrainer.train(trp2, j, arg.seed ^ 2654435769L, arg2) : null;
         arg.track = false;
         arg.minWindow = 1;
         AimModel tck2 = AimModelTrainer.run(list3, arg, arg2);
         List list4 = MineDataset.reactions(list);
         PlaystyleStats tvq2 = MineDataset.style(list2, list4);
         ArrayList list5 = new ArrayList(list4);
         Collections.shuffle(list5, new Random(arg.seed ^ 2685821657736338717L));
         int i2 = Math.min(600, list5.size());
         tck2.reactions = new int[i2];

         for (int i3 = 0; i3 < i2; i3++) {
            tck2.reactions[i3] = Math.min(255, (Integer)list5.get(i3));
         }

         tck2.turnCap = tvq2.turnCap;
         trimResiduals(tck2);
         MineModel ttb2 = new MineModel();
         ttb2.hand = tck2;
         ttb2.brain = tqj2.net;
         ttb2.style = tvq2;
         ttb2.top1 = tqj2.top1;
         ttb2.top3 = tqj2.top3;
         ttb2.base1 = tqj2.base1;
         ttb2.nll = tqj2.nll;
         ttb2.events = tsl2.list.size();
         ttb2.valEvents = tqj2.valEvents;
         if (trm2 != null) {
            ttb2.legs = trm2.legs;
            ttb2.legsAcc = trm2.accuracy;
            ttb2.legsBase = trm2.baseline;
            ttb2.legsJump = trm2.jumpAcc;
            ttb2.legsSprint = trm2.sprintAcc;
            ttb2.legsSamples = trm2.samples;
         }

         ttb2.boost = k;
         ttb2.created = System.currentTimeMillis();
         arg2.phase = "finish";
         return ttb2;
      }
   }

   private static void trimResiduals(AimModel arg) {
      int i = arg.resX.length;
      if (i > 14000) {
         arg.resX = Arrays.copyOf(arg.resX, 14000);
         arg.resY = Arrays.copyOf(arg.resY, 14000);
         arg.resBin = Arrays.copyOf(arg.resBin, 14000);
         arg.resLink = Arrays.copyOf(arg.resLink, 14000);
         arg.resLink[13999] = false;
      }

      if (arg.aimU.length > 1500) {
         arg.aimU = Arrays.copyOf(arg.aimU, 1500);
         arg.aimV = Arrays.copyOf(arg.aimV, 1500);
      }
   }
}
