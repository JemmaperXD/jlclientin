package jldlc.internal;

public final class RetiredIconAtlas {
   public final IconAtlas vix;
   public final long viy;

   public RetiredIconAtlas(IconAtlas sheet, long frame) {
      this.vix = sheet;
      this.viy = frame;
   }

   public IconAtlas sheet() {
      return this.vix;
   }

   public long frame() {
      return this.viy;
   }
}
