package jldlc.internal;

import jldlc.config.ConfigManager;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

public final class SoundFileStore {
   private static final List<String> SUPPORTED_EXTENSIONS = List.of(
      "wav",
      "aiff",
      "aif",
      "aifc",
      "caf",
      "ogg"
   );
   private static final long vpq = 25165824L;
   private static final int vpr = 12;
   private static final int vps = 12;
   private static final Map<String, Object[]> builtinAliases = new HashMap<>();
   private static volatile SoundScanState scanState;
   private static volatile int scanVersion;
   private static boolean vpw;
   private static final Set<String> reportedErrors;
   private static final int[] IMA_STEP_TABLE;
   private static final int[] IMA_INDEX_TABLE;
   private static final String README_TEXT = "jldlc - звуки / sounds\n======================\n\nПоложи сюда файлы звуков - ClientSounds будет играть их вместо своих.\nФорматы: WAV, AIFF, CAF, OGG. MP3/M4A - переведи в WAV.\n\nИмя файла = звук (регистр и расширение не важны): drop, pop, ripple, dew, bloop, plink, soda, celestial, bubble, twinkle\nТолько для включения / выключения: <имя>_on / <имя>_off (например bubble_off.wav).\nБез своего _off выключение играет тот же звук на тон ниже.\nЛюбой другой файл (например my-sound.wav) появится в списке звуков под своим именем.\nПока меню открыто, файлы подхватываются сами (или кнопка \"Обновить\" в ClientSounds).\n\nPut sound files here and ClientSounds plays them instead of its own. WAV, AIFF, CAF, OGG.\nFile name = sound: drop, pop, ripple, dew, bloop, plink, soda, celestial, bubble, twinkle. <name>_on / <name>_off for one half only.\nAny other file becomes a sound of its own, under its name.\n";

   private SoundFileStore() {
   }

   public static Path dir() {
      return ConfigManager.gameDir().resolve("jldlc").resolve("sounds");
   }

   public static int version() {
      return scanVersion;
   }

   public static List<String> extras() {
      return scanState.extras();
   }

   public static synchronized boolean scan() {
      ArrayList<Path> list = new ArrayList<>();
      StringBuilder stringBuilder = new StringBuilder();
      list.sort((path, path2) -> {
         int i = baseName(path).compareToIgnoreCase(baseName(path2));
         return i != 0 ? i : SUPPORTED_EXTENSIONS.indexOf(extension(path)) - SUPPORTED_EXTENSIONS.indexOf(extension(path2));
      });

      for (Path path3 : (Iterable<Path>)(list)) {
         try {
            stringBuilder.append(path3.getFileName()).append('|').append(Files.size(path3)).append('|').append(Files.getLastModifiedTime(path3).toMillis()).append('\n');
         } catch (IOException iOException) {
            stringBuilder.append(path3.getFileName()).append('\n');
         }
      }

      String text5 = stringBuilder.toString();
      if (text5.equals(scanState.signature())) {
         return false;
      } else {
         HashMap<String, SoundFileVariants> map = new HashMap<>();
         ArrayList list2 = new ArrayList();

         for (Path path4 : (Iterable<Path>)(list)) {
            String text = baseName(path4);
            String text2 = normalizeName(text);
            Boolean bool = null;
            if (text2.endsWith("_on")) {
               bool = Boolean.TRUE;
               text2 = text2.substring(0, text2.length() - 3);
               text = text.substring(0, text.length() - 3);
            } else if (text2.endsWith("_off")) {
               bool = Boolean.FALSE;
               text2 = text2.substring(0, text2.length() - 4);
               text = text.substring(0, text.length() - 4);
            }

            if (!text2.isEmpty() && !text2.equals("off") && !text2.equals("readme")) {
               Object[] objs = builtinAliases.get(text2);
               String text3 = text.strip();
               if (objs != null) {
                  text3 = (String)objs[0];
                  if (bool == null) {
                     bool = (Boolean)objs[1];
                  }
               } else if (!map.containsKey(text2)) {
                  if (list2.size() >= 12) {
                     continue;
                  }

                  list2.add(text3);
               }

               String text4 = objs != null ? normalizeName(text3) : text2;
               SoundFileVariants vow2 = map.getOrDefault(text4, new SoundFileVariants(text3, null, null, null));
               map.put(text4, vow2.with(bool, path4));
            }
         }

         list2.sort(String.CASE_INSENSITIVE_ORDER);
         scanState = new SoundScanState(text5, Map.copyOf(map), List.copyOf(list2));
         scanVersion++;
         if (!list.isEmpty()) {
            System.out.println("sound files: " + map.keySet());
         }

         return true;
      }
   }

   static FontFileRef find(String string, boolean bl) {
      SoundFileVariants vow2 = scanState.sounds().get(normalizeName(string));
      if (vow2 == null) {
         return null;
      } else {
         Path path = bl ? vow2.on() : vow2.off();
         if (path != null) {
            return new FontFileRef(path, true);
         } else if (vow2.both() != null) {
            return new FontFileRef(vow2.both(), false);
         } else {
            Path path2 = bl ? vow2.off() : vow2.on();
            return path2 != null ? new FontFileRef(path2, false) : null;
         }
      }
   }

   public static void openFolder() {
   }

   private static String normalizeName(String string) {
      return string.toLowerCase(Locale.ROOT).strip().replace(' ', '_').replace('-', '_');
   }

   private static void registerAlias(String string, Boolean boolean_, String... strings) {
      for (String text : strings) {
         builtinAliases.putIfAbsent(normalizeName(text), new Object[]{string, boolean_});
      }
   }

   private static String baseName(Path path) {
      String text = path.getFileName().toString();
      int i = text.lastIndexOf(46);
      return i > 0 ? text.substring(0, i) : text;
   }

   private static String extension(Path path) {
      String text = path.getFileName().toString();
      int i = text.lastIndexOf(46);
      return i > 0 ? text.substring(i + 1).toLowerCase(Locale.ROOT) : "";
   }

   static PcmAudio decode(Path path) {
      try {
         if (Files.size(path) > 25165824L) {
            throw new IOException("too big");
         } else {
            return decode(Files.readAllBytes(path));
         }
      } catch (Exception exception) {
         if (reportedErrors.add(path.getFileName() + "|" + exception.getMessage())) {
            System.out.println("can't play " + path.getFileName() + ": " + exception.getMessage());
         }

         return null;
      }
   }

   static PcmAudio decode(byte[] bs) throws Exception {
      PcmAudio vpi2;
      if (hasTag(bs, 0, "RIFF") && hasTag(bs, 8, "WAVE")) {
         vpi2 = parseWav(bs);
      } else if (!hasTag(bs, 0, "FORM")
         || !hasTag(bs, 8, "AIFF") && !hasTag(bs, 8, "AIFC")) {
         if (hasTag(bs, 0, "caff")) {
            vpi2 = parseCaf(bs);
         } else {
            if (!hasTag(bs, 0, "OggS")) {
               throw new IOException(
                  "not WAV, AIFF, CAF or OGG inside (MP3 / M4A: convert it to WAV)"
               );
            }

            vpi2 = decodeOgg(bs);
         }
      } else {
         vpi2 = parseAiff(bs, hasTag(bs, 8, "AIFC"));
      }

      if (vpi2.data().length == 0) {
         throw new IOException("no sound in it");
      } else {
         return vpi2;
      }
   }

   private static PcmAudio parseWav(byte[] bs) throws IOException {
      int i = -1;
      int i2 = 0;
      int i3 = 0;
      int i4 = 0;
      int i5 = -1;
      int i6 = 0;
      int i7 = 12;

      while (i7 + 8 <= bs.length) {
         int i8 = readU32Le(bs, i7 + 4);
         int i9 = i7 + 8;
         if (hasTag(bs, i7, "fmt ") && i9 + 16 <= bs.length) {
            i = readU16Le(bs, i9);
            i2 = readU16Le(bs, i9 + 2);
            i3 = readU32Le(bs, i9 + 4);
            i4 = readU16Le(bs, i9 + 14);
            if (i == 65534 && i8 >= 26 && i9 + 26 <= bs.length) {
               i = readU16Le(bs, i9 + 24);
            }
         } else if (hasTag(bs, i7, "data")) {
            i5 = i9;
            i6 = i8 >= 0 && i8 <= bs.length - i9 ? i8 : bs.length - i9;
            break;
         }

         if (i8 < 0 || i8 > bs.length) {
            break;
         }

         i7 = i9 + i8 + (i8 & 1);
      }

      if (i5 >= 0 && i2 > 0 && i3 > 0) {
         return switch (i) {
            case 1 -> pcmToSamples(bs, i5, i6, i2, i4, true, false, i4 == 8, i3);
            case 3 -> pcmToSamples(bs, i5, i6, i2, i4, true, true, false, i3);
            default -> throw new IOException(
               "WAV format " + i + " (only plain PCM or float): convert it"
            );
         };
      } else {
         throw new IOException("broken WAV");
      }
   }

   private static PcmAudio parseAiff(byte[] bs, boolean bl) throws IOException {
      int i = 0;
      int i2 = 0;
      double d = 0.0;
      String text = "NONE";
      int i3 = -1;
      int i4 = 0;
      int i5 = 12;

      while (i5 + 8 <= bs.length) {
         int i6 = readU32Be(bs, i5 + 4);
         int i7 = i5 + 8;
         if (hasTag(bs, i5, "COMM") && i7 + 18 <= bs.length) {
            i = readU16Be(bs, i7);
            i2 = readU16Be(bs, i7 + 6);
            d = readIeeeExtended(bs, i7 + 8);
            if (bl && i7 + 22 <= bs.length) {
               text = new String(bs, i7 + 18, 4, StandardCharsets.ISO_8859_1);
            }
         } else if (hasTag(bs, i5, "SSND") && i7 + 8 <= bs.length) {
            int i8 = readU32Be(bs, i7);
            i3 = i7 + 8 + Math.max(0, i8);
            i4 = Math.max(0, Math.min(i6 - 8 - Math.max(0, i8), bs.length - i3));
         }

         if (i6 < 0 || i6 > bs.length) {
            break;
         }

         i5 = i7 + i6 + (i6 & 1);
      }

      if (i3 >= 0 && i > 0 && !(d <= 0.0)) {
         int i9 = (int)Math.round(d);

         return switch (text) {
            case "NONE", "twos" -> pcmToSamples(bs, i3, i4, i, i2, false, false, false, i9);
            case "sowt" -> pcmToSamples(bs, i3, i4, i, i2, true, false, false, i9);
            case "fl32", "FL32" -> pcmToSamples(bs, i3, i4, i, 32, false, true, false, i9);
            case "fl64", "FL64" -> pcmToSamples(bs, i3, i4, i, 64, false, true, false, i9);
            case "ima4" -> decodeImaAdpcm(bs, i3, i4, i, i9);
            default -> throw new IOException("AIFC '" + text + "': convert it to WAV");
         };
      } else {
         throw new IOException("broken AIFF");
      }
   }

   private static PcmAudio parseCaf(byte[] bs) throws IOException {
      double d = 0.0;
      String text = "";
      int i = 0;
      int i2 = 0;
      int i3 = 0;
      int i4 = -1;
      int i5 = 0;
      int i6 = 8;

      while (i6 + 12 <= bs.length) {
         long l = readU64Be(bs, i6 + 4);
         int i7 = i6 + 12;
         if (hasTag(bs, i6, "desc") && i7 + 32 <= bs.length) {
            d = Double.longBitsToDouble(readU64Be(bs, i7));
            text = new String(bs, i7 + 8, 4, StandardCharsets.ISO_8859_1);
            i = readU32Be(bs, i7 + 12);
            i2 = readU32Be(bs, i7 + 24);
            i3 = readU32Be(bs, i7 + 28);
         } else if (hasTag(bs, i6, "data")) {
            i4 = i7 + 4;
            long l2 = l < 0L ? bs.length - i4 : l - 4L;
            i5 = (int)Math.max(0L, Math.min(l2, (long)(bs.length - i4)));
            if (l < 0L) {
               break;
            }
         }

         if (l < 0L || l > bs.length) {
            break;
         }

         i6 = i7 + (int)l;
      }

      if (i4 >= 0 && i2 > 0 && !(d <= 0.0)) {
         int i8 = (int)Math.round(d);

         return switch (text) {
            case "lpcm" -> pcmToSamples(bs, i4, i5, i2, i3, (i & 2) != 0, (i & 1) != 0, false, i8);
            case "ima4" -> decodeImaAdpcm(bs, i4, i5, i2, i8);
            default -> throw new IOException(
               "CAF '" + text.strip() + "': convert it to WAV"
            );
         };
      } else {
         throw new IOException("broken CAF");
      }
   }

   private static PcmAudio decodeOgg(byte[] bs) throws IOException {
      ByteBuffer byteBuffer = MemoryUtil.memAlloc(bs.length);

      PcmAudio vpi2;
      try {
         MemoryStack memoryStack = MemoryStack.stackPush();

         try {
            byteBuffer.put(bs).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ShortBuffer shortBuffer = STBVorbis.stb_vorbis_decode_memory(byteBuffer, intBuffer, intBuffer2);
            if (shortBuffer == null) {
               throw new IOException("broken OGG");
            }

            try {
               int i = intBuffer.get(0);
               int i2 = Math.min(2, i);
               int i3 = Math.min(shortBuffer.remaining() / i, intBuffer2.get(0) * 12);
               short[] s = new short[i3 * i2];

               for (int i4 = 0; i4 < i3; i4++) {
                  for (int i5 = 0; i5 < i2; i5++) {
                     s[i4 * i2 + i5] = shortBuffer.get(i4 * i + i5);
                  }
               }

               vpi2 = new PcmAudio(s, i2, intBuffer2.get(0));
            } finally {
               LibCStdlib.free(shortBuffer);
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
      } finally {
         MemoryUtil.memFree(byteBuffer);
      }

      return vpi2;
   }

   private static PcmAudio pcmToSamples(byte[] bs, int i, int j, int k, int l, boolean bl, boolean bl2, boolean bl3, int m) throws IOException {
      int i2 = (l + 7) / 8;
      if (i2 >= 1 && i2 <= 8 && (!bl2 || i2 == 4 || i2 == 8)) {
         int i3 = Math.min(2, k);
         int i4 = Math.min(j / (i2 * k), m * 12);
         short[] s = new short[i4 * i3];

         for (int i5 = 0; i5 < i4; i5++) {
            for (int i6 = 0; i6 < i3; i6++) {
               int i7 = i + (i5 * k + i6) * i2;
               long l2 = 0L;

               for (int i8 = 0; i8 < i2; i8++) {
                  int i9 = bs[i7 + (bl ? i2 - 1 - i8 : i8)] & 255;
                  l2 = l2 << 8 | i9;
               }

               int i10;
               if (bl2) {
                  double d = i2 == 4 ? Float.intBitsToFloat((int)l2) : Double.longBitsToDouble(l2);
                  i10 = (int)Math.round(Math.max(-1.0, Math.min(1.0, d)) * 32767.0);
               } else if (bl3) {
                  i10 = (int)(l2 - 128L) << 8;
               } else {
                  int i11 = 64 - i2 * 8;
                  long l3 = l2 << i11 >> i11;
                  i10 = i2 >= 2 ? (int)(l3 >> i2 * 8 - 16) : (int)(l3 << 8);
               }

               s[i5 * i3 + i6] = (short)i10;
            }
         }

         return new PcmAudio(s, i3, m);
      } else {
         throw new IOException(l + "-bit samples");
      }
   }

   private static PcmAudio decodeImaAdpcm(byte[] bs, int i, int j, int k, int l) {
      int i2 = 34 * k;
      int i3 = Math.min(j / i2, (l * 12 + 63) / 64);
      int i4 = Math.min(2, k);
      short[] s = new short[i3 * 64 * i4];

      for (int i5 = 0; i5 < i3; i5++) {
         for (int i6 = 0; i6 < i4; i6++) {
            int i7 = i + i5 * i2 + i6 * 34;
            int i8 = (bs[i7] & 255) << 8 | bs[i7 + 1] & 255;
            int i9 = (short)(i8 & 65408);
            int i10 = Math.min(88, i8 & 127);

            for (int i11 = 0; i11 < 64; i11++) {
               int i12 = bs[i7 + 2 + i11 / 2] & 255;
               int i13 = (i11 & 1) == 0 ? i12 & 15 : i12 >> 4;
               int i14 = IMA_STEP_TABLE[i10];
               int i15 = i14 >> 3;
               if ((i13 & 4) != 0) {
                  i15 += i14;
               }

               if ((i13 & 2) != 0) {
                  i15 += i14 >> 1;
               }

               if ((i13 & 1) != 0) {
                  i15 += i14 >> 2;
               }

               int i16 = i9 + ((i13 & 8) != 0 ? -i15 : i15);
               i9 = Math.max(-32768, Math.min(32767, i16));
               i10 = Math.max(0, Math.min(88, i10 + IMA_INDEX_TABLE[i13]));
               s[(i5 * 64 + i11) * i4 + i6] = (short)i9;
            }
         }
      }

      return new PcmAudio(s, i4, l);
   }

   private static boolean hasTag(byte[] bs, int i, String string) {
      if (i + 4 > bs.length) {
         return false;
      } else {
         for (int i2 = 0; i2 < 4; i2++) {
            if (bs[i + i2] != (byte)string.charAt(i2)) {
               return false;
            }
         }

         return true;
      }
   }

   private static int readU16Le(byte[] bs, int i) {
      return bs[i] & 0xFF | (bs[i + 1] & 0xFF) << 8;
   }

   private static int readU32Le(byte[] bs, int i) {
      return readU16Le(bs, i) | readU16Le(bs, i + 2) << 16;
   }

   private static int readU16Be(byte[] bs, int i) {
      return (bs[i] & 0xFF) << 8 | bs[i + 1] & 0xFF;
   }

   private static int readU32Be(byte[] bs, int i) {
      return readU16Be(bs, i) << 16 | readU16Be(bs, i + 2);
   }

   private static long readU64Be(byte[] bs, int i) {
      return (long)readU32Be(bs, i) << 32 | readU32Be(bs, i + 4) & 4294967295L;
   }

   private static double readIeeeExtended(byte[] bs, int i) {
      int i2 = (bs[i] & 127) << 8 | bs[i + 1] & 255;
      long l = 0L;

      for (int i3 = 0; i3 < 8; i3++) {
         l = l << 8 | bs[i + 2 + i3] & 255;
      }

      if (i2 == 0 && l == 0L) {
         return 0.0;
      } else {
         double d = (l >>> 1) * Math.pow(2.0, i2 - 16383 - 62);
         return (bs[i] & 128) != 0 ? -d : d;
      }
   }

   static {
      for (String text : ClientSoundPlayer.BUILT_IN) {
         registerAlias(text, null, normalizeName(text));
      }

      scanState = new SoundScanState(null, Map.of(), List.of());
      reportedErrors = Collections.synchronizedSet(new HashSet<>());
      IMA_STEP_TABLE = new int[]{
         7,
         8,
         9,
         10,
         11,
         12,
         13,
         14,
         16,
         17,
         19,
         21,
         23,
         25,
         28,
         31,
         34,
         37,
         41,
         45,
         50,
         55,
         60,
         66,
         73,
         80,
         88,
         97,
         107,
         118,
         130,
         143,
         157,
         173,
         190,
         209,
         230,
         253,
         279,
         307,
         337,
         371,
         408,
         449,
         494,
         544,
         598,
         658,
         724,
         796,
         876,
         963,
         1060,
         1166,
         1282,
         1411,
         1552,
         1707,
         1878,
         2066,
         2272,
         2499,
         2749,
         3024,
         3327,
         3660,
         4026,
         4428,
         4871,
         5358,
         5894,
         6484,
         7132,
         7845,
         8630,
         9493,
         10442,
         11487,
         12635,
         13899,
         15289,
         16818,
         18500,
         20350,
         22385,
         24623,
         27086,
         29794,
         32767
      };
      IMA_INDEX_TABLE = new int[]{-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};
   }
}
