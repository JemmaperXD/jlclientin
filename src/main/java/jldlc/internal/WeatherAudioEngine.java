package jldlc.internal;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class WeatherAudioEngine {
   final long device;
   final long context;
   final boolean efx;
   final boolean hrtf;
   final Map<String, Integer> buffers = new HashMap<>();
   final Map<String, Float> lengths = new HashMap<>();
   final Map<Integer, Float> lengthOf = new HashMap<>();
   final List<WeatherSoundCue> pending = new ArrayList<>();
   final int sends;
   int bedHeavy;
   int bedLight;
   int low;
   final int[] ringHeavy = new int[4];
   final int[] ringLight = new int[4];
   final int[] thunder = new int[6];
   final float[] around = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   int filter;
   int nearEffect;
   int farEffect;
   int nearSlot;
   int farSlot;
   boolean eax;
   int nextThunder;
   float heavy;
   float light;
   float muffle;
   float clock;

   private WeatherAudioEngine(long l, long m, boolean bl, int i, boolean bl2) {
      this.device = l;
      this.context = m;
      this.efx = bl;
      this.sends = i;
      this.hrtf = bl2;
   }

   static WeatherAudioEngine open(String string, boolean bl) {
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
         boolean flag = false;
         boolean flag2 = false;

         try {
            flag = ALC10.alcIsExtensionPresent(l, "ALC_EXT_EFX");
            flag2 = ALC10.alcIsExtensionPresent(l, "ALC_SOFT_HRTF");
         } catch (Throwable throwable6) {
         }

         MemoryStack memoryStack = MemoryStack.stackPush();

         long l2;
         try {
            IntBuffer intBuffer = memoryStack.mallocInt(5);
            if (flag) {
               intBuffer.put(131075).put(2);
            }

            if (flag2) {
               intBuffer.put(6546).put(bl ? 1 : 0);
            }

            intBuffer.put(0).flip();
            l2 = ALC10.alcCreateContext(l, intBuffer);
         } catch (Throwable throwable7) {
            if (memoryStack != null) {
               try {
                  memoryStack.close();
               } catch (Throwable throwable2) {
                  throwable7.addSuppressed(throwable2);
               }
            }

            throw throwable7;
         }

         if (memoryStack != null) {
            memoryStack.close();
         }

         if (l2 == 0L) {
            ALC10.alcCloseDevice(l);
            throw new IllegalStateException("no OpenAL context");
         } else if (!EXTThreadLocalContext.alcSetThreadContext(l2)) {
            ALC10.alcDestroyContext(l2);
            ALC10.alcCloseDevice(l);
            throw new UnsupportedOperationException("no thread-local OpenAL context");
         } else {
            int i = 0;
            if (flag) {
               try {
                  i = ALC10.alcGetInteger(l, 131075);
               } catch (Throwable throwable5) {
               }
            }

            boolean flag3 = false;
            if (flag2) {
               try {
                  flag3 = ALC10.alcGetInteger(l, 6546) == 1;
               } catch (Throwable throwable4) {
               }
            }

            WeatherAudioEngine vsj2 = new WeatherAudioEngine(l, l2, flag, i, flag3);

            try {
               vsj2.initSources();
               return vsj2;
            } catch (Throwable throwable3) {
               try {
                  vsj2.close();
               } catch (Throwable throwable) {
               }

               throw throwable3;
            }
         }
      }
   }

   private void initSources() {
      AL10.alListenerf(4106, 1.0F);
      AL10.alListener3f(4100, 0.0F, 0.0F, 0.0F);
      this.bedHeavy = this.loop("rain_heavy", true);
      this.bedLight = this.loop("rain_light", true);
      this.low = this.loop("rain_heavy", true);
      AL10.alSourcef(this.low, 4099, 0.62F);

      for (int i = 0; i < 4; i++) {
         this.ringHeavy[i] = this.loop("rain_heavy#mono", false);
         this.ringLight[i] = this.loop("rain_light#mono", false);

         for (int i2 : new int[]{this.ringHeavy[i], this.ringLight[i]}) {
            AL10.alSource3f(i2, 4100, WeatherSoundEngine.QUAD_DIRECTIONS[i][0] * 2.0F, 0.6F, WeatherSoundEngine.QUAD_DIRECTIONS[i][1] * 2.0F);
         }
      }

      if (this.efx) {
         try {
            this.filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(this.filter, 32769, 1);
         } catch (Throwable throwable2) {
            System.out.println("weather sounds without filters: " + throwable2);
            this.filter = 0;
         }

         if (this.filter != 0 && this.sends > 0) {
            try {
               this.initReverb();
            } catch (Throwable throwable) {
               System.out.println("weather sounds without reverb: " + throwable);
               this.nearSlot = 0;
               this.farSlot = 0;
            }
         }
      }

      for (int i3 = 0; i3 < 6; i3++) {
         int i4 = AL10.alGenSources();
         AL10.alSourcei(i4, 514, 0);
         AL10.alSourcef(i4, 4129, 0.0F);
         AL10.alSourcef(i4, 4110, 2.0F);
         this.thunder[i3] = i4;
      }
   }

   private void initReverb() {
      this.farEffect = EXTEfx.alGenEffects();
      this.nearEffect = EXTEfx.alGenEffects();
      AL10.alGetError();
      EXTEfx.alEffecti(this.farEffect, 32769, 32768);
      this.eax = AL10.alGetError() == 0;
      int i = this.eax ? '耀' : 1;
      EXTEfx.alEffecti(this.farEffect, 32769, i);
      EXTEfx.alEffecti(this.nearEffect, 32769, i);
      this.setReverbParams(this.farEffect, 1.0F, 0.6F, 0.5F, 0.2F, 1.0F, 5.5F, 0.35F, 0.25F, 0.22F, 1.2F, 0.09F, 0.25F, 0.35F);
      this.setReverbParams(this.nearEffect, 0.8F, 0.9F, 0.32F, 0.5F, 1.0F, 1.6F, 0.6F, 0.35F, 0.02F, 0.9F, 0.03F, 0.1F, 0.0F);
      if (AL10.alGetError() != 0) {
         throw new IllegalStateException("reverb parameters rejected");
      } else {
         this.farSlot = EXTEfx.alGenAuxiliaryEffectSlots();
         EXTEfx.alAuxiliaryEffectSloti(this.farSlot, 1, this.farEffect);
         this.nearSlot = EXTEfx.alGenAuxiliaryEffectSlots();
         EXTEfx.alAuxiliaryEffectSloti(this.nearSlot, 1, this.nearEffect);
      }
   }

   private void setReverbParams(int i, float f, float g, float h, float j, float k, float l, float m, float n, float o, float p, float q, float r, float s) {
      if (this.eax) {
         EXTEfx.alEffectf(i, 1, f);
         EXTEfx.alEffectf(i, 2, g);
         EXTEfx.alEffectf(i, 3, h);
         EXTEfx.alEffectf(i, 4, j);
         EXTEfx.alEffectf(i, 5, k);
         EXTEfx.alEffectf(i, 6, l);
         EXTEfx.alEffectf(i, 7, m);
         EXTEfx.alEffectf(i, 9, n);
         EXTEfx.alEffectf(i, 10, o);
         EXTEfx.alEffectf(i, 12, p);
         EXTEfx.alEffectf(i, 13, q);
         EXTEfx.alEffectf(i, 15, r);
         EXTEfx.alEffectf(i, 16, s);
      } else {
         EXTEfx.alEffectf(i, 1, f);
         EXTEfx.alEffectf(i, 2, g);
         EXTEfx.alEffectf(i, 3, h);
         EXTEfx.alEffectf(i, 4, j);
         EXTEfx.alEffectf(i, 5, l);
         EXTEfx.alEffectf(i, 6, m);
         EXTEfx.alEffectf(i, 7, n);
         EXTEfx.alEffectf(i, 8, o);
         EXTEfx.alEffectf(i, 9, p);
         EXTEfx.alEffectf(i, 10, q);
      }
   }

   int buffer(String string) {
      Integer num = this.buffers.get(string);
      if (num != null) {
         return num;
      } else {
         boolean flag = string.endsWith("#mono");
         PcmAudioBuffer vsd2 = WeatherSoundEngine.loadOgg(flag ? string.substring(0, string.length() - "#mono".length()) : string);
         if (vsd2 == null) {
            throw new IllegalStateException("no sound " + string);
         } else {
            if (flag) {
               vsd2 = WeatherSoundEngine.toMono(vsd2);
            }

            float f = (float)vsd2.data().remaining() / vsd2.channels() / vsd2.rate();

            int i;
            try {
               i = AL10.alGenBuffers();
               AL10.alBufferData(i, vsd2.channels() == 2 ? 4355 : 4353, vsd2.data(), vsd2.rate());
            } finally {
               MemoryUtil.memFree(vsd2.data());
            }

            this.buffers.put(string, i);
            this.lengths.put(string, f);
            return i;
         }
      }
   }

   int loop(String string, boolean bl) {
      int i = AL10.alGenSources();
      AL10.alSourcei(i, 514, bl ? 1 : 0);
      AL10.alSource3f(i, 4100, 0.0F, 0.0F, 0.0F);
      AL10.alSourcef(i, 4129, 0.0F);
      AL10.alSourcei(i, 4103, 1);
      AL10.alSourcei(i, 4105, this.buffer(string));
      AL10.alSourcef(i, 4106, 0.0F);
      this.lengthOf.put(i, this.lengths.getOrDefault(string, 10.0F));
      return i;
   }

   String describe() {
      int i = 0;

      for (int i2 : this.thunder) {
         if (AL10.alGetSourcei(i2, 4112) == 4114) {
            i++;
         }
      }

      int i3 = 0;

      for (int i4 = 0; i4 < 4; i4++) {
         if (AL10.alGetSourcei(this.ringHeavy[i4], 4112) == 4114 || AL10.alGetSourcei(this.ringLight[i4], 4112) == 4114) {
            i3++;
         }
      }

      boolean flag = AL10.alGetSourcei(this.bedHeavy, 4112) == 4114 || AL10.alGetSourcei(this.bedLight, 4112) == 4114;
      return String.format(
         Locale.ROOT,
         "open efx=%s reverb=%s eax=%s sends=%d hrtf=%s rain=%s ring=%d heavy=%.3f light=%.3f muffle=%.2f around=%.2f/%.2f/%.2f/%.2f thunder=%d pending=%d buffers=%d",
         this.filter != 0,
         this.farSlot != 0,
         this.eax,
         this.sends,
         this.hrtf,
         flag,
         i3,
         this.heavy,
         this.light,
         this.muffle,
         this.around[0],
         this.around[1],
         this.around[2],
         this.around[3],
         i,
         this.pending.size(),
         this.buffers.size()
      );
   }

   boolean busy() {
      if (!(this.heavy > 0.002F) && !(this.light > 0.002F) && this.pending.isEmpty()) {
         for (int i : this.thunder) {
            if (AL10.alGetSourcei(i, 4112) == 4114) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   boolean connected() {
      try {
         return ALC10.alcGetInteger(this.device, 787) != 0;
      } catch (Throwable throwable) {
         return true;
      }
   }

   void update(float f, float g, float h, float i, float[] fs, float j, float k) {
      this.clock = (this.clock + f) % 3600.0F;
      float f2 = Math.min(1.0F, f * 1.6F);
      this.heavy = this.heavy + (g - this.heavy) * f2;
      this.light = this.light + (h - this.light) * f2;
      this.muffle = this.muffle + (i - this.muffle) * Math.min(1.0F, f * 3.0F);

      for (int i2 = 0; i2 < 4; i2++) {
         this.around[i2] = this.around[i2] + (fs[i2] - this.around[i2]) * Math.min(1.0F, f * 2.5F);
      }

      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         FloatBuffer floatBuffer = memoryStack.floats(new float[]{j, 0.0F, k, 0.0F, 1.0F, 0.0F});
         AL10.alListenerfv(4111, floatBuffer);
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

      boolean flag = this.filter != 0;
      float f8 = flag ? 1.0F - 0.45F * this.muffle : 1.0F - 0.7F * this.muffle;
      float f3 = 0.62F;
      this.applyDirectFilter(this.bedHeavy, 1.0F, 1.0F - 0.93F * this.muffle);
      this.applyDirectFilter(this.bedLight, 1.0F, 1.0F - 0.93F * this.muffle);
      this.applyReverbSend(this.bedHeavy, this.nearSlot, 0.1F + 0.35F * this.muffle, 0.6F);
      this.applyReverbSend(this.bedLight, this.nearSlot, 0.1F + 0.35F * this.muffle, 0.6F);
      this.updateLoop(this.bedHeavy, this.heavy * f8 * f3);
      this.updateLoop(this.bedLight, this.light * f8 * f3);
      this.applyDirectFilter(this.low, 1.0F, 0.05F);
      this.updateLoop(this.low, this.heavy * 0.42F * (1.0F - 0.3F * this.muffle));

      for (int i3 = 0; i3 < 4; i3++) {
         float f4 = this.around[i3];
         float f5 = 1.0F + 0.18F * (float)Math.sin(this.clock * 0.37F + i3 * 1.7F) + 0.1F * (float)Math.sin(this.clock * 0.91F + i3 * 2.9F);
         float f6 = (0.2F + 0.8F * f4) * f5 * 0.36F;
         float f7 = flag ? 0.18F + 0.82F * f4 : 1.0F;
         this.applyDirectFilter(this.ringHeavy[i3], 1.0F, f7);
         this.applyDirectFilter(this.ringLight[i3], 1.0F, f7);
         this.applyReverbSend(this.ringHeavy[i3], this.nearSlot, 0.18F + 0.3F * this.muffle, 0.7F);
         this.applyReverbSend(this.ringLight[i3], this.nearSlot, 0.18F + 0.3F * this.muffle, 0.7F);
         this.updateLoop(this.ringHeavy[i3], this.heavy * f6 * (flag ? 1.0F : 0.6F + 0.4F * f4));
         this.updateLoop(this.ringLight[i3], this.light * f6 * (flag ? 1.0F : 0.6F + 0.4F * f4));
      }
   }

   private void applyDirectFilter(int i, float f, float g) {
      if (this.filter != 0) {
         EXTEfx.alFilterf(this.filter, 1, f);
         EXTEfx.alFilterf(this.filter, 2, Math.max(0.0F, Math.min(1.0F, g)));
         AL10.alSourcei(i, 131077, this.filter);
      }
   }

   private void applyReverbSend(int i, int j, float f, float g) {
      if (this.filter != 0 && j != 0) {
         EXTEfx.alFilterf(this.filter, 1, Math.max(0.0F, Math.min(1.0F, f)));
         EXTEfx.alFilterf(this.filter, 2, Math.max(0.0F, Math.min(1.0F, g)));
         AL11.alSource3i(i, 131078, j, 0, this.filter);
      }
   }

   private void updateLoop(int i, float f) {
      int i2 = AL10.alGetSourcei(i, 4112);
      if (f <= 0.0015F) {
         if (i2 == 4114) {
            AL10.alSourcePause(i);
         }

         AL10.alSourcef(i, 4106, 0.0F);
      } else {
         AL10.alSourcef(i, 4106, Math.min(2.0F, f));
         if (i2 != 4114) {
            if (i2 == 4113) {
               float f2 = this.lengthOf.getOrDefault(i, 10.0F);
               AL10.alSourcef(i, 4132, WeatherSoundEngine.random.nextFloat() * Math.max(0.0F, f2 - 0.5F));
            }

            AL10.alSourcePlay(i);
         }
      }
   }

   void fire(long l) {
      for (int i = this.pending.size() - 1; i >= 0; i--) {
         WeatherSoundCue vrs2 = this.pending.get(i);
         if (vrs2.due() <= l) {
            this.pending.remove(i);
            this.clap(vrs2);
         }
      }
   }

   void clap(WeatherSoundCue arg) {
      int i = -1;

      for (int i2 = 0; i2 < 6; i2++) {
         int i3 = this.thunder[(this.nextThunder + i2) % 6];
         if (AL10.alGetSourcei(i3, 4112) != 4114) {
            i = (this.nextThunder + i2) % 6;
            break;
         }
      }

      if (i < 0) {
         i = this.nextThunder;
      }

      this.nextThunder = (i + 1) % 6;
      int i4 = this.thunder[i];
      AL10.alSourceStop(i4);
      AL10.alSourcei(i4, 4105, this.buffer(arg.name()));
      float f3 = (float)Math.sqrt(arg.x() * arg.x() + arg.z() * arg.z());
      float f = f3 > 0.001F ? arg.x() / f3 : 0.0F;
      float f2 = f3 > 0.001F ? arg.z() / f3 : 1.0F;
      AL10.alSource3f(i4, 4100, f * 10.0F, 3.0F, f2 * 10.0F);
      AL10.alSourcef(i4, 4106, Math.min(2.0F, arg.gain()));
      AL10.alSourcef(i4, 4099, arg.pitch());
      this.applyDirectFilter(i4, 1.0F, arg.high() * (1.0F - 0.8F * this.muffle));
      this.applyReverbSend(i4, this.farSlot, arg.wet() * (1.0F - 0.5F * this.muffle), 0.55F);
      AL10.alSourcePlay(i4);
   }

   void close() {
      try {
         ArrayList list = new ArrayList<>(List.of(this.bedHeavy, this.bedLight, this.low));

         for (int i = 0; i < 4; i++) {
            list.add(this.ringHeavy[i]);
            list.add(this.ringLight[i]);
         }

         for (int i2 : this.thunder) {
            list.add(i2);
         }

         for (int i3 : (Iterable<Integer>)(list)) {
            if (i3 != 0) {
               AL10.alSourceStop(i3);
               AL10.alDeleteSources(i3);
            }
         }

         if (this.efx) {
            try {
               for (int i5 : new int[]{this.nearSlot, this.farSlot}) {
                  if (i5 != 0) {
                     EXTEfx.alAuxiliaryEffectSloti(i5, 1, 0);
                     EXTEfx.alDeleteAuxiliaryEffectSlots(i5);
                  }
               }

               for (int i6 : new int[]{this.nearEffect, this.farEffect}) {
                  if (i6 != 0) {
                     EXTEfx.alDeleteEffects(i6);
                  }
               }

               if (this.filter != 0) {
                  EXTEfx.alDeleteFilters(this.filter);
               }
            } catch (Throwable throwable) {
            }
         }

         for (int i4 : this.buffers.values()) {
            AL10.alDeleteBuffers(i4);
         }
      } finally {
         EXTThreadLocalContext.alcSetThreadContext(0L);
         ALC10.alcDestroyContext(this.context);
         ALC10.alcCloseDevice(this.device);
      }
   }
}
