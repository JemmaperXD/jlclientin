package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

public final class LyricLineRenderer {
   private static final float snq = 16.0F;
   private static final int snr = 20;
   private static final float[] FONT_SCALES = new float[44];
   private static final FontFace[][] FONT_CACHE = new FontFace[FontWeight.values().length][FONT_SCALES.length];
   private static final float snu = 1.3F;
   private static final float snv = 11.0F;
   private static final float snw = 11.0F;
   private static final float snx = 0.7F;
   private static final float sny = 0.95F;
   private static final float snz = 0.55F;
   private static final float soa = 0.024F;
   private static final float sob = 0.045F;
   private static final long soc = 4500L;
   private static final long sod = 80L;
   private static final float soe = (float) (Math.PI * 2);
   private final LyricGlyph[] glyphs;
   private final long[] wordStarts;
   private final long[] wordEnds;
   private final float[] wordCenterX;
   private final float[] wordCenterY;
   private final float[] wordWidths;
   private final float[] wordScales;
   private final float minX;
   private final float maxX;
   private final float height;
   private final boolean wordSynced;
   public final int line;
   public final boolean card;
   public final long holdUntil;
   public double x;
   public double y;
   public double z;
   public float yawOff;
   public float pitchOff;
   public float dist;
   public float age;
   public float hidden;
   public float screenX;
   public float screenY;
   public boolean screenPlaced;
   private float dissolveTime = -1.0F;
   private float lastBornTime = -1.0F;
   private float[] glyphX = new float[0];
   private float[] glyphY = new float[0];
   private float[] glyphScale = new float[0];
   private float[] glyphRot = new float[0];
   private float[] glyphAlpha = new float[0];
   private float[] glyphDissolve = new float[0];
   private float[] glyphGlowFade = new float[0];
   private int[] glyphColor = new int[0];
   private final float[] wordAppear;
   private final float[] wordHighlight;

   private LyricLineRenderer(int i, boolean bl, List<TimedTextWord> list, float f, long l, Random random, boolean wordSynced) {
      this.line = i;
      this.card = bl;
      this.wordSynced = wordSynced;
      this.holdUntil = l;
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();
      ArrayList list4 = new ArrayList();
      float f2 = 0.0F;

      for (TimedTextWord smw2 : list) {
         float f3 = measureWidth(smw2.text, smw2.weight) * smw2.scale;
         float f4 = measureWidth(" ", smw2.weight) * smw2.scale;
         if (!list4.isEmpty() && (smw2.newRow || f2 + f4 + f3 > f)) {
            list2.add(list4);
            list3.add(f2);
            list4 = new ArrayList();
            f2 = 0.0F;
         }

         f2 += (list4.isEmpty() ? 0.0F : f4) + f3;
         list4.add(smw2);
      }

      if (!list4.isEmpty()) {
         list2.add(list4);
         list3.add(f2);
      }

      float[] fs = new float[list2.size()];
      float f11 = 0.0F;

      for (int i7 = 0; i7 < list2.size(); i7++) {
         float f12 = 0.0F;

         for (TimedTextWord smw3 : (Iterable<TimedTextWord>)((List)list2.get(i7))) {
            f12 = Math.max(f12, smw3.scale);
         }

         fs[i7] = 1.3F * f12;
         f11 += fs[i7];
      }

      int i8 = list.size();
      this.wordStarts = new long[i8];
      this.wordEnds = new long[i8];
      this.wordCenterX = new float[i8];
      this.wordCenterY = new float[i8];
      this.wordWidths = new float[i8];
      this.wordScales = new float[i8];
      this.wordAppear = new float[i8];
      this.wordHighlight = new float[i8];
      ArrayList list5 = new ArrayList();
      float f13 = -f11 * 0.5F;
      int i9 = 0;
      float f5 = Float.MAX_VALUE;
      float f6 = -Float.MAX_VALUE;

      for (int i2 = 0; i2 < list2.size(); i2++) {
         float f7 = f13 + fs[i2] * 0.5F;
         f13 += fs[i2];
         float f8 = -(Float)list3.get(i2) * 0.5F;
         boolean flag = true;

         for (TimedTextWord smw4 : (Iterable<TimedTextWord>)((List)list2.get(i2))) {
            if (!flag) {
               f8 += measureWidth(" ", smw4.weight) * smw4.scale;
            }

            flag = false;
            float f9 = f8;
            int i3 = smw4.text.codePointCount(0, smw4.text.length());
            long l2 = i3 <= 1 ? 0L : Math.min(45L, Math.max(0L, (smw4.end - smw4.start) / i3));
            int i4 = 0;

            for (int i5 = 0; i5 < smw4.text.length(); i4++) {
               int i6 = smw4.text.codePointAt(i5);
               i5 += Character.charCount(i6);
               String text = new String(Character.toChars(i6));
               float f10 = measureWidth(text, smw4.weight) * smw4.scale;
               if (!Character.isWhitespace(i6)) {
                  list5.add(
                     new LyricGlyph(
                        text,
                        smw4.weight,
                        smw4.scale,
                        f8 + f10 * 0.5F,
                        f7,
                        i9,
                        smw4.start == Long.MIN_VALUE
                           ? Long.MIN_VALUE
                           : (wordSynced ? smw4.start : smw4.start + l2 * i4),
                        smw4.dim
                     )
                  );
               }

               f8 += f10;
            }

            this.wordStarts[i9] = smw4.start;
            this.wordEnds[i9] = smw4.end;
            this.wordCenterX[i9] = (f9 + f8) * 0.5F;
            this.wordCenterY[i9] = f7;
            this.wordWidths[i9] = f8 - f9;
            this.wordScales[i9] = smw4.scale;
            f5 = Math.min(f5, f9);
            f6 = Math.max(f6, f8);
            i9++;
         }
      }

      this.glyphs = (LyricGlyph[])list5.toArray(new LyricGlyph[0]);
      this.minX = f5 == Float.MAX_VALUE ? 0.0F : f5;
      this.maxX = f6 == -Float.MAX_VALUE ? 0.0F : f6;
      this.height = f11;
      float f14 = Math.max(0.001F, this.maxX - this.minX);

      for (LyricGlyph smt2 : this.glyphs) {
         smt2.vx = (random.nextFloat() * 2.0F - 1.0F) * 0.55F;
         smt2.vy = -(0.35F + random.nextFloat() * 0.8F);
         smt2.vr = (random.nextFloat() * 2.0F - 1.0F) * 0.9F;
         smt2.delay = 0.55F * (0.75F * (smt2.x - this.minX) / f14 + 0.25F * random.nextFloat());
         smt2.phase = random.nextFloat() * (float) (Math.PI * 2);
         smt2.s1 = random.nextFloat() * 2.0F - 1.0F;
         smt2.s2 = random.nextFloat() * 2.0F - 1.0F;
      }
   }

   public static LyricLineRenderer line(int i, LyricLine arg, Random random) {
      String[] texts = arg.text().split(" ");
      long[] ls = new long[texts.length];
      long[] ls2 = new long[texts.length];
      long[] ls3 = arg.words();
      long l = Math.max(300L, arg.end() - arg.start());
      boolean wordSynced = ls3 != null && ls3.length == texts.length;
      if (wordSynced) {
         for (int i3 = 0; i3 < texts.length; i3++) {
            ls[i3] = ls3[i3];
            ls2[i3] = i3 + 1 < texts.length ? ls3[i3 + 1] : Math.min(arg.end(), ls3[i3] + 900L);
         }
      } else {
         int i2 = 0;

         for (String text2 : texts) {
            i2 += text2.length();
         }

         long l2 = Math.max(500L, Math.min((long)(l * 0.9), i2 * 80L));
         int i5 = 0;

         for (int i6 = 0; i6 < texts.length; i6++) {
            ls[i6] = arg.start() + l2 * i5 / Math.max(1, i2);
            i5 += texts[i6].length();
            ls2[i6] = arg.start() + l2 * i5 / Math.max(1, i2);
         }
      }

      ArrayList list = new ArrayList(texts.length);

      for (int i4 = 0; i4 < texts.length; i4++) {
         list.add(new TimedTextWord(texts[i4], FontWeight.SEMIBOLD, 1.0F, ls[i4], ls2[i4], false, false));
      }

      return new LyricLineRenderer(i, false, list, 11.0F, ls2[ls2.length - 1] + 4500L, random, wordSynced);
   }

   public static LyricLineRenderer card(String string, String string2, Random random) {
      ArrayList list = new ArrayList();

      for (String text : string.split(" ")) {
         if (!text.isEmpty()) {
            list.add(new TimedTextWord(text, FontWeight.BOLD, 1.35F, Long.MIN_VALUE, Long.MIN_VALUE, false, false));
         }
      }

      boolean flag = true;

      for (String text2 : string2.split(" ")) {
         if (!text2.isEmpty()) {
            list.add(new TimedTextWord(text2, FontWeight.MEDIUM, 0.62F, Long.MIN_VALUE, Long.MIN_VALUE, flag, true));
            flag = false;
         }
      }

      return new LyricLineRenderer(-1, true, list, 11.0F, Long.MAX_VALUE, random, false);
   }

   public boolean isEmpty() {
      return this.glyphs.length == 0;
   }

   public float width() {
      return this.maxX - this.minX;
   }

   public float height() {
      return this.height;
   }

   public void dissolve() {
      if (!(this.dissolveTime >= 0.0F)) {
         this.dissolveTime = 0.0F;

         for (LyricGlyph smt2 : this.glyphs) {
            if (smt2.born > this.age) {
               smt2.born = -1.0F;
            }
         }
      }
   }

   public boolean dissolving() {
      return this.dissolveTime >= 0.0F;
   }

   public boolean finished() {
      return this.dissolveTime > 1.8824999F;
   }

   public void update(float f, long l) {
      this.age += f;
      if (this.dissolveTime >= 0.0F) {
         this.dissolveTime += f;
      } else {
         for (LyricGlyph smt2 : this.glyphs) {
            if (smt2.born < 0.0F && (this.card || l >= smt2.due)) {
               float f2 = this.wordSynced
                  ? this.age
                  : Math.max(this.age, this.lastBornTime + (this.card ? 0.045F : 0.024F));
               smt2.born = f2;
               this.lastBornTime = Math.max(this.lastBornTime, f2);
            }
         }

         float f3 = Math.min(1.0F, f * 9.0F);

         for (LyricGlyph smt3 : this.glyphs) {
            boolean flag = !this.card && l >= this.wordStarts[smt3.word] && l < this.wordEnds[smt3.word];
            smt3.highlight = smt3.highlight + ((flag ? 1.0F : 0.0F) - smt3.highlight) * f3;
         }
      }
   }

   public void draw(GuiGraphics arg, float f, float g, float h, TextStyle arg2, GpuTextureView gpuTextureView) {
      float f2 = arg2.alpha() * (1.0F - 0.85F * this.hidden);
      if (!(f2 <= 0.01F) && this.glyphs.length != 0) {
         int i = this.glyphs.length;
         if (this.glyphX.length < i) {
            this.glyphX = new float[i];
            this.glyphY = new float[i];
            this.glyphScale = new float[i];
            this.glyphRot = new float[i];
            this.glyphAlpha = new float[i];
            this.glyphDissolve = new float[i];
            this.glyphGlowFade = new float[i];
            this.glyphColor = new int[i];
         }

         Arrays.fill(this.wordAppear, 0.0F);
         Arrays.fill(this.wordHighlight, 0.0F);
         float f3 = Math.max(0.001F, this.maxX - this.minX);
         boolean flag = false;

         for (int i2 = 0; i2 < i; i2++) {
            LyricGlyph smt2 = this.glyphs[i2];
            if (!(smt2.born < 0.0F) && !(this.age < smt2.born)) {
               float f4 = EasingFunctions.clamp01((this.age - smt2.born) / 0.7F);
               float f5 = this.dissolveTime < 0.0F ? 0.0F : EasingFunctions.clamp01((this.dissolveTime - smt2.delay) / 0.95F);
               float f6 = 1.0F - f5;
               float f7 = EasingFunctions.outCubic(f4 * 1.5F) * f6 * f6;
               this.glyphAlpha[i2] = f7;
               if (!(f7 <= 0.004F)) {
                  flag = true;
                  float f8 = EasingFunctions.outCubic(f5);
                  float f9 = (1.0F - EasingFunctions.outBack(f4)) * 0.5F * smt2.scale;
                  float f10 = (float)Math.sin(this.age * 1.6F + smt2.phase) * 0.035F * smt2.scale;
                  this.glyphX[i2] = f + (smt2.x + smt2.vx * f8 * 1.5F) * h;
                  this.glyphY[i2] = g + (smt2.y + f9 + f10 + smt2.vy * f8 * 1.8F) * h;
                  this.glyphScale[i2] = (1.25F - 0.25F * EasingFunctions.outCubic(f4)) * (1.0F - 0.3F * f8) * (1.0F + 0.08F * smt2.highlight);
                  this.glyphRot[i2] = smt2.vr * f8;
                  this.glyphDissolve[i2] = ((1.0F - EasingFunctions.outCubic(f4)) * 0.14F + f8 * 0.2F) * smt2.scale;
                  this.glyphGlowFade[i2] = 1.0F - EasingFunctions.outCubic(f4 * 1.4F);
                  int i3 = Colors.lerp(arg2.tone(), arg2.tone2(), (smt2.x - this.minX) / f3);
                  int i4 = Colors.lerp(i3, -1, 0.55F);
                  int i5 = Colors.lerp(-1, i3, (smt2.dim ? 0.3F : 0.14F) + 0.5F * smt2.highlight);
                  this.glyphColor[i2] = Colors.lerp(i5, i4, this.glyphGlowFade[i2] * 0.85F);
                  float f11 = EasingFunctions.outCubic(f4 * 1.5F) * f6;
                  this.wordAppear[smt2.word] = Math.max(this.wordAppear[smt2.word], f11);
                  this.wordHighlight[smt2.word] = Math.max(this.wordHighlight[smt2.word], smt2.highlight);
               }
            } else {
               this.glyphAlpha[i2] = 0.0F;
            }
         }

         if (flag) {
            if (gpuTextureView != null) {
               if (arg2.shadow()) {
                  Draw2D.additive(false);

                  for (int i6 = 0; i6 < this.wordAppear.length; i6++) {
                     float f13 = this.wordAppear[i6] * f2;
                     if (!(f13 <= 0.01F)) {
                        float f18 = this.wordScales[i6];
                        float f22 = this.wordWidths[i6] * h + 1.8F * h * f18;
                        float f27 = 2.1F * h * f18;
                        float f31 = f + this.wordCenterX[i6] * h;
                        float f33 = g + this.wordCenterY[i6] * h;
                        Draw2D.image(
                           arg, gpuTextureView, f31 - f22 * 0.5F, f33 - f27 * 0.5F, f22, f27, 0.0F, Colors.withAlpha(0, Math.round(72.0F * f13))
                        );
                     }
                  }
               }

               if (arg2.glow() > 0.01F) {
                  Draw2D.additive(true);

                  for (int i7 = 0; i7 < this.wordAppear.length; i7++) {
                     float f14 = this.wordAppear[i7] * f2 * arg2.glow();
                     if (!(f14 <= 0.01F)) {
                        float f19 = this.wordScales[i7];
                        float f23 = this.wordWidths[i7] * h + 1.4F * h * f19;
                        float f28 = 1.75F * h * f19;
                        float f32 = f + this.wordCenterX[i7] * h;
                        float f34 = g + this.wordCenterY[i7] * h;
                        int i15 = Colors.lerp(arg2.tone(), arg2.tone2(), (this.wordCenterX[i7] - this.minX) / f3);
                        Draw2D.image(
                           arg,
                           gpuTextureView,
                           f32 - f23 * 0.5F,
                           f34 - f28 * 0.5F,
                           f23,
                           f28,
                           0.0F,
                           Colors.withAlpha(i15, Math.round((40.0F + 70.0F * this.wordHighlight[i7]) * f14))
                        );
                     }
                  }

                  for (int i8 = 0; i8 < i; i8++) {
                     float f15 = this.glyphGlowFade[i8] * this.glyphAlpha[i8] * f2 * (0.35F + 0.65F * arg2.glow());
                     if (!(f15 <= 0.01F)) {
                        float f20 = 2.4F * h * this.glyphs[i8].scale * this.glyphScale[i8];
                        Draw2D.sprite(arg, gpuTextureView, this.glyphX[i8], this.glyphY[i8], f20, Colors.withAlpha(this.glyphColor[i8], Math.round(150.0F * f15)));
                     }
                  }

                  Draw2D.additive(false);
               }
            }

            if (arg2.shadow()) {
               float f12 = 0.045F * h;
               float f16 = 0.065F * h;

               for (int i11 = 0; i11 < i; i11++) {
                  float f24 = this.glyphAlpha[i11] * f2;
                  if (!(f24 <= 0.01F)) {
                     drawGlyph(
                        arg,
                        this.glyphs[i11],
                        this.glyphX[i11] + f12 * this.glyphs[i11].scale,
                        this.glyphY[i11] + f16 * this.glyphs[i11].scale,
                        h,
                        this.glyphScale[i11],
                        this.glyphRot[i11],
                        Colors.withAlpha(0, Math.round(90.0F * f24))
                     );
                  }
               }
            }

            for (int i9 = 0; i9 < i; i9++) {
               float f17 = this.glyphAlpha[i9] * f2;
               if (!(f17 <= 0.01F)) {
                  LyricGlyph smt4 = this.glyphs[i9];
                  float f25 = this.glyphDissolve[i9] * h;
                  float f29 = f17;
                  if (f25 > 0.35F) {
                     f29 = f17 * (1.0F - Math.min(0.55F, this.glyphDissolve[i9] * 2.8F));
                     int i12 = Colors.withAlpha(this.glyphColor[i9], Math.round(255.0F * f17 * 0.3F * (smt4.dim ? 0.8F : 1.0F)));
                     float f35 = f25 * 0.7071F;
                     drawGlyph(arg, smt4, this.glyphX[i9] - f35, this.glyphY[i9] - f35, h, this.glyphScale[i9], this.glyphRot[i9], i12);
                     drawGlyph(arg, smt4, this.glyphX[i9] + f35, this.glyphY[i9] - f35, h, this.glyphScale[i9], this.glyphRot[i9], i12);
                     drawGlyph(arg, smt4, this.glyphX[i9] - f35, this.glyphY[i9] + f35, h, this.glyphScale[i9], this.glyphRot[i9], i12);
                     drawGlyph(arg, smt4, this.glyphX[i9] + f35, this.glyphY[i9] + f35, h, this.glyphScale[i9], this.glyphRot[i9], i12);
                  }

                  drawGlyph(
                     arg,
                     smt4,
                     this.glyphX[i9],
                     this.glyphY[i9],
                     h,
                     this.glyphScale[i9],
                     this.glyphRot[i9],
                     Colors.withAlpha(this.glyphColor[i9], Math.round(255.0F * f29 * (smt4.dim ? 0.8F : 1.0F)))
                  );
               }
            }

            if (gpuTextureView != null && arg2.particles() && this.dissolveTime >= 0.0F) {
               Draw2D.additive(true);

               for (int i10 = 0; i10 < i; i10++) {
                  LyricGlyph smt3 = this.glyphs[i10];
                  if (!(smt3.born < 0.0F)) {
                     float f21 = EasingFunctions.clamp01((this.dissolveTime - smt3.delay) / 1.2825F);
                     if (!(f21 <= 0.0F) && !(f21 >= 1.0F)) {
                        float f26 = EasingFunctions.outCubic(f21);
                        float f30 = (float)Math.sin(Math.PI * f21) * f2;
                        int i13 = Colors.lerp(arg2.tone(), arg2.tone2(), (smt3.x - this.minX) / f3);
                        int i14 = Colors.lerp(i13, -1, 0.65F);

                        for (int i16 = 0; i16 < 2; i16++) {
                           float f36 = i16 == 0 ? smt3.s1 : smt3.s2;
                           float f37 = f
                              + (smt3.x + (smt3.vx + f36 * 0.7F) * f26 * 2.2F) * h
                              + (float)Math.sin(this.dissolveTime * 5.0F + smt3.phase + i16) * 0.08F * h;
                           float f38 = g + (smt3.y + smt3.vy * (1.4F + 0.5F * i16) * f26 * 2.2F) * h;
                           float f39 = Math.max(1.2F, h * 0.14F * smt3.scale * (1.0F - 0.5F * f21));
                           Draw2D.sprite(arg, gpuTextureView, f37, f38, f39 * 4.0F, Colors.withAlpha(i13, Math.round(80.0F * f30)));
                           Draw2D.sprite(arg, gpuTextureView, f37, f38, f39, Colors.withAlpha(i14, Math.round(230.0F * f30)));
                        }
                     }
                  }
               }

               Draw2D.additive(false);
            }
         }
      }
   }

   private static void drawGlyph(GuiGraphics arg, LyricGlyph arg2, float f, float g, float h, float i, float j, int k) {
      if (k >>> 24 != 0) {
         float f2 = h * arg2.scale;
         int i2 = fontIndex(f2);
         FontFace vdn2 = fontFor(arg2.weight, i2);
         float f3 = f2 * i / (16.0F * FONT_SCALES[i2]);
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(f, g);
         if (j != 0.0F) {
            matrix3x2fStack.rotate(j);
         }

         matrix3x2fStack.scale(f3, f3);
         vdn2.draw(arg, arg2.glyph, -vdn2.width(arg2.glyph) * 0.5F, vdn2.centerTop(0.0F), k);
         matrix3x2fStack.popMatrix();
      }
   }

   private static int fontIndex(float f) {
      int i = Math.round((float)(Math.log(Math.max(0.01F, f) / 16.0F) / Math.log(2.0) * 8.0)) + 20;
      return Math.max(0, Math.min(FONT_SCALES.length - 1, i));
   }

   private static FontFace fontFor(FontWeight arg, int i) {
      FontFace vdn2 = FONT_CACHE[arg.ordinal()][i];
      if (vdn2 == null) {
         vdn2 = FontRegistry.get(arg, 16.0F * FONT_SCALES[i]);
         FONT_CACHE[arg.ordinal()][i] = vdn2;
      }

      return vdn2;
   }

   private static float measureWidth(String string, FontWeight arg) {
      return fontFor(arg, 20).width(string) / 16.0F;
   }

   static {
      for (int i = 0; i < FONT_SCALES.length; i++) {
         FONT_SCALES[i] = (float)Math.pow(2.0, (i - 20) / 8.0);
      }

      FONT_SCALES[20] = 1.0F;
   }
}
