package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.EndMain;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class EntityFxSelfTest {
   private static final List<Entity> spawned = new ArrayList<>();
   private static final String[] MODULES = new String[]{
      "PlayerESP",
      "TransparentFriends",
      "ShowInvisible",
      "ShaderHands"
   };
   private static int frames;
   private static int lastPhaseFrames;
   private static int phase;
   private static boolean hooked;

   private EntityFxSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      if (!hooked) {
         hooked = true;
         WorldRenderEvents.END_MAIN.register((EndMain)worldRenderContext -> frames++);
      }

      if (i >= 40 && frames - lastPhaseFrames >= 6) {
         lastPhaseFrames = frames;
         switch (phase++) {
            case 0:
               aim(arg, 0.0F, 8.0F);
               arg.player.getInventory().setSelectedSlot(0);
               arg.player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
               spawned.add(spawnPlayer(arg, "Enemy", 5.0, 1.8, false));
               spawned.add(spawnPlayer(arg, "Kolya", 4.0, -0.6, false));
               spawned.add(spawnPlayer(arg, "Behind", 7.0, -0.9, false));
               spawned.add(spawnPlayer(arg, "Ghost", 6.0, 3.6, true));
               spawned.add(spawnPlayer(arg, "Walled", 10.0, -4.5, false));
               FriendList.add("Kolya");
               break;
            case 1:
               snap(arg, "pfx-plain");
               setEnabled(module, "PlayerESP", true);
               break;
            case 2:
               snap(arg, "pfx-esp-outline");
               Module module3 = module.getByName("PlayerESP");
               setNumber(module3, "Glow", 1.0);
               setNumber(module3, "Glow size", 1.0);
               setNumber(module3, "Fill", 0.3);
               setNumber(module3, "Width", 3.0);
               break;
            case 3:
               snap(arg, "pfx-esp-strong");
               ((EnumSetting)setting(module.getByName("PlayerESP"), "Mode")).set("Box");
               break;
            case 4:
               snap(arg, "pfx-esp-box");
               setEnabled(module, "PlayerESP", false);
               setEnabled(module, "TransparentFriends", true);
               break;
            case 5:
               snap(arg, "pfx-friend-60");
               setNumber(module.getByName("TransparentFriends"), "Transparency", 1.0);
               break;
            case 6:
               snap(arg, "pfx-friend-100");
               setNumber(module.getByName("TransparentFriends"), "Transparency", 0.0);
               break;
            case 7:
               snap(arg, "pfx-friend-0");
               setNumber(module.getByName("TransparentFriends"), "Transparency", 0.6);
               setEnabled(module, "ShowInvisible", true);
               break;
            case 8:
               snap(arg, "pfx-invisible");
               Module module2 = module.getByName("PlayerESP");
               ((EnumSetting)setting(module2, "Mode")).set("Outline");
               setNumber(module2, "Glow", 0.5);
               setNumber(module2, "Glow size", 0.5);
               setNumber(module2, "Fill", 0.1);
               setNumber(module2, "Width", 1.5);
               setEnabled(module, "PlayerESP", true);
               break;
            case 9:
               snap(arg, "pfx-all");
               setEnabled(module, "ShaderHands", true);
               break;
            case 10:
               snap(arg, "pfx-hands");
               break;
            default:
               for (String text : MODULES) {
                  setEnabled(module, text, false);
               }

               for (Entity entity : spawned) {
                  arg.level.removeEntity(entity.getId(), RemovalReason.DISCARDED);
               }

               spawned.clear();
               FriendList.remove("Kolya");
               arg.player.getInventory().setItem(0, ItemStack.EMPTY);
               HudManager.TARGET.enabled.set(true);
               return true;
         }

         return false;
      } else {
         if (i == 1) {
            setup(arg, module);
         }

         return false;
      }
   }

   private static void setup(Minecraft arg, ModuleManager moduleManager) {
      for (String text : MODULES) {
         setEnabled(moduleManager, text, false);

         for (Setting setting : moduleManager.getByName(text).getSettings()) {
            if (setting instanceof NumberSetting numberSetting) {
               numberSetting.reset();
            } else if (setting instanceof EnumSetting enumSetting) {
               enumSetting.reset();
            }
         }
      }

      command(arg, "gamemode creative");
      command(arg, "time set 6000");
      command(arg, "weather clear");
      command(arg, "fill ~-6 ~ ~2 ~6 ~3 ~14 minecraft:air");
      command(arg, "fill ~3 ~ ~8 ~6 ~2 ~8 minecraft:stone");
      HudManager.TARGET.enabled.set(false);
   }

   private static void setEnabled(ModuleManager moduleManager, String string, boolean bl) {
      moduleManager.getByName(string).setEnabled(bl);
   }

   private static void setNumber(Module module, String string, double d) {
      ((NumberSetting)setting(module, string)).set(d);
   }

   private static Setting setting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void aim(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
   }

   private static Player spawnPlayer(Minecraft arg, String string, double d, double e, boolean bl) {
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

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snap(Minecraft arg, String string) {
      System.out
         .println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
