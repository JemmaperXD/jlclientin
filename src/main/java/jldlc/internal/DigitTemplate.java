package jldlc.internal;

public final class DigitTemplate {
   public final byte esu;
   public final float[] esv;
   public final float esw;

   public DigitTemplate(byte digit, float[] feat, float norm) {
      this.esu = digit;
      this.esv = feat;
      this.esw = norm;
   }

   public byte digit() {
      return this.esu;
   }

   public float[] feat() {
      return this.esv;
   }

   public float norm() {
      return this.esw;
   }
}
