package jldlc.internal;

import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public final class LobbyDetector {
   private long sinceMs;
   private long nextAtMs;
   private Object dismissedWorld;

   public boolean check(Player arg, long l, long m) {
      ClientLevel world = Minecraft.getInstance().level;
      if (this.dismissedWorld != null && this.dismissedWorld != world) {
         this.dismissedWorld = null;
      }

      if (arg != null && this.dismissedWorld == null && LobbyHopController.inLobby(arg)) {
         if (this.sinceMs == 0L) {
            this.sinceMs = l;
         }

         if (l - this.sinceMs >= 1500L && l >= this.nextAtMs) {
            this.nextAtMs = l + m;
            return true;
         } else {
            return false;
         }
      } else {
         this.sinceMs = 0L;
         return false;
      }
   }

   public void dismiss(Object object) {
      this.dismissedWorld = object;
      this.sinceMs = 0L;
   }

   public void reset() {
      this.sinceMs = 0L;
      this.nextAtMs = 0L;
      this.dismissedWorld = null;
   }
}
