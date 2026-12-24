package jldlc.internal;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.client.gui.components.LerpingBossEvent;

public final class StructureMarker {
   public final TrapKind kind;
   public final BoundingBox box;
   public final List<BlockPos> blocks;
   final long created;
   public final ItemStack icon;
   public final SmoothDamp shown = new SmoothDamp(14.0F);
   public LerpingBossEvent bar;
   public long deadAt;

   public StructureMarker(TrapKind arg, BoundingBox arg2, List<BlockPos> list, long l) {
      this.kind = arg;
      this.box = arg2;
      this.blocks = list;
      this.created = l;
      this.icon = new ItemStack(arg.icon);
   }

   public long left(long l) {
      return this.kind.duration - (l - this.created);
   }
}
