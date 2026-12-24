package jldlc.internal;

public final class NetScratchBuffers {
   final double[] x = new double[32];
   final double[] m = new double[32];
   double[] hidden1 = new double[0];
   double[] hidden2 = new double[0];
   final double[] y = new double[4];
   final double[] sum = new double[4];

   void fit(NeuralNet arg) {
      if (this.hidden1.length != arg.h1) {
         this.hidden1 = new double[arg.h1];
      }

      if (this.hidden2.length != arg.h2) {
         this.hidden2 = new double[arg.h2];
      }
   }
}
