package jldlc.internal;

public final class PartyMarkAnimation {
   final SmoothDamp inside = new SmoothDamp(9.0F);
   final SmoothDamp focus = new SmoothDamp(12.0F);
   boolean placed;

   public PartyMarkAnimation() {
   }
}
