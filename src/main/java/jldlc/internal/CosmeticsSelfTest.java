package jldlc.internal;

import jldlc.cosmetic.CosmeticItem;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.net.PartyManager;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.CameraType;

public final class CosmeticsSelfTest {
   private static final String[][] OUTFITS = new String[][]{
      {"aurora_wings", "crown_hat", "cat_pet"},
      {"phoenix_wings", "horns_hat", "spark_pet"},
      {"frost_wings", "neko_ears", "kitsune_pet"},
      {"demon_wings", "witch_hat", "drone_pet"},
      {"cyber_wings", "headset_hat", "whale_pet"},
      {"void_wings", "halo_hat", "ghost_pet"},
      {
            "sakura_wings",
            "flower_crown",
            "owl_pet",
            "cat_pack"
      },
      {"angel_wings", "top_hat", "slime_pet"},
      {"jetpack", "fox_mask", "jelly_pet"},
      {"cat_pack", "neko_ears", "dragon_pet"},
      {"adventure_pack", "crown_hat"},
      {"twin_katanas", "horns_hat"},
      {"aurora_cape", "crown_hat"},
      {"nebula_cape", "witch_hat"}
   };
   private static final String REMOTE_BOT_COSMETICS = "wings:demon_wings,pet:dragon_pet,hat:horns_hat,back:jetpack";
   private static final int fkp = 60;
   private static double homeX;
   private static double homeY;
   private static double homeZ;
   private static boolean partyOk;
   private static boolean remoteOk;
   private static final int fkv = 50;
   private static final String AVATAR_ENV = System.getenv("JLDLC_COS_AV");

   private CosmeticsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      if (i == 1) {
         command(arg, "gamemode creative");
         command(arg, "time set 6000");
         command(arg, "weather clear");
         PartyManager.ENABLED.set(false);
         arg.options.hideGui = true;
         homeX = Math.floor(arg.player.getX()) + 0.5;
         homeY = Math.floor(arg.player.getY());
         homeZ = Math.floor(arg.player.getZ()) + 0.5;
         System.out.println("cosmetics loaded: " + Cosmetics.items().size());
      }

      byte b = 20;
      boolean flag = "avatar".equals(System.getenv("JLDLC_COS_ONLY"));
      int i2 = flag ? b : b + OUTFITS.length * 60;
      if (i >= b && i < i2) {
         int i3 = (i - b) / 60;
         int i4 = (i - b) % 60;
         aimCamera(arg, 30.0F, 8.0F);
         if (i4 == 0) {
            equip(OUTFITS[i3]);
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (i4 == 24) {
            snap(arg, "cos-" + String.format("%02d", i3) + "-back");
         }

         if (i4 == 26) {
            arg.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (i4 == 44) {
            snap(arg, "cos-" + String.format("%02d", i3) + "-front");
         }
      }

      if (i >= i2 && i < i2 + avatarPhaseTicks()) {
         avatarPhase(arg, i - i2);
      }

      if (flag && i == i2 + avatarPhaseTicks()) {
         arg.setScreen(null);
         Cosmetics.clearAll();
         System.out.println("cosmetics test avatar phase done");
         return true;
      } else {
         int i5 = i2 + avatarPhaseTicks();
         if (i == i5) {
            equip(
               new String[]{
                  "phoenix_wings",
                  "cat_pack",
                  "kitsune_pet",
                  "neko_ears"
               }
            );
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            aimCamera(arg, 30.0F, 8.0F);
         }

         if (i == i5 + 20) {
            snap(arg, "cos-idle");
            arg.options.keyUp.setDown(true);
         }

         if (i > i5 && i < i5 + 160) {
            aimCamera(arg, 30.0F, 8.0F);
         }

         if (i == i5 + 45) {
            snap(arg, "cos-walk");
            arg.player.setSprinting(true);
            arg.options.keySprint.setDown(true);
         }

         if (i == i5 + 70) {
            snap(arg, "cos-sprint");
            arg.options.keySprint.setDown(false);
            arg.player.setSprinting(false);
            arg.options.keyUp.setDown(false);
         }

         if (i == i5 + 90) {
            arg.options.keyJump.setDown(true);
         }

         if (i == i5 + 92) {
            arg.options.keyJump.setDown(false);
         }

         if (i == i5 + 95) {
            snap(arg, "cos-jump");
         }

         if (i == i5 + 110) {
            command(arg, String.format(Locale.ROOT, "tp @s %.1f %.1f %.1f", homeX, homeY + 9.0, homeZ));
         }

         if (i == i5 + 126) {
            snap(arg, "cos-fall");
         }

         if (i == i5 + 140) {
            arg.options.keyShift.setDown(true);
         }

         if (i == i5 + 155) {
            snap(arg, "cos-sneak");
            arg.options.keyShift.setDown(false);
         }

         if (i >= i5 + 160 && i < i5 + 175) {
            float f = 30.0F + (i - i5 - 160) * 9.0F;
            aimCamera(arg, f, 8.0F);
         }

         if (i == i5 + 172) {
            snap(arg, "cos-turn");
         }

         if (i == i5 + 180) {
            arg.options.setCameraType(CameraType.FIRST_PERSON);
            aimCamera(arg, 75.0F, 4.0F);
         }

         if (i == i5 + 200) {
            snap(arg, "cos-firstperson");
         }

         int i6 = i5 + 210;
         if (i == i6) {
            Cosmetics.clearAll();
            command(arg, String.format(Locale.ROOT, "tp @s %.1f %.1f %.1f 90 0", homeX, homeY, homeZ));
            double d = homeX - 3.5;
            double d2 = homeY;
            double d3 = homeZ;
            UUID uUID = arg.player.getUUID();
            arg.getSingleplayerServer().execute(() -> SparringBot.spawn(arg.getSingleplayerServer(), uUID, d, d2, d3));
         }

         if (i == i6 + 30) {
            partyOk = partyLookupOk();
            System.out
               .println(
                  "cosmetics status code '"
                     + Cosmetics.code()
                     + "', party lookup "
                     + PartyManager.cosmeticsOf("JldlcBot")
               );
         }

         if (i > i6 && i < i6 + 120) {
            aimCamera(arg, 90.0F, 6.0F);
         }

         if (i == i6 + 1) {
            arg.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (i == i6 + 70) {
            snap(arg, "cos-remote");
            remoteOk = remoteMotionOk(arg);
         }

         if (i == i6 + 75) {
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (i == i6 + 100) {
            snap(arg, "cos-remote-far");
         }

         int i7 = i6 + 120;
         if (i == i7) {
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            arg.options.hideGui = false;

            try {
               Field field2 = ClickGuiScreen.class.getDeclaredField("tabKey");
               field2.setAccessible(true);
               field2.set(null, "Cosmetics");
            } catch (Exception exception) {
               System.out.println("tab field: " + exception);
            }

            arg.setScreen(new ClickGuiScreen());
         }

         if (i == i7 + 30) {
            snap(arg, "cos-gui");
         }

         if (i >= i7 + 40) {
            arg.setScreen(null);
            List list = Cosmetics.items();
            boolean flag3 = !flagOf("jldlc.cosmetic.CosmeticGlow", "failed");
            boolean flag2 = list.size() >= 30 && partyOk && remoteOk && flag3;
            System.out
               .println(
                  "cosmetics test "
                     + (flag2 ? "PASS" : "FAIL")
                     + " ("
                     + list.size()
                     + " items, party "
                     + partyOk
                     + ", remote "
                     + remoteOk
                     + ", glow "
                     + flag3
                     + ")"
               );
            Cosmetics.clearAll();
            PartyManager.ENABLED.set(true);
            return true;
         } else {
            return false;
         }
      }
   }

   private static int avatarCount() {
      return AVATAR_ENV != null ? 1 : 24;
   }

   private static int avatarPhaseTicks() {
      return avatarCount() * 50 + 240;
   }

   private static void avatarPhase(Minecraft arg, int i) {
      List list = AVATAR_ENV != null && Cosmetics.get(AVATAR_ENV) != null ? List.of(Cosmetics.get(AVATAR_ENV)) : Cosmetics.ofSlot("avatar");
      int i2 = i / 50;
      int i3 = i % 50;
      if (i2 < avatarCount()) {
         if (i2 < list.size()) {
            aimCamera(arg, 30.0F, 8.0F);
            if (i3 == 0) {
               equip(new String[]{((CosmeticItem)list.get(i2)).id});
               arg.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }

            if (i3 == 18) {
               snap(arg, "cos-av-" + ((CosmeticItem)list.get(i2)).id + "-front");
               arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }

            if (i3 == 36) {
               snap(arg, "cos-av-" + ((CosmeticItem)list.get(i2)).id + "-back");
            }
         }
      } else {
         String text = AVATAR_ENV != null ? AVATAR_ENV : "rhino_girl";
         int i4 = i - avatarCount() * 50;
         if (i4 == 0) {
            equip(new String[]{text});
            command(arg, "item replace entity @s weapon.mainhand with diamond_sword");
            arg.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (i4 >= 0 && i4 < 200) {
            aimCamera(arg, 30.0F, 8.0F);
         }

         if (i4 == 14) {
            snap(arg, "cos-av-hero-sword");
            arg.options.keyUp.setDown(true);
         }

         if (i4 == 34) {
            snap(arg, "cos-av-hero-walk");
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (i4 == 50) {
            snap(arg, "cos-av-hero-walk-back");
            arg.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            arg.player.setSprinting(true);
            arg.options.keySprint.setDown(true);
         }

         if (i4 == 72) {
            snap(arg, "cos-av-hero-sprint");
            arg.options.keySprint.setDown(false);
            arg.player.setSprinting(false);
            arg.options.keyUp.setDown(false);
         }

         if (i4 == 84) {
            arg.player.swing(InteractionHand.MAIN_HAND);
         }

         if (i4 == 86) {
            snap(arg, "cos-av-hero-swing");
            arg.options.keyShift.setDown(true);
         }

         if (i4 == 96) {
            snap(arg, "cos-av-hero-sneak");
            arg.options.keyShift.setDown(false);
            arg.options.keyJump.setDown(true);
         }

         if (i4 == 98) {
            arg.options.keyJump.setDown(false);
         }

         if (i4 == 101) {
            snap(arg, "cos-av-hero-jump");
            command(arg, "gamemode survival");
            command(arg, "damage @s 1 minecraft:generic");
         }

         if (i4 == 103) {
            snap(arg, "cos-av-hero-hurt");
            command(arg, "gamemode creative");
         }

         if (i4 == 104) {
            equip(new String[]{text, "angel_wings"});
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (i4 == 124) {
            snap(arg, "cos-av-hero-wings");
            equip(new String[]{text});
            arg.options.hideGui = false;
            arg.setScreen(new InventoryScreen(arg.player));
         }

         if (i4 == 150) {
            snap(arg, "cos-av-hero-inventory");
            arg.setScreen(null);
            arg.options.hideGui = true;
            equip(new String[]{"ender_girl"});
            arg.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            arg.options.keyUp.setDown(true);
            arg.player.setSprinting(true);
            arg.options.keySprint.setDown(true);
         }

         if (i4 == 176) {
            snap(arg, "cos-av-sprint-ender");
            arg.options.keySprint.setDown(false);
            arg.player.setSprinting(false);
            arg.options.keyUp.setDown(false);
            command(arg, "item replace entity @s weapon.mainhand with air");
         }
      }
   }

   private static void equip(String[] strings) {
      Cosmetics.clearAll();

      for (String text : strings) {
         CosmeticItem cosmeticItem = Cosmetics.get(text);
         if (cosmeticItem != null) {
            Cosmetics.toggle(cosmeticItem);
         } else {
            System.out.println("cosmetic missing " + text);
         }
      }
   }

   private static boolean partyLookupOk() {
      try {
         Field field = PartyManager.class.getDeclaredField("code");
         Field field2 = PartyManager.class.getDeclaredField("partyId");
         Field field3 = PartyManager.class.getDeclaredField("MEMBERS");
         field.setAccessible(true);
         field2.setAccessible(true);
         field3.setAccessible(true);
         field.set(null, "MEMEME");
         field2.set(null, "test-party");
         List list = (List)field3.get(null);
         list.clear();
         PartyMemberInfo ubm2 = new PartyMemberInfo();
         ubm2.code = "MEMEME";
         ubm2.name = Minecraft.getInstance().getUser().getName();
         ubm2.online = true;
         list.add(ubm2);
         PartyMemberInfo ubm3 = new PartyMemberInfo();
         ubm3.code = "BOTBOT";
         ubm3.name = "JldlcBot";
         ubm3.online = true;
         ubm3.cosmetics = "wings:demon_wings,pet:dragon_pet,hat:horns_hat,back:jetpack";
         list.add(ubm3);
         return "wings:demon_wings,pet:dragon_pet,hat:horns_hat,back:jetpack"
               .equals(PartyManager.cosmeticsOf("JldlcBot"))
            && PartyManager.cosmeticsOf("Nobody") == null;
      } catch (Exception exception) {
         System.out.println("party inject failed: " + exception);
         return false;
      }
   }

   private static boolean remoteMotionOk(Minecraft arg) {
      try {
         Entity entity = arg.level.getEntity(SparringBot.spawned);
         Field field = Cosmetics.class.getDeclaredField("MOTIONS");
         field.setAccessible(true);
         Map map = (Map)field.get(null);
         boolean flag = entity != null && map.containsKey(entity.getId());
         System.out
            .println(
               "cosmetics remote bot "
                  + (entity == null ? "missing" : entity.getName().getString())
                  + " motion "
                  + flag
            );
         return flag;
      } catch (Exception exception) {
         System.out.println("motion check failed: " + exception);
         return false;
      }
   }

   private static boolean flagOf(String string, String string2) {
      try {
         Field field = Class.forName(string).getDeclaredField(string2);
         field.setAccessible(true);
         return field.getBoolean(null);
      } catch (Exception exception) {
         return true;
      }
   }

   private static void aimCamera(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
      arg.player.setYBodyRot(f);
      arg.player.yBodyRotO = f;
      arg.player.setYHeadRot(f);
   }

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snap(Minecraft arg, String string) {
      System.out.println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
