package jldlc.modules.player;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.EmergencyShutdown;
import jldlc.internal.BotClient;
import jldlc.internal.BotSessionState;
import jldlc.internal.MappedFieldAccess;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;

public class FastUse extends Module {
   private static final long AUTO_DISABLE_MS = 1500L;
   private final EnumSetting items = this.add(
      new EnumSetting(
         "Items",
         "XP bottles",
         "XP bottles",
         "Blocks",
         "All"
      )
   );
   private final NumberSetting every = this.add(
      new NumberSetting("Every", 1.0, 1.0, 4.0, 1.0).suffix("ticks")
   );
   private static Field rightClickDelayField;
   private static boolean fieldResolved;
   private static FastUse instance;
   private static boolean autoEnabled;
   private static long autoEnabledAt;

   public FastUse() {
      super("FastUse", "Faster right click while held", Category.PLAYER);
      if (instance == null) {
         instance = this;
      }
   }

   public static void repairing(Minecraft arg) {
      FastUse fastUse = instance;
      if (fastUse != null && !EmergencyShutdown.armed()) {
         int i = fastUse.every.getInt();
         BotClient dtv2 = BotSessionState.current();
         if (dtv2 != null) {
            dtv2.boostItemUse(i);
         } else {
            if (!fastUse.isEnabled()) {
               fastUse.setEnabled(true);
               autoEnabled = fastUse.isEnabled();
            }

            if (fastUse.isEnabled()) {
               autoEnabledAt = System.currentTimeMillis();
               if (arg.player != null
                  && (arg.player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE) || arg.player.getOffhandItem().is(Items.EXPERIENCE_BOTTLE))) {
                  reduceDelay(arg, i);
               }
            }
         }
      }
   }

   @Override
   protected void onDisable() {
      autoEnabled = false;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (autoEnabled && System.currentTimeMillis() - autoEnabledAt > 1500L) {
         autoEnabled = false;
         this.setEnabled(false);
      } else if (arg.player != null
         && arg.options.keyUse.isDown()
         && (this.matchesItem(arg.player.getMainHandItem()) || this.matchesItem(arg.player.getOffhandItem()))) {
         reduceDelay(arg, this.every.getInt());
      }
   }

   private static void reduceDelay(Minecraft arg, int i) {
      if (!fieldResolved) {
         fieldResolved = true;
         rightClickDelayField = MappedFieldAccess.find(
            Minecraft.class,
            "net.minecraft.class_310",
            "field_1752",
            "I"
         );
      }

      if (MappedFieldAccess.getInt(rightClickDelayField, arg, 0) > i) {
         MappedFieldAccess.setInt(rightClickDelayField, arg, i);
      }
   }

   private boolean matchesItem(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else {
         String text = this.items.get();

         return switch (text) {
            case "All" -> true;
            case "Blocks" -> arg.getItem() instanceof BlockItem || arg.is(Items.EXPERIENCE_BOTTLE);
            default -> arg.is(Items.EXPERIENCE_BOTTLE);
         };
      }
   }
}
