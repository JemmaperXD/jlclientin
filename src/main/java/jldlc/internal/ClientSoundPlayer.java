package jldlc.internal;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

public final class ClientSoundPlayer {
   public static final List<String> BUILT_IN = ToggleSoundLoader.NAMES;
   private static final float vob = 0.8909F;
   private static final int voc = 8;
   private static final int vod = 787;
   private static final BlockingQueue<SoundCueEvent> queue = new ArrayBlockingQueue<>(32);
   private static final SoundCueEvent STOP = new SoundCueEvent("", true, 0.0F, 0L, "", 0.0F, 0.0F);
   private static Thread thread;
   private static volatile boolean disabled;
   private static final String CUE_PREFIX = "cue:";
   private static long lastErrorMillis;
   private static volatile String lastReport = "";

   private ClientSoundPlayer() {
   }

   public static void shutdown() {
      Thread thread;
      synchronized (ClientSoundPlayer.class) {
         thread = ClientSoundPlayer.thread;
         disabled = true;
      }

      if (thread != null) {
         queue.clear();
         queue.offer(STOP);
         thread.interrupt();

         try {
            thread.join(1000L);
         } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
         }
      }
   }

   public static void play(String string, boolean bl, float f) {
      enqueue(string, bl, f, 0.0F, 0.0F);
   }

   public static void cue(String string, float f, float g, float h) {
      enqueue("cue:" + string, true, f, g, h);
   }

   public static void menu(String string, boolean bl, float f) {
      enqueue(string, bl, f, 0.0F, 0.0F);
   }

   private static void enqueue(String string, boolean bl, float f, float g, float h) {
      if (!disabled && !(f <= 0.001F) && string != null) {
         ensureThread();
         long l = 0L;
         String text = "";

         try {
            l = ALC10.alcGetCurrentContext();
            Minecraft client = Minecraft.getInstance();
            if (client.options != null) {
               text = (String)client.options.soundDevice().get();
            }
         } catch (Throwable throwable) {
         }

         queue.offer(new SoundCueEvent(string, bl, Math.min(2.0F, f), l, text == null ? "" : text, g, h));
      }
   }

   private static synchronized void ensureThread() {
      if (thread == null && !disabled && !Lifecycle.isStopping()) {
         thread = Lifecycle.newThread("jldlc sounds", ClientSoundPlayer::runLoop);
         thread.start();
      }
   }

   private static void runLoop() {
      ClientAudioDevice vne2 = null;
      long l = 0L;
      String text = null;

      while (true) {
         SoundCueEvent vnl2;
         try {
            vnl2 = queue.poll(2L, TimeUnit.SECONDS);
         } catch (InterruptedException interruptedException) {
            break;
         }

         if (vnl2 == STOP) {
            break;
         }

         try {
            if (vnl2 == null) {
               if (vne2 != null && !vne2.connected()) {
                  vne2.close();
                  vne2 = null;
               }
            } else {
               boolean flag = l != 0L && vnl2.gameContext() != 0L && vnl2.gameContext() != l;
               if (vne2 != null && (flag || !vnl2.device().equals(text) || !vne2.connected())) {
                  vne2.close();
                  vne2 = null;
               }

               if (vnl2.gameContext() != 0L) {
                  l = vnl2.gameContext();
               }

               if (vne2 == null) {
                  text = vnl2.device();
                  vne2 = ClientAudioDevice.open(text);
               }

               vne2.play(vnl2.sound(), vnl2.on(), vnl2.gain(), vnl2.x(), vnl2.z());
               lastReport = vnl2.sound()
                  + (vnl2.on() ? " on" : " off")
                  + " playing="
                  + vne2.playing()
                  + " listener="
                  + AL10.alGetListenerf(4106)
                  + " gain="
                  + vnl2.gain();
            }
         } catch (Throwable throwable3) {
            if (vne2 != null) {
               try {
                  vne2.close();
               } catch (Throwable throwable2) {
               }

               vne2 = null;
            }

            if (throwable3 instanceof LinkageError || throwable3 instanceof NullPointerException || throwable3 instanceof UnsupportedOperationException) {
               disabled = true;
               System.out.println("client sounds unavailable: " + throwable3);
               break;
            }

            long l2 = System.currentTimeMillis();
            if (l2 - lastErrorMillis > 30000L) {
               lastErrorMillis = l2;
               System.out.println("client sound failed: " + throwable3);
            }
         }
      }

      if (vne2 != null) {
         try {
            vne2.close();
         } catch (Throwable throwable) {
         }
      }
   }

   public static String report() {
      return lastReport;
   }
}
