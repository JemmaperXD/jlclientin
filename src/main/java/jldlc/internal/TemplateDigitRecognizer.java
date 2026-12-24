package jldlc.internal;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public final class TemplateDigitRecognizer {
   private static final int TEMPLATE_W = 20;
   private static final int TEMPLATE_H = 28;
   private static final int TEMPLATE_PIXELS = 560;
   private static volatile DigitTemplate[] templateCache;

   private TemplateDigitRecognizer() {
   }

   public static CaptchaResult solve(BufferedImage bufferedImage) {
      short s = 512;
      int i = Math.max(1, Math.round((float)bufferedImage.getHeight() * s / bufferedImage.getWidth()));
      int[] is2 = toGray(bufferedImage, s, i);
      is2 = medianFilter(is2, s, i);
      boolean[] flags = new boolean[s * i];

      for (int i2 = 0; i2 < is2.length; i2++) {
         flags[i2] = is2[i2] < 175;
      }

      flags = morphClose(flags, s, i, 4);
      int[] is4 = new int[s * i];
      List<int[]> list = connectedComponents(flags, s, i, is4);
      list.removeIf(is -> is[4] < 2000 || is[3] < 80 || is[3] > 220 || is[2] < 20 || is[2] > 150);
      if (list.size() >= 3 && list.size() <= 8) {
         int i3 = Integer.MAX_VALUE;
         int i4 = Integer.MIN_VALUE;
         int i5 = Integer.MAX_VALUE;
         int i6 = Integer.MIN_VALUE;

         for (int[] is3 : list) {
            int i7 = is3[0] + is3[2] / 2;
            int i8 = is3[1] + is3[3] / 2;
            if (i7 < i3) {
               i3 = i7;
            }

            if (i7 > i4) {
               i4 = i7;
            }

            if (i8 < i5) {
               i5 = i8;
            }

            if (i8 > i6) {
               i6 = i8;
            }
         }

         if (i6 - i5 > i4 - i3) {
            list.sort(Comparator.comparingInt(is -> is[1] + is[3] / 2));
         } else {
            list.sort(Comparator.comparingInt(is -> is[0] + is[2] / 2));
         }

         DigitTemplate[] ests = templates();
         StringBuilder stringBuilder = new StringBuilder();

         for (int[] is5 : list) {
            boolean[] flags2 = componentMask(is4, s, is5);
            float[] fs = toFeatures(flags2, is5[2], is5[3]);
            int i9 = classifyDigit(fs, ests);
            if (i9 < 0) {
               return new CaptchaResult("", "uncertain");
            }

            stringBuilder.append(i9);
         }

         String text = stringBuilder.toString();
         return text.matches("[0-9]{3,8}")
            ? new CaptchaResult(text, "ok")
            : new CaptchaResult("", "uncertain");
      } else {
         return new CaptchaResult("", "не удалось выделить цифры");
      }
   }

   private static int[] toGray(BufferedImage bufferedImage, int i, int j) {
      BufferedImage bufferedImage2 = new BufferedImage(i, j, 1);
      Graphics2D graphics2D = bufferedImage2.createGraphics();
      graphics2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      graphics2D.setColor(Color.WHITE);
      graphics2D.fillRect(0, 0, i, j);
      graphics2D.drawImage(bufferedImage, 0, 0, i, j, null);
      graphics2D.dispose();
      int[] is = new int[i * j];

      for (int i2 = 0; i2 < j; i2++) {
         for (int i3 = 0; i3 < i; i3++) {
            int i4 = bufferedImage2.getRGB(i3, i2);
            is[i2 * i + i3] = ((i4 >> 16 & 0xFF) * 299 + (i4 >> 8 & 0xFF) * 587 + (i4 & 0xFF) * 114) / 1000;
         }
      }

      return is;
   }

   private static int[] medianFilter(int[] is, int i, int j) {
      int[] is2 = new int[i * j];
      int[] is3 = new int[9];

      for (int i2 = 0; i2 < j; i2++) {
         for (int i3 = 0; i3 < i; i3++) {
            int i4 = 0;

            for (int i5 = -1; i5 <= 1; i5++) {
               int i6 = Math.min(Math.max(i2 + i5, 0), j - 1);

               for (int i7 = -1; i7 <= 1; i7++) {
                  is3[i4++] = is[i6 * i + Math.min(Math.max(i3 + i7, 0), i - 1)];
               }
            }

            Arrays.sort(is3, 0, 9);
            is2[i2 * i + i3] = is3[4];
         }
      }

      return is2;
   }

   private static boolean[] morphClose(boolean[] bls, int i, int j, int k) {
      int i2 = k * k;
      ArrayList list = new ArrayList();

      for (int i3 = -k; i3 <= k; i3++) {
         for (int i4 = -k; i4 <= k; i4++) {
            if (i4 * i4 + i3 * i3 <= i2) {
               list.add(new int[]{i4, i3});
            }
         }
      }

      int[][] is2 = (int[][])list.toArray(int[][]::new);
      boolean[] flags = new boolean[i * j];

      for (int i5 = 0; i5 < j; i5++) {
         for (int i6 = 0; i6 < i; i6++) {
            boolean flag = true;

            for (int[] is : is2) {
               int i7 = i6 + is[0];
               int i8 = i5 + is[1];
               if (i7 < 0 || i7 >= i || i8 < 0 || i8 >= j || !bls[i8 * i + i7]) {
                  flag = false;
                  break;
               }
            }

            flags[i5 * i + i6] = flag;
         }
      }

      boolean[] flags2 = new boolean[i * j];

      for (int i9 = 0; i9 < j; i9++) {
         for (int i10 = 0; i10 < i; i10++) {
            for (int[] is3 : is2) {
               int i11 = i10 + is3[0];
               int i12 = i9 + is3[1];
               if (i11 >= 0 && i11 < i && i12 >= 0 && i12 < j && flags[i12 * i + i11]) {
                  flags2[i9 * i + i10] = true;
                  break;
               }
            }
         }
      }

      return flags2;
   }

   private static List<int[]> connectedComponents(boolean[] bls, int i, int j, int[] is) {
      int[] is2 = new int[i * j + 1];
      int i2 = 1;

      for (int i3 = 0; i3 < j; i3++) {
         for (int i4 = 0; i4 < i; i4++) {
            int i5 = i3 * i + i4;
            if (bls[i5]) {
               int i6 = 0;

               for (int[] is3 : new int[][]{{i4 - 1, i3}, {i4 - 1, i3 - 1}, {i4, i3 - 1}, {i4 + 1, i3 - 1}}) {
                  if (is3[0] >= 0 && is3[0] < i && is3[1] >= 0 && is3[1] < j) {
                     int i7 = is[is3[1] * i + is3[0]];
                     if (i7 > 0) {
                        int i8 = findRoot(is2, i7);
                        if (i6 == 0 || i8 < i6) {
                           i6 = i8;
                        }
                     }
                  }
               }

               if (i6 == 0) {
                  is[i5] = i2;
                  is2[i2] = i2++;
               } else {
                  is[i5] = i6;

                  for (int[] is6 : new int[][]{{i4 - 1, i3}, {i4 - 1, i3 - 1}, {i4, i3 - 1}, {i4 + 1, i3 - 1}}) {
                     if (is6[0] >= 0 && is6[0] < i && is6[1] >= 0 && is6[1] < j) {
                        int i13 = is[is6[1] * i + is6[0]];
                        if (i13 > 0) {
                           union(is2, i6, i13);
                        }
                     }
                  }
               }
            }
         }
      }

      HashMap<Integer, int[]> map = new HashMap<>();

      for (int i9 = 0; i9 < j; i9++) {
         for (int i10 = 0; i10 < i; i10++) {
            int i11 = i9 * i + i10;
            if (is[i11] > 0) {
               int i12 = findRoot(is2, is[i11]);
               is[i11] = i12;
               int[] is5 = map.computeIfAbsent(
                  i12, integer -> new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, 0, i12}
               );
               if (i10 < is5[0]) {
                  is5[0] = i10;
               }

               if (i9 < is5[1]) {
                  is5[1] = i9;
               }

               if (i10 > is5[2]) {
                  is5[2] = i10;
               }

               if (i9 > is5[3]) {
                  is5[3] = i9;
               }

               is5[4]++;
            }
         }
      }

      ArrayList list = new ArrayList();

      for (int[] is4 : map.values()) {
         list.add(new int[]{is4[0], is4[1], is4[2] - is4[0] + 1, is4[3] - is4[1] + 1, is4[4], is4[5]});
      }

      return list;
   }

   private static int findRoot(int[] is, int i) {
      while (is[i] != i) {
         is[i] = is[is[i]];
         i = is[i];
      }

      return i;
   }

   private static void union(int[] is, int i, int j) {
      int i2 = findRoot(is, i);
      int i3 = findRoot(is, j);
      if (i2 != i3) {
         is[Math.max(i2, i3)] = Math.min(i2, i3);
      }
   }

   private static boolean[] componentMask(int[] is, int i, int[] js) {
      int i2 = js[0];
      int i3 = js[1];
      int i4 = js[2];
      int i5 = js[3];
      int i6 = js[5];
      boolean[] flags = new boolean[i4 * i5];

      for (int i7 = 0; i7 < i5; i7++) {
         for (int i8 = 0; i8 < i4; i8++) {
            flags[i7 * i4 + i8] = is[(i3 + i7) * i + i2 + i8] == i6;
         }
      }

      return flags;
   }

   private static float[] toFeatures(boolean[] bls, int i, int j) {
      float f = Math.min(20.0F / i, 28.0F / j);
      int i2 = Math.max(1, Math.round(i * f));
      int i3 = Math.max(1, Math.round(j * f));
      int i4 = (20 - i2) / 2;
      int i5 = (28 - i3) / 2;
      float[] fs = new float[560];

      for (int i6 = 0; i6 < i3; i6++) {
         int i7 = j * i6 / i3;
         int i8 = Math.max(i7 + 1, j * (i6 + 1) / i3);

         for (int i9 = 0; i9 < i2; i9++) {
            int i10 = i * i9 / i2;
            int i11 = Math.max(i10 + 1, i * (i9 + 1) / i2);
            int i12 = 0;
            int i13 = 0;

            for (int i14 = i7; i14 < i8; i14++) {
               for (int i15 = i10; i15 < i11; i15++) {
                  i13++;
                  if (bls[i14 * i + i15]) {
                     i12++;
                  }
               }
            }

            fs[(i5 + i6) * 20 + i4 + i9] = i13 > 0 ? (float)i12 / i13 : 0.0F;
         }
      }

      return fs;
   }

   private static float l2Norm(float[] fs) {
      float f = 0.0F;

      for (float f2 : fs) {
         f += f2 * f2;
      }

      return (float)Math.sqrt(f);
   }

   private static int classifyDigit(float[] fs, DigitTemplate[] args) {
      float f = l2Norm(fs);
      if (f < 1.0E-4F) {
         return -1;
      } else {
         float[] fs2 = new float[10];
         Arrays.fill(fs2, -1.0F);

         for (DigitTemplate est2 : args) {
            float f2 = 0.0F;
            float[] fs3 = est2.esv;

            for (int i = 0; i < 560; i++) {
               f2 += fs[i] * fs3[i];
            }

            float f6 = f2 / (f * est2.esw);
            if (f6 > fs2[est2.esu]) {
               fs2[est2.esu] = f6;
            }
         }

         int i2 = -1;
         float f3 = -1.0F;
         float f4 = -1.0F;

         for (int i3 = 0; i3 < 10; i3++) {
            float f5 = fs2[i3];
            if (f5 > f3) {
               f4 = f3;
               f3 = f5;
               i2 = i3;
            } else if (f5 > f4) {
               f4 = f5;
            }
         }

         return !(f3 < 0.55F) && !(f3 - f4 < 0.04F) ? i2 : -1;
      }
   }

   private static DigitTemplate[] templates() {
      DigitTemplate[] ests = templateCache;
      if (ests != null) {
         return ests;
      } else {
         synchronized (TemplateDigitRecognizer.class) {
            if (templateCache != null) {
               return templateCache;
            } else {
               templateCache = buildTemplates();
               return templateCache;
            }
         }
      }
   }

   private static DigitTemplate[] buildTemplates() {
      String[] texts = new String[]{
         "Arial",
         "Verdana",
         "Tahoma",
         "Segoe UI",
         "Calibri",
         "DejaVu Sans"
      };
      HashSet set = new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
      ArrayList list = new ArrayList();

      for (String text : texts) {
         if (set.contains(text)) {
            list.add(new Font(text, 1, 96));
         }
      }

      list.add(new Font("SansSerif", 1, 96));
      list.add(new Font("Dialog", 1, 96));
      list.add(new Font("Monospaced", 1, 96));
      double[] ds = new double[17];

      for (int i2 = 0; i2 < ds.length; i2++) {
         ds[i2] = Math.toRadians(-80 + i2 * 10);
      }

      ArrayList list2 = new ArrayList(list.size() * 10 * ds.length);

      for (Font font : (Iterable<Font>)(list)) {
         for (int i = 0; i < 10; i++) {
            for (double d : ds) {
               float[] fs = renderGlyph(i, font, d);
               if (fs != null) {
                  float f = l2Norm(fs);
                  if (f > 0.01F) {
                     list2.add(new DigitTemplate((byte)i, fs, f));
                  }
               }
            }
         }
      }

      return (DigitTemplate[])list2.toArray(new DigitTemplate[0]);
   }

   private static float[] renderGlyph(int i, Font font, double d) {
      short s = 320;
      BufferedImage bufferedImage = new BufferedImage(s, s, 10);
      Graphics2D graphics2D = bufferedImage.createGraphics();
      graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      graphics2D.setColor(Color.WHITE);
      graphics2D.fillRect(0, 0, s, s);
      graphics2D.setColor(Color.BLACK);
      graphics2D.setFont(font);
      FontMetrics fontMetrics = graphics2D.getFontMetrics();
      String text = String.valueOf(i);
      int i2 = fontMetrics.stringWidth(text);
      AffineTransform affineTransform = AffineTransform.getRotateInstance(d, s / 2.0, s / 2.0);
      graphics2D.setTransform(affineTransform);
      int i3 = s / 2 + (fontMetrics.getAscent() - fontMetrics.getDescent()) / 2;
      graphics2D.drawString(text, (s - i2) / 2, i3);
      graphics2D.dispose();
      byte[] bs = ((DataBufferByte)bufferedImage.getRaster().getDataBuffer()).getData();
      int i4 = s;
      int i5 = -1;
      int i6 = s;
      int i7 = -1;

      for (int i8 = 0; i8 < s; i8++) {
         int i9 = i8 * s;

         for (int i10 = 0; i10 < s; i10++) {
            if ((bs[i9 + i10] & 255) < 128) {
               if (i10 < i4) {
                  i4 = i10;
               }

               if (i10 > i5) {
                  i5 = i10;
               }

               if (i8 < i6) {
                  i6 = i8;
               }

               if (i8 > i7) {
                  i7 = i8;
               }
            }
         }
      }

      if (i5 < 0) {
         return null;
      } else {
         int i14 = i5 - i4 + 1;
         int i15 = i7 - i6 + 1;
         boolean[] flags = new boolean[i14 * i15];

         for (int i11 = 0; i11 < i15; i11++) {
            int i12 = (i6 + i11) * s + i4;

            for (int i13 = 0; i13 < i14; i13++) {
               flags[i11 * i14 + i13] = (bs[i12 + i13] & 255) < 128;
            }
         }

         return toFeatures(flags, i14, i15);
      }
   }
}
