package jldlc.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.gui.screens.ClickGuiScreen;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

public final class WallpaperManager {
   public static final EnumSetting FIT = new EnumSetting(
      "Fit",
      "Auto",
      "Auto",
      "Fill",
      "Fit"
   );
   public static final NumberSetting DARKEN = new NumberSetting("Darken", 0.3, 0.0, 0.9, 0.05).percent();
   public static final NumberSetting MOTION = new NumberSetting("Motion", 0.6, 0.0, 1.0, 0.05).percent();
   public static final BoolSetting PARTICLES = new BoolSetting("Particles", true);
   public static final String WORLD = "world";
   private static final float isw = 0.7F;
   private static final float isx = 0.95F;
   public static final String DEFAULT = "video:jl-dark";
   private static final String[][] FLOW_VIDEOS = new String[][]{
      {"Jldlc Black", "jl-dark", "040506"},
      {"Jldlc White", "jl-light", "EEEFED"}
   };
   private static final String[][] BUILTIN_IMAGES = new String[][]{
      {"Cats", "cats", "Котики"},
      {"Sunset Isles", "isles", "Острова на закате"},
      {"Dusk", "dusk", "Сумерки"},
      {"Aurora", "aurora", "Аврора"},
      {"Nebula", "nebula", "Туманность"},
      {"Liquid", "liquid", "Жидкость"},
      {
            "Alpine Night",
            "alpine-night",
            "Альпийская ночь"
      },
      {"Peaks", "peaks", "Вершины"},
      {"Starfall", "starfall", "Звездопад"},
      {"Milky Coast", "milky-coast", "Млечный берег"},
      {"Starlit Lake", "starlit-lake", "Звёздное озеро"},
      {"Misty Pines", "misty-pines", "Сосны в тумане"},
      {
            "Glacier Lake",
            "glacier-lake",
            "Ледниковое озеро"
      },
      {"Emerald Lake", "emerald-lake", "Изумрудное озеро"},
      {"Golden Sea", "golden-sea", "Золотое море"},
      {"Ember", "ember", "Угли"},
      {"Dunes", "dunes", "Дюны"},
      {"Shibuya", "shibuya", "Сибуя"},
      {
            "Night Alley",
            "night-alley",
            "Ночной переулок"
      },
      {"Lanterns", "lanterns", "Фонарики"},
      {"Tokyo Tower", "tokyo-tower", "Токийская башня"},
      {"Hanami", "hanami", "Ханами"},
      {"Sakura Night", "sakura-night", "Ночная сакура"},
      {"Eclipse", "eclipse", "Затмение"},
      {"Earthrise", "earthrise", "Восход Земли"},
      {"Prism", "prism", "Призма"},
      {"Waves", "waves", "Волны"},
      {"Bloom", "bloom", "Цветение"}
   };
   private static final String[][] GALLERY_VIDEOS = new String[][]{
      {"Sparkle", "sparkle"},
      {"Cherry Leaves", "cherry"},
      {"Autumn Cats", "autumn-cats"},
      {"Castle in the Clouds", "castle"},
      {"Falling Snow", "snow"},
      {"Sky Meadow", "hsr-sky"},
      {"Girl with Flowers", "flowers"},
      {"Dark Elf", "elf"},
      {"Wandering Samurai", "samurai"},
      {"Sunset Farm", "farm"}
   };
   private static final int itb = 2560;
   private static final int itc = 192;
   private static final int itd = 108;
   private static final ExecutorService LOAD_EXECUTOR = Lifecycle.newSingleThreadExecutor("jldlc wallpapers");
   private static final ExecutorService THUMB_EXECUTOR = Lifecycle.newFixedThreadPool("jldlc wallpaper thumbs", 3, 1);
   private static final List<BackgroundEntry> ALL_ENTRIES = new ArrayList<>();
   private static final List<RetiredTexture> RETIRED = new ArrayList<>();
   private static boolean scanned;
   private static String selectedKey = "video:jl-dark";
   private static GpuImage currentTexture;
   private static String currentKey;
   private static float photoLuminance = -1.0F;
   private static float liveLuminance = -1.0F;
   private static CompletableFuture<BufferedImage> pendingLoad;
   private static String pendingKey;
   private static volatile String wantedKey;
   private static final BufferedImage EMPTY_IMAGE = new BufferedImage(1, 1, 1);

   private WallpaperManager() {
   }

   static List<BackgroundEntry> entries() {
      if (!scanned) {
         rescan();
      }

      return ALL_ENTRIES;
   }

   public static void rescan() {
      scanned = true;
      ArrayList list2 = new ArrayList<>(ALL_ENTRIES);
      ALL_ENTRIES.clear();
      ALL_ENTRIES.add(reuseEntry(list2, new BackgroundEntry("world", "World", null, null)));

      for (String[] texts : FLOW_VIDEOS) {
         BackgroundEntry isn2 = reuseEntry(list2, new BackgroundEntry("video:" + texts[1], texts[0], VideoWallpaper.poster(texts[1]), null, null, texts[1]));
         isn2.fill = Integer.parseInt(texts[2], 16);
         ALL_ENTRIES.add(isn2);
      }

      for (SkyPreset uxt2 : SkyPreset.values()) {
         ALL_ENTRIES.add(
            reuseEntry(
               list2,
               new BackgroundEntry(
                  "sky:" + uxt2.title.toLowerCase(Locale.ROOT), "Live " + uxt2.title, null, null, uxt2
               )
            )
         );
      }

      for (String[] texts2 : GALLERY_VIDEOS) {
         ALL_ENTRIES.add(reuseEntry(list2, new BackgroundEntry("video:" + texts2[1], texts2[0], VideoWallpaper.poster(texts2[1]), null, null, texts2[1])));
      }

      for (String[] texts3 : BUILTIN_IMAGES) {
         ALL_ENTRIES.add(
            reuseEntry(
               list2,
               new BackgroundEntry(
                  "builtin:" + texts3[1],
                  texts3[0],
                  "/jldlc/wallpapers/" + texts3[1] + ".jpg",
                  null
               )
            )
         );
      }

      ArrayList list3 = new ArrayList();

      for (Path path2 : customDirs()) {
         if (Files.isDirectory(path2)) {
            try (Stream<Path> stream = Files.list(path2)) {
               stream.filter(WallpaperManager::isImageFile).sorted().forEach(path -> {
                  String text = path.getFileName().toString();
                  if (!list3.contains(text.toLowerCase(Locale.ROOT))) {
                     list3.add(text.toLowerCase(Locale.ROOT));
                     String var4x = text.substring(0, text.lastIndexOf(46));
                     ALL_ENTRIES.add(reuseEntry(list2, new BackgroundEntry("file:" + text, var4x, null, path)));
                  }
               });
            } catch (IOException iOException) {
               System.out.println("can't list " + path2 + ": " + iOException);
            }
         }
      }

      for (BackgroundEntry isn3 : (Iterable<BackgroundEntry>)(list2)) {
         if (!ALL_ENTRIES.contains(isn3) && isn3.thumb != null) {
            retire(isn3.thumb);
         }
      }

      if (find(selectedKey) == null) {
         selectedKey = "world";
      }
   }

   private static BackgroundEntry reuseEntry(List<BackgroundEntry> list, BackgroundEntry arg) {
      for (BackgroundEntry isn2 : list) {
         if (isn2.key.equals(arg.key) && Objects.equals(isn2.file, arg.file)) {
            isn2.failed = false;
            if (isn2.thumb == null) {
               isn2.thumbLoad = null;
            }

            return isn2;
         }
      }

      return arg;
   }

   private static boolean isImageFile(Path path) {
      String text = path.getFileName().toString().toLowerCase(Locale.ROOT);
      return Files.isRegularFile(path)
         && (
            text.endsWith(".png")
               || text.endsWith(".jpg")
               || text.endsWith(".jpeg")
               || text.endsWith(".bmp")
               || text.endsWith(".gif")
         );
   }

   private static List<Path> customDirs() {
      return List.of();
   }

   static void openFolder() {
   }

   public static String selected() {
      return selectedKey;
   }

   public static boolean photoSelected() {
      BackgroundEntry isn2 = find(selectedKey);
      return isn2 != null && !isn2.isWorld() && !isn2.isLive() && !isn2.isVideo();
   }

   public static void select(String string) {
      entries();
      selectedKey = find(string) != null ? string : "world";
   }

   static String next() {
      List list = entries();
      int i = list.indexOf(find(selectedKey));
      BackgroundEntry isn2 = (BackgroundEntry)list.get((i + 1) % list.size());
      selectedKey = isn2.key;
      return label(isn2);
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   static String label(BackgroundEntry arg) {
      if (arg.isWorld()) {
         return Localization.value("World");
      } else if (!arg.isUser() && Localization.ru()) {
         if (arg.isLive()) {
            return switch (arg.sky) {
               case AURORA -> "Живая аврора";
               case NEBULA -> "Живая туманность";
               case GALAXY -> "Живая галактика";
               case SUNSET -> "Живой закат";
               case CLOUDS -> "Живые облака";
               default -> arg.name;
            };
         } else {
            MenuBackground kbs2 = MenuBackground.byKey(arg.key);
            if (kbs2 != null) {
               return kbs2.title();
            } else {
               for (String[] texts : BUILTIN_IMAGES) {
                  if (arg.key.equals("builtin:" + texts[1])) {
                     return texts[2];
                  }
               }

               return arg.name;
            }
         }
      } else {
         return arg.name;
      }
   }

   static BackgroundEntry find(String string) {
      for (BackgroundEntry isn2 : ALL_ENTRIES) {
         if (isn2.key.equals(string)) {
            return isn2;
         }
      }

      return null;
   }

   public static GpuTextureView frame(int i, int j) {
      releaseOld();
      BackgroundEntry isn2 = find(selectedKey);
      liveLuminance = -1.0F;
      if (isn2 != null && !isn2.isWorld() && !isn2.isLive() && !isn2.failed && i >= 16 && j >= 16) {
         GpuImage uok2 = prepareTexture(isn2, i, j);
         if (isn2.isVideo()) {
            float f2 = Math.min(1.0F, 2560.0F / i);
            int i3 = Math.round(i * f2);
            int i2 = Math.round(j * f2);
            GpuTextureView gpuTextureView3 = isn2.fill >= 0
               ? VideoWallpaper.get(isn2.video).placed(i3, i2, ClickGuiScreen.contentCenterX(), ClickGuiScreen.contentCenterY(), 0.95F, isn2.fill)
               : VideoWallpaper.get(isn2.video).fitted(i3, i2);
            return gpuTextureView3 != null ? gpuTextureView3 : (uok2 != null ? uok2.view : null);
         } else if (uok2 == null) {
            return null;
         } else {
            float f = (float)MOTION.get();
            if (f > 0.001F) {
               GpuTextureView gpuTextureView2 = LiveWallpaperRenderer.photo(uok2, SkyPreset.time(), f, PARTICLES.get(), ThemeManager.tone());
               if (gpuTextureView2 != null) {
                  return gpuTextureView2;
               }
            }

            return uok2.view;
         }
      } else {
         if (currentTexture != null) {
            retire(currentTexture);
            currentTexture = null;
            currentKey = null;
            photoLuminance = -1.0F;
         }

         if (isn2 != null && isn2.isLive() && i >= 16 && j >= 16) {
            GpuTextureView gpuTextureView = LiveWallpaperRenderer.sky(isn2.sky, Math.round(i * 0.7F), Math.round(j * 0.7F), SkyPreset.time());
            liveLuminance = gpuTextureView != null ? isn2.sky.luminance : -1.0F;
            return gpuTextureView;
         } else {
            return null;
         }
      }
   }

   private static GpuImage prepareTexture(BackgroundEntry arg, int i, int j) {
      int i2 = Math.min(2560, Math.max(256, (i + 63) / 64 * 64));
      int i3 = Math.round(i2 * ((float)j / i));
      String text = arg.key + "|" + i2 + "x" + i3 + "|" + FIT.get();
      wantedKey = text;
      if (currentTexture != null && text.equals(currentKey)) {
         return currentTexture;
      } else {
         if (pendingLoad == null || !text.equals(pendingKey)) {
            pendingKey = text;
            String text2 = FIT.get();
            pendingLoad = CompletableFuture.supplyAsync(() -> text.equals(wantedKey) ? composeFrame(readImage(arg), i2, i3, text2) : EMPTY_IMAGE, LOAD_EXECUTOR);
         }

         if (pendingLoad.isDone()) {
            BufferedImage bufferedImage = pendingLoad.getNow(null);
            pendingLoad = null;
            if (bufferedImage == EMPTY_IMAGE) {
               pendingKey = null;
            } else if (bufferedImage == null) {
               arg.failed = true;
               System.out.println("can't load wallpaper " + arg.name);
            } else {
               if (currentTexture != null) {
                  retire(currentTexture);
               }

               currentTexture = GpuImage.upload("wallpaper", bufferedImage, false);
               currentKey = text;
               photoLuminance = averageLuminance(bufferedImage);
            }
         }

         return currentTexture;
      }
   }

   static float luminance() {
      return currentTexture != null ? photoLuminance : liveLuminance;
   }

   private static float averageLuminance(BufferedImage bufferedImage) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      double d = 0.0;
      int i3 = 0;

      for (int i4 = i2 / 5; i4 < i2 * 4 / 5; i4 += 4) {
         for (int i5 = i / 5; i5 < i * 4 / 5; i5 += 4) {
            int i6 = bufferedImage.getRGB(i5, i4);
            d += 0.2126 * (i6 >> 16 & 0xFF) + 0.7152 * (i6 >> 8 & 0xFF) + 0.0722 * (i6 & 0xFF);
            i3++;
         }
      }

      return i3 == 0 ? 0.4F : (float)(d / i3 / 255.0);
   }

   static GpuImage thumbnail(BackgroundEntry arg) {
      if (arg.thumb != null || arg.isWorld() || arg.failed) {
         return arg.thumb;
      } else if (arg.isLive()) {
         if (RenderSystem.isOnRenderThread()) {
            arg.thumb = LiveWallpaperRenderer.still(arg.sky, 384, 216, 63.0F);
            arg.failed = arg.thumb == null;
         }

         return arg.thumb;
      } else {
         if (arg.thumbLoad == null) {
            arg.thumbLoad = CompletableFuture.supplyAsync(() -> composeFrame(readSubsampled(arg, 384, 216), 192, 108, "Fill"), THUMB_EXECUTOR);
         } else if (arg.thumbLoad.isDone() && RenderSystem.isOnRenderThread()) {
            BufferedImage bufferedImage = arg.thumbLoad.getNow(null);
            if (bufferedImage == null) {
               arg.failed = true;
            } else {
               arg.thumb = GpuImage.upload("wallpaper thumb", bufferedImage, false);
            }
         }

         return arg.thumb;
      }
   }

   private static BufferedImage readImage(BackgroundEntry arg) {
      try {
         if (arg.resource != null) {
            BufferedImage bufferedImage;
            try (InputStream inputStream = ModResourceOpener.open(arg.resource)) {
               bufferedImage = ImageIO.read(inputStream);
            }

            return bufferedImage;
         } else {
            return ImageIO.read(arg.file.toFile());
         }
      } catch (Exception exception) {
         System.out.println("can't read " + arg.name + ": " + exception);
         return null;
      }
   }

   private static BufferedImage readSubsampled(BackgroundEntry arg, int i, int j) {
      try {
         BufferedImage bufferedImage;
         try (
            InputStream inputStream = arg.resource != null ? ModResourceOpener.open(arg.resource) : Files.newInputStream(arg.file);
            ImageInputStream imageInputStream = inputStream == null ? null : ImageIO.createImageInputStream(inputStream);
         ) {
            if (imageInputStream == null) {
               return null;
            }

            Iterator iter = ImageIO.getImageReaders(imageInputStream);
            if (!iter.hasNext()) {
               return null;
            }

            ImageReader imageReader = (ImageReader)iter.next();

            try {
               imageReader.setInput(imageInputStream, true, true);
               int i2 = Math.max(1, Math.min(imageReader.getWidth(0) / i, imageReader.getHeight(0) / j));
               ImageReadParam imageReadParam = imageReader.getDefaultReadParam();
               imageReadParam.setSourceSubsampling(i2, i2, 0, 0);
               bufferedImage = imageReader.read(0, imageReadParam);
            } finally {
               imageReader.dispose();
            }
         }

         return bufferedImage;
      } catch (Exception exception) {
         return readImage(arg);
      }
   }

   private static BufferedImage composeFrame(BufferedImage bufferedImage, int i, int j, String string) {
      if (bufferedImage == null) {
         return null;
      } else {
         float f = (float)bufferedImage.getWidth() / bufferedImage.getHeight();
         float f2 = (float)i / j;
         boolean flag = string.equals("Fit") || string.equals("Auto") && f < f2 * 0.72F;
         BufferedImage bufferedImage2 = new BufferedImage(i, j, 1);
         Graphics2D graphics2D = bufferedImage2.createGraphics();
         qualityHints(graphics2D);
         drawCover(graphics2D, bufferedImage, i, j);
         if (flag) {
            BufferedImage bufferedImage3 = downscale(bufferedImage2, Math.max(1, i / 28), Math.max(1, j / 28));
            graphics2D.drawImage(bufferedImage3, 0, 0, i, j, null);
            graphics2D.setColor(new Color(0, 0, 0, 90));
            graphics2D.fillRect(0, 0, i, j);
            float f3 = Math.min((float)i / bufferedImage.getWidth(), (float)j / bufferedImage.getHeight());
            int i2 = Math.round(bufferedImage.getWidth() * f3);
            int i3 = Math.round(bufferedImage.getHeight() * f3);
            graphics2D.drawImage(downscale(bufferedImage, i2, i3), (i - i2) / 2, (j - i3) / 2, null);
         }

         graphics2D.dispose();
         return bufferedImage2;
      }
   }

   private static void drawCover(Graphics2D graphics2D, BufferedImage bufferedImage, int i, int j) {
      float f = Math.max((float)i / bufferedImage.getWidth(), (float)j / bufferedImage.getHeight());
      int i2 = Math.max(i, Math.round(bufferedImage.getWidth() * f));
      int i3 = Math.max(j, Math.round(bufferedImage.getHeight() * f));
      graphics2D.drawImage(downscale(bufferedImage, i2, i3), (i - i2) / 2, (j - i3) / 2, null);
   }

   private static BufferedImage downscale(BufferedImage bufferedImage, int i, int j) {
      BufferedImage bufferedImage2 = bufferedImage;
      int i2 = bufferedImage.getWidth();

      int i3;
      for (i3 = bufferedImage.getHeight(); i2 / 2 >= i && i3 / 2 >= j; bufferedImage2 = scaleTo(bufferedImage2, i2, i3)) {
         i2 /= 2;
         i3 /= 2;
      }

      return i2 == i && i3 == j ? bufferedImage2 : scaleTo(bufferedImage2, i, j);
   }

   private static BufferedImage scaleTo(BufferedImage bufferedImage, int i, int j) {
      BufferedImage bufferedImage2 = new BufferedImage(Math.max(1, i), Math.max(1, j), 1);
      Graphics2D graphics2D = bufferedImage2.createGraphics();
      qualityHints(graphics2D);
      graphics2D.drawImage(bufferedImage, 0, 0, bufferedImage2.getWidth(), bufferedImage2.getHeight(), null);
      graphics2D.dispose();
      return bufferedImage2;
   }

   private static void qualityHints(Graphics2D graphics2D) {
      graphics2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      graphics2D.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
   }

   public static synchronized void shutdown() {
      if (currentTexture != null) {
         try {
            currentTexture.close();
         } catch (Throwable ignored) {
         }
         currentTexture = null;
      }
      for (RetiredTexture retired : RETIRED) {
         try {
            retired.image.close();
         } catch (Throwable ignored) {
         }
      }
      RETIRED.clear();
      ALL_ENTRIES.clear();
      scanned = false;
      pendingLoad = null;
      pendingKey = null;
      wantedKey = null;
      LOAD_EXECUTOR.shutdownNow();
      THUMB_EXECUTOR.shutdownNow();
   }

   private static void retire(GpuImage arg) {
      RETIRED.add(new RetiredTexture(arg, FrameClock.frame()));
   }

   private static void releaseOld() {
      long l = FrameClock.frame();
      RETIRED.removeIf(arg -> {
         if (l - arg.retiredAtFrame > 2L) {
            arg.image.close();
            return true;
         } else {
            return false;
         }
      });
   }
}
