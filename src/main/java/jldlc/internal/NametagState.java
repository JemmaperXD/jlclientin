package jldlc.internal;

import jldlc.modules.misc.NameProtect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;

public final class NametagState {
   final LivingEntity player;
   final boolean mob;
   int crowd = 1;
   boolean folded;
   int crowdShown = 1;
   String crowdText;
   final SmoothDamp shown = new SmoothDamp(9.0F);
   final SmoothDamp health = new SmoothDamp(8.0F, -1.0F);
   final SmoothDamp trail = new SmoothDamp(3.5F, -1.0F);
   long trailHold;
   final float[] screen = new float[2];
   double distance;
   List<TextRun> name;
   long nameTick = Long.MIN_VALUE;
   long infoTick = Long.MIN_VALUE;
   boolean friend;
   HealthSnapshot reading;
   final List<ItemStack> gear = new ArrayList<>(NametagRenderer.gearSlots.length);
   int ping = -1;
   String hpText;
   String hpLabel;
   String absText;
   String pingText;
   int widthStep = -1;
   long widthTick = Long.MIN_VALUE;
   float nameW;
   float hpTextW;
   long distKey = Long.MIN_VALUE;
   String distText;

   NametagState(LivingEntity arg) {
      this.player = arg;
      this.mob = !(arg instanceof Player);
   }

   List<TextRun> name(long l) {
      if (this.name == null || l != this.nameTick) {
         this.name = MixedTextRenderer.of(NameProtect.protect(this.player.getDisplayName()), NametagRenderer.NAME);
         this.nameTick = l;
      }

      return this.name;
   }

   void info(Minecraft arg, long l) {
      if (l != this.infoTick || this.reading == null) {
         this.infoTick = l;
         this.friend = !this.mob && FriendList.isFriend(this.player);
         this.reading = EntityHealthReader.of(this.player);
         this.ping = this.player instanceof Player player2 ? NametagRenderer.getLatency(arg, player2) : -1;
         this.pingText = this.ping >= 0 ? this.ping + Localization.unit("ms") : null;
         this.gear.clear();

         for (EquipmentSlot equipmentSlot : NametagRenderer.gearSlots) {
            ItemStack stack = this.player.getItemBySlot(equipmentSlot);
            if (!stack.isEmpty()) {
               this.gear.add(stack);
            }
         }

         boolean flag = this.reading.unknown();
         String text = flag ? "?" : String.valueOf((int)Math.ceil(this.reading.health()));
         if (!text.equals(this.hpText)) {
            this.hpText = text;
            this.hpLabel = text + "HP";
         }

         float f = this.reading.absorption();
         this.absText = !flag && f >= 0.5F ? "+" + Math.round(f) : null;
      }
   }

   String distance(double d) {
      long l = d < 10.0 ? Math.round(d * 10.0) : 1000L + Math.round(d);
      if (l != this.distKey || this.distText == null) {
         this.distKey = l;
         this.distText = NametagRenderer.formatDistance(d);
      }

      return this.distText;
   }
}
