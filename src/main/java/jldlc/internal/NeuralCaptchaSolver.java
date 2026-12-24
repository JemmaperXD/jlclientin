package jldlc.internal;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public final class NeuralCaptchaSolver {
   private static final int erq = 10;
   private static final double err = 0.35;
   private static final int ers = 5;
   private static final int ert = 22;
   private static final int eru = 15527144;
   private static final double LOG2 = Math.log(2.0);
   private static final String RESOURCE_ROOT = "jldlc";
   private static final String MODEL_PATH = "captcha/digits.onnx";
   private static final Object modelLock = new Object();
   private static volatile CaptchaDigitNet cachedModel;
   private static final ThreadPoolExecutor executor = createExecutor();

   private NeuralCaptchaSolver() {
   }

   private static ThreadPoolExecutor createExecutor() {
      int i = Math.max(1, Math.min(6, Runtime.getRuntime().availableProcessors() - 1));
      ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(i, i, 20L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), runnable -> {
         Thread var1x = Executors.defaultThreadFactory().newThread(runnable);
         var1x.setDaemon(true);
         return var1x;
      });
      threadPoolExecutor.allowCoreThreadTimeOut(true);
      return threadPoolExecutor;
   }

   public static void preload() {
      try {
         CaptchaDigitNet eqc2 = getModel();
         eqc2.logits(new float[3 * eqc2.inputH * eqc2.inputW]);
      } catch (InterruptedException | RuntimeException | CaptchaException erh2) {
      }
   }

   public static CaptchaSolution solve(BufferedImage bufferedImage) throws CaptchaException {
      CaptchaDigitNet eqc2 = getModel();

      try {
         CaptchaOcrResult erk2 = read(bufferedImage, eqc2);
         return !erk2.code().isEmpty() && erk2.strength() >= 0.35
            ? new CaptchaSolution(erk2.code(), "ok")
            : new CaptchaSolution("", "uncertain");
      } catch (IllegalArgumentException illegalArgumentException) {
         return new CaptchaSolution("", illegalArgumentException.getMessage());
      } catch (InterruptedException interruptedException) {
         Thread.currentThread().interrupt();
         return new CaptchaSolution("", "interrupted");
      } catch (ExecutionException | RuntimeException runtimeException) {
         Object obj = runtimeException instanceof ExecutionException && runtimeException.getCause() != null ? runtimeException.getCause() : runtimeException;
         return new CaptchaSolution("", "OCR error: " + obj);
      }
   }

   static CaptchaOcrResult read(BufferedImage bufferedImage, CaptchaDigitNet arg) throws InterruptedException, ExecutionException {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      if (i <= 4096 && i2 <= 4096 && Math.min(i, i2) >= 16) {
         List list = views(flatten(bufferedImage));
         ArrayList<java.util.concurrent.Callable<float[][]>> list2 = new ArrayList<>(list.size());

         for (RgbImage eqw2 : (Iterable<RgbImage>)(list)) {
            list2.add(() -> logSoftmax(arg.logits(tensor(resize(eqw2, arg.inputW, arg.inputH)))));
         }

         ArrayList<float[][]> list3 = new ArrayList<>(list.size());

         for (Future<float[][]> future : executor.invokeAll(list2)) {
            list3.add((float[][])future.get());
         }

         return vote(list3);
      } else {
         throw new IllegalArgumentException("Unsupported image size");
      }
   }

   static CaptchaOcrResult vote(List<float[][]> list) {
      LinkedHashSet linkedHashSet = new LinkedHashSet();

      for (float[][] fs : list) {
         String text = greedyDecode(fs);
         if (text.length() >= 3 && text.length() <= 8) {
            linkedHashSet.add(text);
         }
      }

      if (linkedHashSet.isEmpty()) {
         return new CaptchaOcrResult("", 0.0);
      } else {
         LinkedHashMap<String, double[]> map = new LinkedHashMap<>();

         for (String text3 : (Iterable<String>)(linkedHashSet)) {
            double d = 0.0;
            double d2 = 0.0;

            for (float[][] fs2 : list) {
               double d3 = ctcLogLikelihood(fs2, text3);
               d += d3;
               d2 += Math.exp(d3);
            }

            if (text3.length() != 5) {
               d -= 2.0;
            }

            map.put(text3, new double[]{d, d2 / list.size()});
         }

         String text2 = null;
         double d4 = Double.NEGATIVE_INFINITY;

         for (Map.Entry<String, double[]> entry : map.entrySet()) {
            if (((double[])entry.getValue())[0] > d4) {
               d4 = ((double[])entry.getValue())[0];
               text2 = (String)entry.getKey();
            }
         }

         double d5 = 0.0;

         for (double[] ds : map.values()) {
            d5 += Math.exp(ds[0] - d4);
         }

         double d6 = Math.exp(((double[])map.get(text2))[0] - d4) / d5;
         double d7 = ((double[])map.get(text2))[1];
         return new CaptchaOcrResult(text2, d6 * Math.min(1.0, d7 * 2.5));
      }
   }

   private static String greedyDecode(float[][] fs) {
      StringBuilder stringBuilder = new StringBuilder();
      int i = 10;

      for (float[] fs2 : fs) {
         int i2 = 0;

         for (int i3 = 1; i3 < fs2.length; i3++) {
            if (fs2[i3] > fs2[i2]) {
               i2 = i3;
            }
         }

         if (i2 != 10 && i2 != i) {
            stringBuilder.append((char)(48 + i2));
         }

         i = i2;
      }

      return stringBuilder.toString();
   }

   private static double ctcLogLikelihood(float[][] fs, String string) {
      int i = string.length() * 2 + 1;
      int[] is = new int[i];
      is[0] = 10;

      for (int i2 = 0; i2 < string.length(); i2++) {
         is[2 * i2 + 1] = string.charAt(i2) - '0';
         is[2 * i2 + 2] = 10;
      }

      double d2 = -1.0E30;
      double[] ds = new double[i];
      double[] ds2 = new double[i];
      Arrays.fill(ds, d2);
      ds[0] = fs[0][is[0]];
      ds[1] = fs[0][is[1]];

      for (int i3 = 1; i3 < fs.length; i3++) {
         for (int i4 = 0; i4 < i; i4++) {
            double d = ds[i4];
            if (i4 >= 1) {
               d = logSumExp(d, ds[i4 - 1]);
            }

            if (i4 >= 2 && is[i4] != 10 && is[i4] != is[i4 - 2]) {
               d = logSumExp(d, ds[i4 - 2]);
            }

            ds2[i4] = d + fs[i3][is[i4]];
         }

         double[] ds3 = ds;
         ds = ds2;
         ds2 = ds3;
      }

      return logSumExp(ds[i - 1], ds[i - 2]);
   }

   private static double logSumExp(double d, double e) {
      if (d == e) {
         return d + LOG2;
      } else {
         double d2 = d - e;
         return d2 > 0.0 ? d + Math.log1p(Math.exp(-d2)) : e + Math.log1p(Math.exp(d2));
      }
   }

   private static float[][] logSoftmax(float[][] fs) {
      float[][] fs2 = new float[fs.length][];

      for (int i = 0; i < fs.length; i++) {
         float[] fs3 = fs[i];
         float f = Float.NEGATIVE_INFINITY;

         for (float f2 : fs3) {
            f = Math.max(f, f2);
         }

         double d = 0.0;

         for (float f3 : fs3) {
            d += Math.exp(f3 - f);
         }

         double d2 = Math.log(d);
         float[] fs4 = new float[fs3.length];

         for (int i2 = 0; i2 < fs3.length; i2++) {
            fs4[i2] = (float)(fs3[i2] - f - d2);
         }

         fs2[i] = fs4;
      }

      return fs2;
   }

   static RgbImage flatten(BufferedImage bufferedImage) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);

      for (int i3 = 0; i3 < is.length; i3++) {
         int i4 = is[i3];
         int i5 = i4 >>> 24;
         if (i5 == 0) {
            is[i3] = 16777215;
         } else {
            int i6 = i5 * 128;
            int i7 = 32640 - i6;
            is[i3] = compositeChannel(i4 >> 16 & 0xFF, i6, i7) << 16 | compositeChannel(i4 >> 8 & 0xFF, i6, i7) << 8 | compositeChannel(i4 & 0xFF, i6, i7);
         }
      }

      return new RgbImage(is, i, i2);
   }

   private static int compositeChannel(int i, int j, int k) {
      int i2 = i * j + 255 * k + 16384;
      return (i2 >> 8) + i2 >> 8 >> 7;
   }

   static List<RgbImage> views(RgbImage arg) {
      int i = arg.w();
      int i2 = arg.h();
      ArrayList list = new ArrayList(6);
      list.add(arg);

      for (double d : new double[]{0.04, 0.08}) {
         int i3 = (int)(i * d);
         int i4 = (int)(i2 * d);
         list.add(crop(arg, i3, i4, i - i3, i2 - i4));
      }

      for (double d2 : new double[]{0.07, 0.12}) {
         int i9 = (int)(i * d2);
         int i10 = (int)(i2 * d2);
         int i5 = i + 2 * i9;
         int i6 = i2 + 2 * i10;
         int[] is = new int[i5 * i6];
         Arrays.fill(is, 15527144);

         for (int i7 = 0; i7 < i2; i7++) {
            System.arraycopy(arg.px(), i7 * i, is, (i7 + i10) * i5 + i9, i);
         }

         list.add(new RgbImage(is, i5, i6));
      }

      int i8 = (int)(i2 * 0.06);
      list.add(crop(arg, 0, i8, i, i2 - i8));
      return list;
   }

   private static RgbImage crop(RgbImage arg, int i, int j, int k, int l) {
      int i2 = k - i;
      int i3 = l - j;
      int[] is = new int[i2 * i3];

      for (int i4 = 0; i4 < i3; i4++) {
         System.arraycopy(arg.px(), (i4 + j) * arg.w() + i, is, i4 * i2, i2);
      }

      return new RgbImage(is, i2, i3);
   }

   static RgbImage resize(RgbImage arg, int i, int j) {
      RgbImage eqw2 = arg;
      if (i != arg.w()) {
         eqw2 = resampleAxis(arg, i, true);
      }

      if (j != eqw2.h()) {
         eqw2 = resampleAxis(eqw2, j, false);
      }

      return eqw2;
   }

   private static RgbImage resampleAxis(RgbImage arg, int i, boolean bl) {
      int i2 = bl ? arg.w() : arg.h();
      double d = (double)i2 / i;
      double d2 = Math.max(1.0, d);
      double d3 = d2;
      int i3 = (int)Math.ceil(d2) * 2 + 1;
      int[] is = new int[i * 2];
      int[] is2 = new int[i * i3];
      double[] ds = new double[i3];

      for (int i4 = 0; i4 < i; i4++) {
         double d4 = (i4 + 0.5) * d;
         double d5 = 1.0 / d2;
         int i6 = (int)(d4 - d3 + 0.5);
         if (i6 < 0) {
            i6 = 0;
         }

         int i7 = (int)(d4 + d3 + 0.5);
         if (i7 > i2) {
            i7 = i2;
         }

         i7 -= i6;
         double d6 = 0.0;

         for (int i9 = 0; i9 < i7; i9++) {
            double d7 = Math.abs((i9 + i6 - d4 + 0.5) * d5);
            ds[i9] = d7 < 1.0 ? 1.0 - d7 : 0.0;
            d6 += ds[i9];
         }

         for (int i22 = 0; i22 < i7; i22++) {
            double d8 = d6 != 0.0 ? ds[i22] / d6 : ds[i22];
            is2[i4 * i3 + i22] = d8 < 0.0 ? (int)(-0.5 + d8 * 4194304.0) : (int)(0.5 + d8 * 4194304.0);
         }

         is[i4 * 2] = i6;
         is[i4 * 2 + 1] = i7;
      }

      int i17 = bl ? i : arg.w();
      int i18 = bl ? arg.h() : i;
      int[] is3 = new int[i17 * i18];
      int[] is4 = arg.px();
      int i5 = bl ? 1 : arg.w();
      int i19 = bl ? i18 : i17;

      for (int i20 = 0; i20 < i19; i20++) {
         for (int i21 = 0; i21 < i; i21++) {
            int i8 = is[i21 * 2];
            int i23 = is[i21 * 2 + 1];
            int i24 = i21 * i3;
            int i10 = bl ? i20 * arg.w() + i8 : i8 * arg.w() + i20;
            int i11 = 2097152;
            int i12 = i11;
            int i13 = i11;

            for (int i14 = 0; i14 < i23; i14++) {
               int i15 = is4[i10 + i14 * i5];
               int i16 = is2[i24 + i14];
               i11 += (i15 >> 16 & 0xFF) * i16;
               i12 += (i15 >> 8 & 0xFF) * i16;
               i13 += (i15 & 0xFF) * i16;
            }

            int i25 = bl ? i20 * i17 + i21 : i21 * i17 + i20;
            is3[i25] = clampChannel(i11) << 16 | clampChannel(i12) << 8 | clampChannel(i13);
         }
      }

      return new RgbImage(is3, i17, i18);
   }

   private static int clampChannel(int i) {
      int i2 = i >> 22;
      return i2 < 0 ? 0 : Math.min(i2, 255);
   }

   static float[] tensor(RgbImage arg) {
      int i = arg.w() * arg.h();
      float[] fs = new float[3 * i];
      int[] is = arg.px();

      for (int i2 = 0; i2 < i; i2++) {
         int i3 = is[i2];
         fs[i2] = (i3 >> 16 & 0xFF) / 127.5F - 1.0F;
         fs[i + i2] = (i3 >> 8 & 0xFF) / 127.5F - 1.0F;
         fs[2 * i + i2] = (i3 & 0xFF) / 127.5F - 1.0F;
      }

      return fs;
   }

   private static CaptchaDigitNet getModel() throws CaptchaException {
      CaptchaDigitNet eqc2 = cachedModel;
      if (eqc2 != null) {
         return eqc2;
      } else {
         synchronized (modelLock) {
            if (cachedModel != null) {
               return cachedModel;
            } else {
               byte[] bs = readResourceBytes(MODEL_PATH);
               if (bs == null) {
                  throw new CaptchaException("модель капчи отсутствует в сборке");
               } else {
                  try {
                     cachedModel = CaptchaDigitNet.parse(bs);
                  } catch (RuntimeException runtimeException) {
                     throw new CaptchaException("модель капчи не читается: " + runtimeException.getMessage());
                  }

                  return cachedModel;
               }
            }
         }
      }
   }

   private static byte[] readResourceBytes(String string) {
      try {
         byte[] bs;
         try (InputStream inputStream = ModResourceOpener.open("/" + RESOURCE_ROOT + "/" + string)) {
            if (inputStream == null) {
               return null;
            }

            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            inputStream.transferTo(byteArrayOutputStream);
            bs = byteArrayOutputStream.toByteArray();
         }

         return bs;
      } catch (IOException iOException) {
         return null;
      }
   }
}
