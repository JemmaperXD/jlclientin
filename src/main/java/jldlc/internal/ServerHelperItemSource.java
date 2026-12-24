package jldlc.internal;

import jldlc.modules.player.ServerHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class ServerHelperItemSource implements WheelPage {
   private final ServerHelper this$0;
   private final List<QuickUseItem> val$shown;
   private final Minecraft val$mc;

   public ServerHelperItemSource(ServerHelper serverHelper, List list, Minecraft arg) {
      this.this$0 = serverHelper;
      this.val$shown = list;
      this.val$mc = arg;
   }

   public String title() {
      return this.this$0.serverSetting.get();
   }

   public List<WheelSlot> slots() {
      ArrayList list = new ArrayList(this.val$shown.size());
      LocalPlayer player = this.val$mc.player;

      for (QuickUseItem oxf2 : this.val$shown) {
         int i = player == null ? 0 : ServerHelper.countItem(player, oxf2);
         ItemStack stack = player == null ? ItemStack.EMPTY : ServerHelper.findStack(player, oxf2);
         float f = stack.isEmpty() ? 0.0F : player.getCooldowns().getCooldownPercent(stack, this.val$mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
         list.add(
            new WheelSlot(stack.isEmpty() ? new ItemStack(oxf2.item) : stack, Localization.t(oxf2.name), "x" + i, f, i > 0 && f <= 0.0F)
         );
      }

      return list;
   }

   public void pick(int i) {
      if (this.this$0.isEnabled() && i >= 0 && i < this.val$shown.size()) {
         this.this$0.wheelPick = (QuickUseItem)this.val$shown.get(i);
      }
   }
}
