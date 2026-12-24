package jldlc.internal;

public final class LyricGlyph {
   final String glyph;
   final FontWeight weight;
   final float scale;
   final float x;
   final float y;
   final int word;
   final long due;
   final boolean dim;
   float vx;
   float vy;
   float vr;
   float delay;
   float phase;
   float s1;
   float s2;
   float born = -1.0F;
   float highlight;

   LyricGlyph(String string, FontWeight arg, float f, float g, float h, int i, long l, boolean bl) {
      this.glyph = string;
      this.weight = arg;
      this.scale = f;
      this.x = g;
      this.y = h;
      this.word = i;
      this.due = l;
      this.dim = bl;
   }
}
