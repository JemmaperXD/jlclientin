package jldlc.internal;

public final class RolloutGradientBuffers {
   final double[] grad;
   final double[][] s = new double[24][32];
   final double[][] x = new double[24][32];
   final double[][] acts1;
   final double[][] acts2;
   final double[][] y = new double[24][4];
   final double[] errorX = new double[25];
   final double[] errorY = new double[25];
   final double[] deltaX = new double[25];
   final double[] deltaY = new double[25];
   final double[] localErrorGradX = new double[25];
   final double[] localErrorGradY = new double[25];
   final double[] localDeltaGradX = new double[25];
   final double[] localDeltaGradY = new double[25];
   final double[] errorGradX = new double[25];
   final double[] errorGradY = new double[25];
   final double[] deltaGradX = new double[25];
   final double[] deltaGradY = new double[25];
   final double[] outGrad = new double[4];
   final double[] inGrad = new double[32];
   final double[] stateGrad = new double[32];
   final double[] scratch1;
   final double[] scratch2;
   double loss;
   int steps;
   double lambda = 10.0;

   RolloutGradientBuffers(NeuralNet arg) {
      this.grad = new double[arg.size()];
      this.acts1 = new double[24][arg.h1];
      this.acts2 = new double[24][arg.h2];
      this.scratch1 = new double[arg.h1];
      this.scratch2 = new double[arg.h2];
   }
}
