package jldlc.internal;

import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket.Handler;

public class BotBossBarHandler implements Handler {
   private final Map val$bars;

   BotBossBarHandler(BotPacketListener arg, Map map) {
      this.val$bars = map;
   }

   public void add(UUID uUID, Component arg, float f, BossBarColor arg2, BossBarOverlay arg3, boolean bl, boolean bl2, boolean bl3) {
      this.val$bars.put(uUID, new LerpingBossEvent(uUID, arg, f, arg2, arg3, bl, bl2, bl3));
   }

   public void remove(UUID uUID) {
      this.val$bars.remove(uUID);
   }

   public void updateProgress(UUID uUID, float f) {
      LerpingBossEvent BossBar = (LerpingBossEvent)this.val$bars.get(uUID);
      if (BossBar != null) {
         BossBar.setProgress(f);
      }
   }

   public void updateName(UUID uUID, Component arg) {
      LerpingBossEvent BossBar = (LerpingBossEvent)this.val$bars.get(uUID);
      if (BossBar != null) {
         BossBar.setName(arg);
      }
   }

   public void updateStyle(UUID uUID, BossBarColor arg, BossBarOverlay arg2) {
      LerpingBossEvent BossBar = (LerpingBossEvent)this.val$bars.get(uUID);
      if (BossBar != null) {
         BossBar.setColor(arg);
         BossBar.setOverlay(arg2);
      }
   }

   public void updateProperties(UUID uUID, boolean bl, boolean bl2, boolean bl3) {
      LerpingBossEvent BossBar = (LerpingBossEvent)this.val$bars.get(uUID);
      if (BossBar != null) {
         BossBar.setDarkenScreen(bl);
         BossBar.setPlayBossMusic(bl2);
         BossBar.setCreateWorldFog(bl3);
      }
   }
}
