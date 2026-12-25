package jldlc.internal;

import java.awt.Color;
import java.util.ArrayList;

public final class MenuBackground {
   private static final MenuBackground[] VALUES;
   public static final MenuBackground DEFAULT;
   private static MenuBackground selected;
   public final String key;
   private final String titleEn;
   private final String titleRu;
   public final int accent;
   public final MenuParticles particles;
   public final int tint;
   public final int fill;
   public final boolean light;
   private int index;

   private MenuBackground(String string, String string2, String string3, int i, MenuParticles arg, int j, int k, boolean bl) {
      this.key = string;
      this.titleEn = string2;
      this.titleRu = string3;
      this.accent = i;
      this.particles = arg;
      this.tint = j;
      this.fill = k;
      this.light = bl;
   }

   public boolean logo() {
      return this.fill >= 0;
   }

   public String title() {
      return Localization.s(this.titleEn, this.titleRu);
   }

   public int ordinal() {
      return this.index;
   }

   public boolean isVideo() {
      return VideoWallpaper.is(this.key);
   }

   public static MenuBackground[] values() {
      return VALUES;
   }

   public static MenuBackground selected() {
      return selected;
   }

   public static void select(MenuBackground arg) {
      selected = arg;
   }

   public static void load(String string) {
      MenuBackground kbs2 = byKey(string);
      if (kbs2 != null) {
         selected = kbs2;
      }
   }

   public static MenuBackground byKey(String string) {
      for (MenuBackground kbs2 : VALUES) {
         if (kbs2.key.equals(string)) {
            return kbs2;
         }
      }

      return null;
   }

   static String resource(String string) {
      return VideoWallpaper.is(string)
         ? VideoWallpaper.poster(string.substring("video:".length()))
         : "/jldlc/menu/" + string + ".jpg";
   }

   private static int vividColor(int i) {
      float[] fs = Color.RGBtoHSB(i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF, null);
      float f = Math.max(0.32F, Math.min(0.62F, fs[1]));
      return Color.HSBtoRGB(fs[0], f, 1.0F) & 16777215;
   }

   static {
      ArrayList list = new ArrayList();
      list.add(
         new MenuBackground(
            "video:jl-dark",
            "Jldlc Black",
            "Jldlc Чёрная",
            14476012,
            MenuParticles.SILVER,
            16777215,
            263430,
            false
         )
      );
      list.add(
         new MenuBackground(
            "video:jl-light",
            "Jldlc White",
            "Jldlc Белая",
            2764342,
            MenuParticles.INK,
            16777215,
            15658989,
            true
         )
      );
      Object[][] objs = new Object[][]{
         {"sparkle", "Sparkle", "Спаркл", 15231626, MenuParticles.MOTES},
         {
               "cherry",
               "Cherry Leaves",
               "Вишнёвые листья",
               15771864,
               MenuParticles.PETALS
         },
         {
               "autumn-cats",
               "Autumn Cats",
               "Осенние котики",
               15764026,
               MenuParticles.LEAVES
         },
         {
               "castle",
               "Castle in the Clouds",
               "Замок в облаках",
               8370408,
               MenuParticles.MOTES
         },
         {"snow", "Falling Snow", "Снегопад", 11131391, MenuParticles.MOTES},
         {"hsr-sky", "Sky Meadow", "Небесный луг", 7321328, MenuParticles.PETALS},
         {"flowers", "Girl with Flowers", "Девушка с цветами", 15254138, MenuParticles.MOTES},
         {"elf", "Dark Elf", "Тёмная эльфийка", 11570431, MenuParticles.FIREFLIES},
         {
               "samurai",
               "Wandering Samurai",
               "Странствующий самурай",
               14700624,
               MenuParticles.MOTES
         },
         {"farm", "Sunset Farm", "Ферма на закате", 15904842, MenuParticles.MOTES}
      };

      for (Object[] objs2 : objs) {
         list.add(new MenuBackground("video:" + objs2[0], (String)objs2[1], (String)objs2[2], vividColor((Integer)objs2[3]), (MenuParticles)objs2[4], 16777215, -1, false));
      }

      list.add(
         new MenuBackground(
            "furry-cherry",
            "Furry in Cherry Forest",
            "Фурри в вишневом лесу",
            vividColor(0xE985AB),
            MenuParticles.PETALS,
            16777215,
            -1,
            false
         )
      );
      VALUES = (MenuBackground[])list.toArray(new MenuBackground[0]);
      int i = 0;

      while (i < VALUES.length) {
         VALUES[i].index = i++;
      }

      DEFAULT = VALUES[0];
      selected = DEFAULT;
   }
}
