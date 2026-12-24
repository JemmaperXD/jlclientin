package jldlc.internal;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;

public final class WalkConstraints {
   public List<BlockPos> danger = List.of();
   public double radius;
   public Set<BlockPos> avoid = Set.of();
}
