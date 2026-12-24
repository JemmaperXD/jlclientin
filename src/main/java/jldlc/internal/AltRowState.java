package jldlc.internal;

public final class AltRowState {
   public final AccountEntry alt;
   public final SmoothDamp hover = new SmoothDamp(14.0F);
   public final SmoothDamp loginHover = new SmoothDamp(14.0F);
   public final SmoothDamp binHover = new SmoothDamp(14.0F);
   public float bornAt;
   public float goneAt = -1.0F;
   public float pressAt = -10.0F;
   public float px;

   public AltRowState(AccountEntry arg, float f) {
      this.alt = arg;
      this.bornAt = f;
   }
}
