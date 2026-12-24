package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.render.TargetESP;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class EspPerfBenchmark {
   private static final String[] modules = new String[]{
      "TargetESP",
      "ItemESP",
      "Nametags",
      "Predictions",
      "Arrows",
      "BlockOutline",
      "BlockESP",
      "PlayerESP",
      "TransparentFriends",
      "JumpCircles",
      "SoulESP",
      "ShaderHands",
      "ViewModel",
      "HitColor",
      "ChatTweaks",
      "ShulkerPreview"
   };
   private static final String[][] combos = new String[][]{
      new String[0],
      {"PlayerESP"},
      {"PlayerESP"},
      new String[0],
      {"PlayerESP"},
      {"PlayerESP"},
      new String[0],
      {"PlayerESP", "Nametags"},
      modules,
      new String[0]
   };
   private static final Set<Integer> noScissorCases = Set.of(2, 5);
   private static final Set<Integer> vanillaOutlineCases = Set.of();
   private static final int caseTicks = 100;
   private static final List<Entity> fakePlayers = new ArrayList<>();
   private static long frames;
   private static long startNanos;
   private static boolean hookRegistered;

   private EspPerfBenchmark() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      if (i == 1) {
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "time set 6000");
         arg.player.setYRot(0.0F);
         arg.player.setXRot(10.0F);

         for (int i2 = 0; i2 < 14; i2++) {
            double d = i2 * 0.45;
            fakePlayers.add(spawnPlayer(arg, "P" + i2, 25.0 + i2 * 1.5 * Math.cos(d), 6.0 * Math.sin(d)));
         }

         FriendList.add("P3");
         TargetESP.onAttack(fakePlayers.get(0));

         for (int i3 = 0; i3 < 8; i3++) {
            sendCommand(
               arg,
               "summon minecraft:item ~"
                  + (i3 - 4)
                  + " ~0.5 ~"
                  + (5 + i3 % 3)
                  + " {Item:{id:\"minecraft:diamond\",count:"
                  + (i3 + 1)
                  + "},PickupDelay:32767}"
            );
         }

         sendCommand(arg, "fill ~-6 ~-3 ~8 ~6 ~-1 ~14 minecraft:diamond_ore");
         arg.player.getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 16));
         arg.player.getInventory().setSelectedSlot(0);
         arg.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
         if (!hookRegistered) {
            hookRegistered = true;
            HudRenderCallback.EVENT.register((HudRenderCallback)(argx, arg2) -> frames++);
         }
      }

      if (i > 20 && i <= 20 + 100 * combos.length) {
         int i4 = (i - 21) / 100;
         int i5 = (i - 21) % 100;
         if (i5 == 0) {
            List list = List.of(combos[i4]);
            boolean flag = !list.isEmpty();
            EntityFxRenderer.noScissor = noScissorCases.contains(i4);
            EntityFxRenderer.devMode = vanillaOutlineCases.contains(i4) ? 1 : (noScissorCases.contains(i4) ? 2 : 0);

            for (String text : modules) {
               Module module2 = module.getByName(text);
               if (module2 != null) {
                  module2.setEnabled(list.contains(text));
               }
            }

            if (flag && arg.player.onGround()) {
               arg.player.jumpFromGround();
            }
         } else if (i5 == 20) {
            frames = 0L;
            startNanos = System.nanoTime();
            if (i4 == 1 || i4 == 2) {
               Screenshot.grab(
                  arg.gameDirectory, "jldlc-perf-esp-" + i4 + ".png", arg.getMainRenderTarget(), 1, argx -> {}
               );
            }
         } else if (i5 == 99) {
            double d2 = (System.nanoTime() - startNanos) / 1.0E9;
            String text3 = combos[i4].length == 0
               ? "off"
               : (
                  combos[i4] == modules
                     ? "all"
                     : String.join("+", combos[i4])
                        + (noScissorCases.contains(i4) ? " (old way)" : "")
                        + (vanillaOutlineCases.contains(i4) ? " (vanilla outline only)" : "")
               );
            System.out
               .println(
                  "perf "
                     + text3
                     + ": "
                     + String.format(Locale.ROOT, "%.2f", d2 * 1000.0 / Math.max(1L, frames))
                     + " ms/frame ("
                     + Math.round(frames / d2)
                     + " fps)"
               );
         }
      }

      if (i <= 20 + 100 * combos.length) {
         return false;
      } else {
         EntityFxRenderer.noScissor = false;
         EntityFxRenderer.devMode = 0;

         for (String text2 : modules) {
            Module module3 = module.getByName(text2);
            if (module3 != null) {
               module3.setEnabled(false);
            }
         }

         for (Entity entity : fakePlayers) {
            arg.level.removeEntity(entity.getId(), RemovalReason.DISCARDED);
         }

         fakePlayers.clear();
         FriendList.remove("P3");
         sendCommand(arg, "kill @e[type=item]");
         sendCommand(arg, "fill ~-6 ~-3 ~8 ~6 ~-1 ~14 minecraft:stone");
         return true;
      }
   }

   private static Entity spawnPlayer(Minecraft arg, String string, double d, double e) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player.position().add(-e, 0.0, d);
      otherClientPlayer.snapTo(vec.x, arg.player.getY(), vec.z, 180.0F, 0.0F);
      otherClientPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
      otherClientPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
