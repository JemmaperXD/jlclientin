package jldlc.internal;

public final class RetiredFontAtlas {
   public final GlyphAtlas fontAtlas;
   public final long retiredAtFrame;

   public RetiredFontAtlas(GlyphAtlas atlas, long frame) {
      this.fontAtlas = atlas;
      this.retiredAtFrame = frame;
   }

   public GlyphAtlas atlas() {
      return this.fontAtlas;
   }

   public long frame() {
      return this.retiredAtFrame;
   }
}
