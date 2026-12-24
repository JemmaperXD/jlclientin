package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.render.SoulESP;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class RenderFxSelfTest {
   private static final List<Entity> fakePlayers = new ArrayList<>();
   private static final String[] outlineModes = new String[]{"Box", "Corners", "Face"};
   private static final String[] circleThemes = new String[]{
      "Ring",
      "Lightning",
      "Winter",
      "Lava",
      "Cosmos",
      "Aurora",
      "Ocean",
      "Neon",
      "Sakura"
   };
   private static final String[] espModes = new String[]{"Outline", "Box"};

   private RenderFxSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      if (i == 1) {
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "time set 6000");
         sendCommand(arg, "weather clear");
         sendCommand(arg, "setblock ~ ~ ~3 minecraft:stone");
         sendCommand(arg, "setblock ~1 ~ ~3 minecraft:stone");
         HudManager.TARGET.enabled.set(false);
      }

      if (i == 6) {
         lookAt(
            arg,
            new Vec3(
               Math.floor(arg.player.getX()) + 0.5,
               Math.floor(arg.player.getY()) + 0.7,
               Math.floor(arg.player.getZ()) + 3.5
            )
         );
         setModuleEnabled(module, "BlockOutline", true);
      }

      for (int i2 = 0; i2 < outlineModes.length; i2++) {
         int i3 = 10 + i2 * 10;
         if (i == i3) {
            setEnumSetting(module, "BlockOutline", "Mode", outlineModes[i2]);
         } else if (i == i3 + 8) {
            screenshot(arg, "fx-outline-" + outlineModes[i2].toLowerCase());
         }
      }

      byte b = 100;
      if (i == b) {
         setModuleEnabled(module, "BlockOutline", false);
         sendCommand(arg, "setblock ~ ~ ~3 minecraft:air");
         sendCommand(arg, "setblock ~1 ~ ~3 minecraft:air");
         arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         setLook(arg, 0.0F, 35.0F);
         setModuleEnabled(module, "JumpCircles", true);
      }

      for (int i7 = 0; i7 < circleThemes.length; i7++) {
         int i4 = b + 4 + i7 * 16;
         if (i == i4) {
            setEnumSetting(module, "JumpCircles", "Theme", circleThemes[i7]);
            if (arg.player.onGround()) {
               arg.player.jumpFromGround();
            }
         } else if (i == i4 + 7) {
            screenshot(arg, "fx-circle-" + circleThemes[i7].toLowerCase());
         }
      }

      int i8 = b + 4 + circleThemes.length * 16 + 4;
      if (i == i8) {
         setModuleEnabled(module, "JumpCircles", false);
         arg.options.setCameraType(CameraType.FIRST_PERSON);
         setLook(arg, 0.0F, -10.0F);
         Module module3 = module.getByName("SoulESP");
         ((BoolSetting)findSetting(module3, "Mobs")).set(true);
         module3.setEnabled(true);
         sendCommand(
            arg,
            "summon minecraft:zombie ~ ~ ~5 {NoAI:1b,Silent:1b,equipment:{mainhand:{id:\"minecraft:totem_of_undying\",count:1}}}"
         );
      }

      if (i == i8 + 10) {
         Zombie zombie2 = findNearestZombie(arg);
         System.out.println("fx soul: zombie " + (zombie2 != null));
         if (zombie2 != null) {
            SoulESP.onAttack(zombie2);
         }

         sendCommand(arg, "damage @e[type=minecraft:zombie,limit=1,sort=nearest] 100");
      }

      if (i == i8 + 24) {
         screenshot(arg, "fx-soul-totem");
      }

      if (i == i8 + 40) {
         sendCommand(arg, "kill @e[type=minecraft:zombie]");
      }

      if (i == i8 + 56) {
         screenshot(arg, "fx-soul-kill");
      }

      int i9 = i8 + 80;
      if (i == i9) {
         setModuleEnabled(module, "SoulESP", false);
         setLook(arg, 0.0F, 6.0F);
         fakePlayers.add(spawnFakePlayer(arg, "Dream", 4.0, 0.0, false));
         fakePlayers.add(spawnFakePlayer(arg, "Kolya", 6.0, 3.0, false));
         fakePlayers.add(spawnFakePlayer(arg, "Far", 14.0, -5.0, false));
         FriendList.add("Kolya");
         setModuleEnabled(module, "PlayerESP", true);
      }

      for (int i5 = 0; i5 < espModes.length; i5++) {
         int i6 = i9 + 2 + i5 * 8;
         if (i == i6) {
            setEnumSetting(module, "PlayerESP", "Mode", espModes[i5]);
         } else if (i == i6 + 6) {
            screenshot(arg, "fx-esp-" + espModes[i5].toLowerCase());
         }
      }

      int i10 = i9 + 2 + espModes.length * 8 + 2;
      if (i == i10) {
         setModuleEnabled(module, "PlayerESP", false);
         setModuleEnabled(module, "TransparentFriends", true);
      }

      if (i == i10 + 6) {
         screenshot(arg, "fx-friend-ghost");
      }

      if (i == i10 + 7) {
         setModuleEnabled(module, "TransparentFriends", false);
         FriendList.remove("Kolya");
         fakePlayers.get(0).setInvisible(true);
         setModuleEnabled(module, "ShowInvisible", true);
      }

      if (i == i10 + 13) {
         screenshot(arg, "fx-show-invisible");
      }

      int i11 = i10 + 16;
      if (i == i11) {
         setModuleEnabled(module, "ShowInvisible", false);

         for (Entity entity : fakePlayers) {
            removeEntity(arg, entity);
         }

         fakePlayers.clear();
         sendCommand(arg, "fill ~-3 ~ ~4 ~3 ~3 ~4 minecraft:stone");
         sendCommand(arg, "setblock ~ ~ ~7 minecraft:diamond_ore");
         sendCommand(arg, "setblock ~1 ~ ~7 minecraft:diamond_ore");
         sendCommand(arg, "setblock ~ ~1 ~7 minecraft:diamond_ore");
         sendCommand(arg, "setblock ~ ~ ~8 minecraft:diamond_ore");
         sendCommand(arg, "setblock ~-2 ~1 ~8 minecraft:gold_ore");
         sendCommand(arg, "setblock ~2 ~ ~9 minecraft:chest");
         sendCommand(arg, "setblock ~-1 ~ ~10 minecraft:ancient_debris");
         setLook(arg, 0.0F, 5.0F);
      }

      if (i == i11 + 4) {
         setModuleEnabled(module, "BlockESP", true);
      }

      if (i == i11 + 14) {
         screenshot(arg, "fx-block-esp");
      }

      if (i == i11 + 15) {
         setEnumSetting(module, "BlockESP", "Mode", "Corners");
      }

      if (i == i11 + 22) {
         screenshot(arg, "fx-block-esp-corners");
      }

      int i12 = i11 + 26;
      if (i == i12) {
         setModuleEnabled(module, "BlockESP", false);
         openGuiTab(arg, "Render");
      }

      if (i == i12 + 12) {
         Module module4 = module.getByName("BlockESP");
         Method method = ClickGuiScreen.class.getDeclaredMethod("openPicker", SetSetting.class);
         method.setAccessible(true);
         method.invoke(arg.screen, (SetSetting)findSetting(module4, "Blocks"));
      }

      if (i == i12 + 22) {
         screenshot(arg, "fx-picker");
      }

      if (i == i12 + 23) {
         typeChars(arg.screen, "diamond");
      }

      if (i == i12 + 30) {
         screenshot(arg, "fx-picker-search");
      }

      if (i == i12 + 31) {
         pressKey(arg.screen, 256);
         pressKey(arg.screen, 256);
      }

      if (i == i12 + 38) {
         screenshot(arg, "fx-picker-closed");
         arg.setScreen(null);
      }

      int i13 = i12 + 42;
      if (i == i13) {
         sendCommand(arg, "fill ~-3 ~ ~4 ~3 ~3 ~4 minecraft:air");
         setLook(arg, 0.0F, 10.0F);
         arg.player.getInventory().setSelectedSlot(0);
         arg.player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
         arg.player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
         screenshot(arg, "fx-hands-plain");
      }

      if (i == i13 + 2) {
         setModuleEnabled(module, "ShaderHands", true);
      }

      if (i == i13 + 10) {
         screenshot(arg, "fx-hands-aura");
      }

      int i14 = i13 + 14;
      if (i == i14) {
         setModuleEnabled(module, "ShaderHands", false);
         Module module2 = module.getByName("ViewModel");
         ((NumberSetting)findSetting(module2, "X")).set(-0.15);
         ((NumberSetting)findSetting(module2, "Z")).set(0.2);
         ((NumberSetting)findSetting(module2, "Turn Y")).set(-25.0);
         ((NumberSetting)findSetting(module2, "Size")).set(0.8);
         module2.setEnabled(true);
      }

      if (i == i14 + 6) {
         screenshot(arg, "fx-viewmodel");
      }

      if (i == i14 + 7) {
         setModuleEnabled(module, "ViewModel", false);
      }

      int i15 = i14 + 16;
      if (i == i15) {
         arg.player.getInventory().setItem(0, new ItemStack(Items.MACE));
         arg.player.resetOnlyAttackStrengthTicker();
      }

      if (i == i15 + 4) {
         screenshot(arg, "fx-mace-recharge");
      }

      if (i == i15 + 5) {
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "effect give @s minecraft:resistance 30 10 true");
         sendCommand(arg, "tp @s ~ ~9 ~");
      }

      if (i == i15 + 20) {
         screenshot(arg, "fx-mace-smash");
      }

      if (i >= i15 + 40) {
         sendCommand(arg, "gamemode creative");
         arg.player.getInventory().setItem(0, ItemStack.EMPTY);
         arg.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
         HudManager.TARGET.enabled.set(true);
         MenuSettingsStore.save();
         return true;
      } else {
         return false;
      }
   }

   private static Zombie findNearestZombie(Minecraft arg) {
      Zombie zombie = null;

      for (Entity entity : arg.level.entitiesForRendering()) {
         if (entity instanceof Zombie zombie2 && (zombie == null || zombie2.distanceToSqr(arg.player) < zombie.distanceToSqr(arg.player))) {
            zombie = zombie2;
         }
      }

      return zombie;
   }

   private static void setModuleEnabled(ModuleManager moduleManager, String string, boolean bl) {
      moduleManager.getByName(string).setEnabled(bl);
   }

   private static void setEnumSetting(ModuleManager moduleManager, String string, String string2, String string3) {
      ((EnumSetting)findSetting(moduleManager.getByName(string), string2)).set(string3);
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void setLook(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
   }

   private static void lookAt(Minecraft arg, Vec3 arg2) {
      Vec3 vec = arg2.subtract(arg.player.getEyePosition());
      setLook(
         arg,
         (float)Math.toDegrees(Math.atan2(-vec.x, vec.z)),
         (float)(-Math.toDegrees(Math.atan2(vec.y, Math.hypot(vec.x, vec.z))))
      );
   }

   private static Player spawnFakePlayer(Minecraft arg, String string, double d, double e, boolean bl) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player
         .position()
         .add(new Vec3(0.0, 0.0, 1.0).scale(d))
         .add(new Vec3(-1.0, 0.0, 0.0).scale(e));
      otherClientPlayer.snapTo(vec.x, arg.player.getY(), vec.z, 180.0F, 0.0F);
      otherClientPlayer.setYBodyRot(180.0F);
      otherClientPlayer.setYHeadRot(180.0F);
      otherClientPlayer.yBodyRotO = 180.0F;
      otherClientPlayer.yHeadRotO = 180.0F;
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
      otherClientPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
      otherClientPlayer.setInvisible(bl);
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static void removeEntity(Minecraft arg, Entity arg2) {
      if (arg2 != null) {
         arg.level.removeEntity(arg2.getId(), RemovalReason.DISCARDED);
      }
   }

   private static void openGuiTab(Minecraft arg, String string) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, string);

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field2 = ClickGuiScreen.class.getDeclaredField(text);
         field2.setAccessible(true);
         field2.setFloat(null, Float.NaN);
      }

      arg.setScreen(new ClickGuiScreen());
   }

   private static void pressKey(Screen arg, int i) {
      if (arg != null) {
         arg.keyPressed(new KeyEvent(i, 0, 0));
      }
   }

   private static void typeChars(Screen arg, String string) {
      if (arg != null) {
         for (char ch : string.toCharArray()) {
            arg.charTyped(new CharacterEvent(ch, 0));
         }
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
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
