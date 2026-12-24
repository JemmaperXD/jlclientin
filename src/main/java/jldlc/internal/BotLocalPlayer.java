package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.stats.StatsCounter;
import net.minecraft.client.resources.sounds.BubbleColumnAmbientSoundHandler;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class BotLocalPlayer extends LocalPlayer {
   private final BotClient eil;

   BotLocalPlayer(Minecraft arg, ClientLevel arg2, ClientPacketListener arg3, StatsCounter arg4, ClientRecipeBook arg5, Input arg6, boolean bl, BotClient arg7) {
      super(arg, arg2, arg3, arg4, arg5, arg6, bl);
      this.eil = arg7;
      this.removeAmbientHandlers();
   }

   private void removeAmbientHandlers() {
      for (Field field : LocalPlayer.class.getDeclaredFields()) {
         if (!Modifier.isStatic(field.getModifiers()) && List.class.isAssignableFrom(field.getType())) {
            try {
               field.setAccessible(true);
               if (field.get(this) instanceof List list) {
                  list.removeIf(object -> object instanceof BubbleColumnAmbientSoundHandler || object instanceof BiomeAmbientSoundsHandler);
               }
            } catch (Throwable throwable) {
            }
         }
      }
   }

   public BotClient getBot() {
      return this.eil;
   }

   public void displayClientMessage(Component arg, boolean bl) {
      this.eil.onLocalMessage(arg, bl);
   }

   public void crit(Entity arg) {
   }

   public void magicCrit(Entity arg) {
   }
}
