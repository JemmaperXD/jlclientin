package jldlc.internal;

import jldlc.net.AvatarCache;
import jldlc.util.LoaderInfo;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class MenuAvatars {
   static final String[] IDS = new String[]{"pug", "cat", "monkey"};
   static final String OWN = "own";
   public static final String[] SLOTS = new String[]{
      "pug", "cat", "monkey", "own"
   };
   private static final int hib = 8;
   private static final Map<String, BufferedImage> imageCache = new HashMap<>();
   private static final Set<String> failedSlots = new HashSet<>();
   private static final Map<String, GpuImage> textureCache = new LinkedHashMap<>();
   private static final Map<GpuImage, Long> pendingClose = new LinkedHashMap<>();
   private static String selectedSlot = IDS[0];
   private static String ownEtag = "";
   private static int avatarVersion;
   private static boolean ownSeen;

   private MenuAvatars() {
   }

   public static String selected() {
      return selectedSlot;
   }

   public static void select(String string) {
      for (String text : SLOTS) {
         if (text.equals(string)) {
            selectedSlot = text;
         }
      }
   }

   static String seenOwn() {
      return ownEtag;
   }

   static void seenOwn(String string) {
      ownEtag = string == null ? "" : string;
      ownSeen = true;
   }

   public static boolean ownReady() {
      return AvatarCache.image() != null;
   }

   public static String label(String string) {
      return switch (string) {
         case "pug" -> Localization.s("Pug", "Мопсик");
         case "cat" -> Localization.s("Kitten", "Котик");
         case "own" -> ownReady()
            ? Localization.s("Yours", "Своя")
            : Localization.s(
               "Your own: TG bot → Profile → Avatar",
               "Своя: TG-бот → Профиль → Аватарка"
            );
         default -> Localization.s("Monkey", "Обезьянка");
      };
   }

   private static void refreshOwn() {
      AvatarCache.boot();
      int i = AvatarCache.version();
      if (i != avatarVersion) {
         avatarVersion = i;
         imageCache.remove("own");
         failedSlots.remove("own");
         Iterator iter = textureCache.entrySet().iterator();

         while (iter.hasNext()) {
            Entry entry = (Entry)iter.next();
            if (((String)entry.getKey()).startsWith("own@")) {
               pendingClose.put((GpuImage)entry.getValue(), FrameClock.frame());
               iter.remove();
            }
         }

         String text = AvatarCache.etag();
         if (ownSeen && ownReady() && !text.equals(ownEtag)) {
            ownEtag = text;
            selectedSlot = "own";
            MenuSettingsStore.saveLater();
         }
      }

      if (ownSeen && "own".equals(selectedSlot) && AvatarCache.known() && !ownReady()) {
         selectedSlot = IDS[0];
         MenuSettingsStore.saveLater();
      }
   }

   public static String windowsUser() {
      String text = System.getProperty("user.name");
      return text != null && !text.isBlank() ? text : "JldlcUser";
   }

   public static String account() {
      String text = LoaderInfo.login();
      return text.isEmpty() ? windowsUser() : text;
   }

   public static boolean drawSelected(GuiGraphics arg, float f, float g, float h) {
      return draw(arg, selectedSlot, f, g, h);
   }

   static boolean draw(GuiGraphics arg, String string, float f, float g, float h) {
      return draw(arg, string, f, g, h, h);
   }

   public static boolean draw(GuiGraphics arg, String string, float f, float g, float h, float i) {
      refreshOwn();
      GpuImage uok2 = textureFor(string, i);
      if (uok2 == null) {
         return false;
      } else {
         Draw2D.image(arg, uok2.view, f, g, h, h, h * 0.5F, -1);
         return true;
      }
   }

   private static GpuImage textureFor(String string, float f) {
      if (failedSlots.contains(string)) {
         return null;
      } else {
         Minecraft client = Minecraft.getInstance();
         float f2 = client.getWindow() != null ? Math.max(1, client.getWindow().getGuiScale()) : 2.0F;
         int i = Math.max(8, Math.min(256, Math.round(f * f2 * FontFace.renderScale())));
         String text = string + "@" + i;
         GpuImage uok2 = textureCache.get(text);
         if (uok2 != null) {
            return uok2;
         } else {
            try {
               BufferedImage bufferedImage = imageCache.get(string);
               if (bufferedImage == null && "own".equals(string)) {
                  bufferedImage = AvatarCache.image();
                  if (bufferedImage == null) {
                     return null;
                  }

                  imageCache.put(string, bufferedImage);
               }

               if (bufferedImage == null) {
                  try (InputStream inputStream = ModResourceOpener.open("/jldlc/avatars/" + string + ".png")) {
                     if (inputStream == null) {
                        throw new IllegalStateException(
                           "missing /jldlc/avatars/" + string + ".png"
                        );
                     }

                     bufferedImage = ImageIO.read(inputStream);
                  }

                  imageCache.put(string, bufferedImage);
               }

               uok2 = GpuImage.upload("avatar " + text, cropAndScale(bufferedImage, i), false);
            } catch (Throwable throwable) {
               failedSlots.add(string);
               System.out.println("avatar " + string + " unavailable: " + throwable);
               return null;
            }

            textureCache.put(text, uok2);

            while (textureCache.size() > 8) {
               Iterator iter = textureCache.entrySet().iterator();
               GpuImage uok3 = (GpuImage)((Entry)iter.next()).getValue();
               iter.remove();
               pendingClose.put(uok3, FrameClock.frame());
            }

            long l = FrameClock.frame();
            pendingClose.entrySet().removeIf(entry -> {
               if (l - entry.getValue() > 3L) {
                  entry.getKey().close();
                  return true;
               } else {
                  return false;
               }
            });
            return uok2;
         }
      }
   }

   private static BufferedImage cropAndScale(BufferedImage bufferedImage, int i) {
      int i2 = Math.min(bufferedImage.getWidth(), bufferedImage.getHeight());
      BufferedImage bufferedImage2 = new BufferedImage(i2, i2, 1);
      Graphics2D graphics2D = bufferedImage2.createGraphics();
      graphics2D.drawImage(bufferedImage, -(bufferedImage.getWidth() - i2) / 2, -(bufferedImage.getHeight() - i2) / 2, null);
      graphics2D.dispose();

      while (bufferedImage2.getWidth() / 2 >= i) {
         int i3 = bufferedImage2.getWidth() / 2;
         BufferedImage bufferedImage3 = new BufferedImage(i3, i3, 1);
         Graphics2D graphics2D2 = bufferedImage3.createGraphics();
         graphics2D2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         graphics2D2.drawImage(bufferedImage2, 0, 0, i3, i3, null);
         graphics2D2.dispose();
         bufferedImage2 = bufferedImage3;
      }

      if (bufferedImage2.getWidth() == i) {
         return bufferedImage2;
      } else {
         BufferedImage bufferedImage4 = new BufferedImage(i, i, 1);
         Graphics2D graphics2D3 = bufferedImage4.createGraphics();
         Image image = bufferedImage2.getScaledInstance(i, i, 16);
         graphics2D3.drawImage(image, 0, 0, null);
         graphics2D3.dispose();
         return bufferedImage4;
      }
   }
}
