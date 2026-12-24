package jldlc.internal;

import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;

public final class SilentHitState {
   public BlockPos targetPos;
   public float yaw;
   public float pitch;
   public int ticksLeft;
   public boolean miss;
   public final ArrayDeque<Runnable> queuedTasks = new ArrayDeque<>();
   public int queuedTick;
}
