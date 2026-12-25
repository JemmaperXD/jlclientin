package jldlc.internal;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Random;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import net.minecraft.client.Minecraft;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class WeatherSoundEngine {
   private static final String SOUND_DIR = "/jldlc/sounds/weather/";
   private static final String MONO_SUFFIX = "#mono";
   private static final String[] NEAR_THUNDER = new String[]{
      "thunder_near_1",
      "thunder_near_2",
      "thunder_near_3",
      "thunder_near_4"
   };
   private static final String[] MID_THUNDER = new String[]{
      "thunder_mid_1", "thunder_mid_2", "thunder_near_4"
   };
   private static final String[] FAR_THUNDER = new String[]{
      "thunder_far_1",
      "thunder_far_2",
      "thunder_far_3",
      "thunder_mid_2"
   };
   private static final String[] ECHO_THUNDER = new String[]{
      "thunder_far_1",
      "thunder_far_2",
      "thunder_mid_2",
      "thunder_mid_1"
   };
   public static final float[][] QUAD_DIRECTIONS = new float[][]{{0.7071F, 0.7071F}, {-0.7071F, 0.7071F}, {-0.7071F, -0.7071F}, {0.7071F, -0.7071F}};
   private static final int vta = 4;
   private static final int vtb = 6;
   private static final int vtc = 787;
   private static final BlockingQueue<WeatherSoundCue> thunderQueue = new ArrayBlockingQueue<>(16);
   public static final Random random = new Random();
   private static volatile float heavyRain;
   private static volatile float lightRain;
   private static volatile float muffle;
   private static volatile float[] aroundGains = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   private static volatile float listenerSin;
   private static volatile float listenerCos = 1.0F;
   private static volatile long rainStamp;
   private static volatile String soundDevice = "";
   private static volatile boolean directionalAudio;
   private static volatile boolean stopping;
   private static volatile boolean disabled;
   private static volatile String status = "idle";
   private static Thread thread;

   private WeatherSoundEngine() {
   }

   public static void listener(float f) {
      double d = Math.toRadians(f);
      listenerSin = (float)(-Math.sin(d));
      listenerCos = (float)Math.cos(d);
   }

   public static void rain(float f, float g, float h, float[] fs) {
      if (!disabled) {
         heavyRain = f;
         lightRain = g;
         muffle = h;
         if (fs != null && fs.length >= 4) {
            aroundGains = (float[])fs.clone();
         }

         rainStamp = System.nanoTime();

         try {
            Minecraft client = Minecraft.getInstance();
            if (client.options != null) {
               String text = (String)client.options.soundDevice().get();
               soundDevice = text == null ? "" : text;
               directionalAudio = Boolean.TRUE.equals(client.options.directionalAudio().get());
            }
         } catch (Throwable throwable) {
         }

         if (f > 0.001F || g > 0.001F) {
            ensureThread();
         }
      }
   }

   public static void thunder(float f, boolean bl, float g, float h, float i) {
      if (!disabled && !(i <= 0.001F)) {
         String[] texts = f < 650.0F ? NEAR_THUNDER : (f < 1400.0F ? MID_THUNDER : FAR_THUNDER);
         if (!bl && texts == NEAR_THUNDER) {
            texts = MID_THUNDER;
         }

         String text = texts[random.nextInt(texts.length)];
         float f2 = i * Math.max(0.28F, Math.min(1.0F, 1.25F - f / 3600.0F));
         float f3 = 0.92F + 0.12F * random.nextFloat() - Math.min(0.08F, f / 40000.0F);
         float f4 = Math.max(0.12F, Math.min(1.0F, 1.15F - f / 2600.0F));
         float f5 = smoothstep(300.0F, 3000.0F, f);
         float f6 = 0.35F + 0.45F * f5;
         long l = System.nanoTime();
         ensureThread();
         thunderQueue.offer(new WeatherSoundCue(text, f2 * (1.0F - 0.25F * f5), g, h, f3, f4, f6, l));
         if (f < 2200.0F) {
            double d = (random.nextBoolean() ? 1.0 : -1.0) * (0.35 + 0.45 * random.nextDouble());
            double d2 = Math.atan2(h, g) + d;
            String text2 = ECHO_THUNDER[random.nextInt(ECHO_THUNDER.length)];
            long l2 = (long)((0.3 + 0.25 * f5 + 0.6 * random.nextDouble()) * 1.0E9);
            thunderQueue.offer(
               new WeatherSoundCue(
                  text2,
                  f2 * (bl ? 0.55F : 0.42F),
                  (float)Math.cos(d2),
                  (float)Math.sin(d2),
                  f3 * (0.8F + 0.06F * random.nextFloat()),
                  f4 * 0.4F,
                  Math.min(1.0F, f6 + 0.25F),
                  l + l2
               )
            );
         }
      }
   }

   public static String report() {
      return status;
   }

   public static void shutdown() {
      Thread thread;
      synchronized (WeatherSoundEngine.class) {
         thread = WeatherSoundEngine.thread;
         stopping = true;
         disabled = true;
      }

      if (thread != null) {
         thread.interrupt();
         try {
            thread.join(1000L);
         } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
         }
      }
   }

   private static float smoothstep(float f, float g, float h) {
      float f2 = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
      return f2 * f2 * (3.0F - 2.0F * f2);
   }

   private static synchronized void ensureThread() {
      if (thread == null && !stopping && !Lifecycle.isStopping()) {
         thread = Lifecycle.newThread("jldlc weather sounds", WeatherSoundEngine::runLoop);
         thread.start();
      }
   }

   private static void runLoop() {
      WeatherAudioEngine vsj2 = null;
      String text = null;
      boolean flag = false;
      long l = System.nanoTime();
      long l2 = l;

      while (!stopping) {
         try {
            Thread.sleep(20L);
         } catch (InterruptedException interruptedException2) {
            break;
         }

         long l3 = System.nanoTime();
         float f = Math.min(0.2F, (float)(l3 - l) / 1.0E9F);
         l = l3;
         boolean flag2 = l3 - rainStamp > 400000000L;
         float f2 = flag2 ? 0.0F : heavyRain;
         float f3 = flag2 ? 0.0F : lightRain;

         try {
            if (vsj2 != null && (!vsj2.connected() || !soundDevice.equals(text) || directionalAudio != flag)) {
               vsj2.close();
               vsj2 = null;
            }

            if (vsj2 == null) {
               if (f2 <= 0.001F && f3 <= 0.001F && thunderQueue.isEmpty()) {
                  continue;
               }

               text = soundDevice;
               flag = directionalAudio;
               vsj2 = WeatherAudioEngine.open(text, flag);
            }

            vsj2.update(f, f2, f3, flag2 ? 0.0F : muffle, aroundGains, listenerSin, listenerCos);

            WeatherSoundCue vrs2;
            while ((vrs2 = thunderQueue.poll()) != null) {
               vsj2.pending.add(vrs2);
            }

            vsj2.fire(l3);
            status = vsj2.describe();
            if (!(f2 > 0.001F) && !(f3 > 0.001F) && !vsj2.busy()) {
               if (l3 - l2 > 20000000000L) {
                  vsj2.close();
                  vsj2 = null;
               }
            } else {
               l2 = l3;
            }
         } catch (Throwable throwable3) {
            if (vsj2 != null) {
               try {
                  vsj2.close();
               } catch (Throwable throwable2) {
               }

               vsj2 = null;
            }

            if (throwable3 instanceof LinkageError || throwable3 instanceof NullPointerException || throwable3 instanceof UnsupportedOperationException) {
               disabled = true;
               System.out.println("weather sounds unavailable: " + throwable3);
               break;
            }

            System.out.println("weather sound failed: " + throwable3);

            try {
               Thread.sleep(3000L);
            } catch (InterruptedException interruptedException) {
               break;
            }
         }
      }

      if (vsj2 != null) {
         try {
            vsj2.close();
         } catch (Throwable throwable) {
         }
      }

      synchronized (WeatherSoundEngine.class) {
         thread = null;
      }
   }

   public static PcmAudioBuffer loadOgg(String string) {
      try (InputStream inputStream = ModResourceOpener.open("/jldlc/sounds/weather/" + string + ".ogg")) {
         if (inputStream == null) {
            return null;
         } else {
            byte[] bs = inputStream.readAllBytes();
            ByteBuffer byteBuffer = MemoryUtil.memAlloc(bs.length);

            try {
               MemoryStack memoryStack = MemoryStack.stackPush();

               Object obj2;
               label314: {
                  PcmAudioBuffer vsd2;
                  label315: {
                     Object obj;
                     try {
                        byteBuffer.put(bs).flip();
                        IntBuffer intBuffer = memoryStack.mallocInt(1);
                        long l = STBVorbis.stb_vorbis_open_memory(byteBuffer, intBuffer, null);
                        if (l == 0L) {
                           obj2 = null;
                           break label314;
                        }

                        try {
                           STBVorbisInfo sTBVorbisInfo = STBVorbisInfo.malloc(memoryStack);
                           STBVorbis.stb_vorbis_get_info(l, sTBVorbisInfo);
                           int i = sTBVorbisInfo.channels();
                           int i2 = STBVorbis.stb_vorbis_stream_length_in_samples(l);
                           if (i >= 1 && i <= 2 && i2 > 0) {
                              ShortBuffer shortBuffer = MemoryUtil.memAllocShort(i2 * i);
                              int i3 = STBVorbis.stb_vorbis_get_samples_short_interleaved(l, i, shortBuffer);
                              shortBuffer.limit(Math.max(0, i3) * i);
                              vsd2 = new PcmAudioBuffer(shortBuffer, i, sTBVorbisInfo.sample_rate());
                              break label315;
                           }

                           obj = null;
                        } finally {
                           STBVorbis.stb_vorbis_close(l);
                        }
                     } catch (Throwable throwable2) {
                        if (memoryStack != null) {
                           try {
                              memoryStack.close();
                           } catch (Throwable throwable) {
                              throwable2.addSuppressed(throwable);
                           }
                        }

                        throw throwable2;
                     }

                     if (memoryStack != null) {
                        memoryStack.close();
                     }

                     return (PcmAudioBuffer)obj;
                  }

                  if (memoryStack != null) {
                     memoryStack.close();
                  }

                  return vsd2;
               }

               if (memoryStack != null) {
                  memoryStack.close();
               }

               return (PcmAudioBuffer)obj2;
            } finally {
               MemoryUtil.memFree(byteBuffer);
            }
         }
      } catch (Exception exception) {
         System.out.println("can't load weather sound " + string + ": " + exception);
         return null;
      }
   }

   public static PcmAudioBuffer toMono(PcmAudioBuffer arg) {
      if (arg.channels() == 1) {
         return arg;
      } else {
         ShortBuffer shortBuffer = arg.data();
         int i = shortBuffer.remaining() / 2;
         ShortBuffer shortBuffer2 = MemoryUtil.memAllocShort(i);

         for (int i2 = 0; i2 < i; i2++) {
            shortBuffer2.put(i2, (short)((shortBuffer.get(i2 * 2) + shortBuffer.get(i2 * 2 + 1)) / 2));
         }

         MemoryUtil.memFree(shortBuffer);
         return new PcmAudioBuffer(shortBuffer2, 1, arg.rate());
      }
   }
}
