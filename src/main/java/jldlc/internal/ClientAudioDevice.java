package jldlc.internal;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.system.MemoryUtil;

public final class ClientAudioDevice {
   final long device;
   final long context;
   final int[] sources = new int[8];
   final Map<String, AlSound> voices = new HashMap<>();
   int filesVersion = -1;
   int next;

   private ClientAudioDevice(long l, long m) {
      this.device = l;
      this.context = m;
   }

   static ClientAudioDevice open(String string) {
      long l = 0L;
      if (string != null && !string.isEmpty()) {
         l = ALC10.alcOpenDevice(string);
      }

      if (l == 0L) {
         l = ALC10.alcOpenDevice((ByteBuffer)null);
      }

      if (l == 0L) {
         throw new IllegalStateException("no OpenAL device");
      } else {
         long l2 = ALC10.alcCreateContext(l, (IntBuffer)null);
         if (l2 == 0L) {
            ALC10.alcCloseDevice(l);
            throw new IllegalStateException("no OpenAL context");
         } else if (!EXTThreadLocalContext.alcSetThreadContext(l2)) {
            ALC10.alcDestroyContext(l2);
            ALC10.alcCloseDevice(l);
            throw new UnsupportedOperationException("no thread-local OpenAL context");
         } else {
            ClientAudioDevice vne2 = new ClientAudioDevice(l, l2);
            AL10.alListenerf(4106, 1.0F);

            for (int i = 0; i < 8; i++) {
               int i2 = AL10.alGenSources();
               AL10.alSourcei(i2, 514, 1);
               AL10.alSource3f(i2, 4100, 0.0F, 0.0F, 0.0F);
               AL10.alSourcef(i2, 4129, 0.0F);
               AL10.alSourcef(i2, 4110, 2.0F);
               vne2.sources[i] = i2;
            }

            String text = ALC10.alcGetString(l, 4101);
            System.out
               .println(
                  "client sounds on their own output: "
                     + text
                     + (AL10.alGetError() == 0 ? "" : " (with AL errors)")
               );
            return vne2;
         }
      }
   }

   int playing() {
      int i = 0;

      for (int i2 : this.sources) {
         if (AL10.alGetSourcei(i2, 4112) == 4114) {
            i++;
         }
      }

      return i;
   }

   boolean connected() {
      try {
         return ALC10.alcGetInteger(this.device, 787) != 0;
      } catch (Throwable throwable) {
         return true;
      }
   }

   void play(String string, boolean bl, float f, float g, float h) {
      AlSound vnv2 = this.loadVoice(string, bl);
      int i = this.pickSource();
      AL10.alSourceStop(i);
      AL10.alSourcei(i, 4105, vnv2.buffer());
      AL10.alSourcef(i, 4106, f);
      AL10.alSource3f(i, 4100, g, 0.0F, h);
      AL10.alSourcef(i, 4099, vnv2.pitch());
      AL10.alSourcePlay(i);
   }

   private AlSound loadVoice(String string, boolean bl) {
      if (this.filesVersion != SoundFileStore.version()) {
         this.dropVoices();
         this.filesVersion = SoundFileStore.version();
      }

      String text = string + (bl ? 43 : 45);
      AlSound vnv2 = this.voices.get(text);
      if (vnv2 != null) {
         return vnv2;
      } else {
         PcmAudio vpi2 = null;
         boolean flag = bl;
         if (string.startsWith("cue:")) {
            vpi2 = cueToPcm(SoundCueSynthesizer.cue(string.substring("cue:".length())));
            if (vpi2 == null) {
               throw new IllegalStateException("no sound " + string);
            }
         }

         FontFileRef vpd2 = vpi2 == null ? SoundFileStore.find(string, bl) : null;
         if (vpd2 != null) {
            vpi2 = SoundFileStore.decode(vpd2.file());
            flag = bl || vpd2.own();
         }

         if (vpi2 == null) {
            vpi2 = ToggleSoundLoader.load(ToggleSoundLoader.has(string) ? string : ToggleSoundLoader.NAMES.get(0), bl);
            flag = true;
         }

         if (vpi2 == null) {
            throw new IllegalStateException("no sound " + string);
         } else {
            ShortBuffer shortBuffer = MemoryUtil.memAllocShort(vpi2.data().length);

            int i;
            try {
               shortBuffer.put(vpi2.data()).flip();
               i = AL10.alGenBuffers();
               AL10.alBufferData(i, vpi2.channels() == 2 ? 4355 : 4353, shortBuffer, vpi2.rate());
            } finally {
               MemoryUtil.memFree(shortBuffer);
            }

            vnv2 = new AlSound(i, flag ? 1.0F : 0.8909F);
            this.voices.put(text, vnv2);
            return vnv2;
         }
      }
   }

   private static PcmAudio cueToPcm(float[] fs) {
      if (fs == null) {
         return null;
      } else {
         short[] s = new short[fs.length];

         for (int i = 0; i < fs.length; i++) {
            s[i] = (short)Math.max(-32767, Math.min(32767, Math.round(fs[i] * 32767.0F)));
         }

         return new PcmAudio(s, 1, 44100);
      }
   }

   private void dropVoices() {
      if (!this.voices.isEmpty()) {
         for (int i : this.sources) {
            AL10.alSourceStop(i);
            AL10.alSourcei(i, 4105, 0);
         }

         for (AlSound vnv2 : this.voices.values()) {
            AL10.alDeleteBuffers(vnv2.buffer());
         }

         this.voices.clear();
      }
   }

   private int pickSource() {
      for (int i = 0; i < 8; i++) {
         int i2 = this.sources[(this.next + i) % 8];
         if (AL10.alGetSourcei(i2, 4112) != 4114) {
            this.next = (this.next + i + 1) % 8;
            return i2;
         }
      }

      int i3 = this.sources[this.next];
      this.next = (this.next + 1) % 8;
      return i3;
   }

   void close() {
      try {
         for (int i : this.sources) {
            if (i != 0) {
               AL10.alSourceStop(i);
               AL10.alDeleteSources(i);
            }
         }

         for (AlSound vnv2 : this.voices.values()) {
            AL10.alDeleteBuffers(vnv2.buffer());
         }
      } finally {
         EXTThreadLocalContext.alcSetThreadContext(0L);
         ALC10.alcDestroyContext(this.context);
         ALC10.alcCloseDevice(this.device);
      }
   }
}
