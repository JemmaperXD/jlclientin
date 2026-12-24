package jldlc.internal;

import java.awt.Rectangle;
import java.awt.font.GlyphVector;

public final class GlyphRaster {
   final int cp;
   final GlyphVector vector;
   final Rectangle bounds;
   final float advance;
   int x;
   int y;

   GlyphRaster(int i, GlyphVector glyphVector, Rectangle rectangle, float f) {
      this.cp = i;
      this.vector = glyphVector;
      this.bounds = rectangle;
      this.advance = f;
   }
}
