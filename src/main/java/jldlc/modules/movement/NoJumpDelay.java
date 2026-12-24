package jldlc.modules.movement;

import jldlc.internal.MappedFieldAccess;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Minecraft;

public class NoJumpDelay extends Module {
   private static final Field lxq = MappedFieldAccess.find(
      LivingEntity.class,
      "net.minecraft.class_1309",
      "field_6228",
      "I"
   );
   private static NoJumpDelay lxr;

   public NoJumpDelay() {
      super(
         "NoJumpDelay", "Jump again the instant you land", Category.MOVEMENT
      );
      lxr = this;
   }

   public static boolean active() {
      return lxr != null && lxr.isEnabled();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (MappedFieldAccess.getInt(lxq, arg.player, 0) > 0) {
         MappedFieldAccess.setInt(lxq, arg.player, 0);
      }
   }
}
