package jldlc.internal;

import java.util.List;
import net.minecraft.world.phys.Vec3;

public final class EntityLabelSnapshot {
   public final Vec3 position;
   public final List<String> textLines;

   public EntityLabelSnapshot(Vec3 pos, List<String> lines) {
      this.position = pos;
      this.textLines = lines;
   }

   public Vec3 pos() {
      return this.position;
   }

   public List<String> lines() {
      return this.textLines;
   }
}
