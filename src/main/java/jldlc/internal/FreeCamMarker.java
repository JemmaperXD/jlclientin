package jldlc.internal;

import jldlc.modules.player.FreeCam;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Marker;

public final class FreeCamMarker extends Marker {
   private final FreeCam this$0;

   public FreeCamMarker(FreeCam freeCam, Level arg) {
      super(EntityType.MARKER, arg);
      this.this$0 = freeCam;
   }

   public float getViewYRot(float f) {
      this.this$0.move();
      return this.this$0.yaw;
   }

   public float getViewXRot(float f) {
      this.this$0.move();
      return this.this$0.pitch;
   }

   public float getYRot() {
      return this.this$0.yaw;
   }

   public float getXRot() {
      return this.this$0.pitch;
   }
}
