package jldlc.internal;

public final class TrainingAbortException extends RuntimeException {
   public final String code;

   public TrainingAbortException(String string) {
      super(string);
      this.code = string;
   }
}
