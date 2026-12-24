package jldlc.internal;

import java.lang.reflect.Field;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public final class CrosshairOverride {
   private static final Field RIGHT_CLICK_DELAY_FIELD = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_1752",
      "I"
   );
   private static SilentHitState state = new SilentHitState();

   private CrosshairOverride() {
   }

   public static SilentHitState swap(SilentHitState arg) {
      SilentHitState pth2 = state;
      state = arg == null ? new SilentHitState() : arg;
      return pth2;
   }

   public static void aimAt(BlockPos arg, float f, float g) {
      SilentHitState pth2 = state;
      pth2.targetPos = arg;
      pth2.yaw = f;
      pth2.pitch = g;
      pth2.miss = false;
      pth2.ticksLeft = 2;
   }

   public static void miss() {
      SilentHitState pth2 = state;
      pth2.targetPos = null;
      pth2.miss = true;
      pth2.ticksLeft = 2;
   }

   public static void clear() {
      SilentHitState pth2 = state;
      pth2.targetPos = null;
      pth2.miss = false;
      pth2.ticksLeft = 0;
      pth2.queuedTasks.clear();
   }

   public static void later(Runnable runnable) {
      SilentHitState pth2 = state;
      Minecraft client = Minecraft.getInstance();
      if (runnable != null && pth2.queuedTasks.size() < 4) {
         pth2.queuedTasks.add(runnable);
         pth2.queuedTick = client.player != null ? client.player.tickCount : 0;
      }
   }

   public static boolean isOrdered() {
      SilentHitState pth2 = state;
      return pth2.ticksLeft > 0 && (pth2.targetPos != null || pth2.miss);
   }

   public static void apply(Minecraft arg) {
      SilentHitState pth2 = state;

      try {
         applyForcedHit(pth2, arg);
      } finally {
         runPending(pth2, arg);
      }
   }

   public static void applyOwn(Minecraft arg) {
      SilentHitState pth2 = state;

      try {
         suppressOffTarget(pth2, arg);
      } finally {
         runPending(pth2, arg);
      }
   }

   private static void runPending(SilentHitState arg, Minecraft arg2) {
      if (!arg.queuedTasks.isEmpty()) {
         if (arg2 != null
            && arg2.player != null
            && arg2.level != null
            && arg2.player.tickCount - arg.queuedTick <= 3
            && arg2.player.tickCount >= arg.queuedTick) {
            Runnable task;
            while ((task = arg.queuedTasks.poll()) != null) {
               try {
                  task.run();
               } catch (Exception exception) {
               }
            }
         } else {
            arg.queuedTasks.clear();
         }
      }
   }

   private static void applyForcedHit(SilentHitState arg, Minecraft arg2) {
      if (arg.ticksLeft > 0 && (arg.targetPos != null || arg.miss)) {
         arg.ticksLeft--;
         if (arg2 != null && arg2.player != null && arg2.level != null) {
            Vec3 vec = arg2.player.getEyePosition();
            Vec3 vec2 = Vec3.directionFromRotation(arg.pitch, arg.yaw);
            double d = arg2.player.blockInteractionRange();
            Vec3 vec3 = vec.add(vec2.x * d, vec2.y * d, vec2.z * d);
            if (arg.miss) {
               arg2.hitResult = BlockHitResult.miss(vec3, Direction.UP, BlockPos.containing(vec3));
            } else {
               BlockHitResult hit = arg2.level.clip(new ClipContext(vec, vec3, Block.OUTLINE, Fluid.NONE, arg2.player));
               arg2.hitResult = hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg.targetPos)
                  ? hit
                  : BlockHitResult.miss(vec3, Direction.UP, BlockPos.containing(vec3));
            }
         }
      }
   }

   private static void suppressOffTarget(SilentHitState arg, Minecraft arg2) {
      if (arg.ticksLeft > 0 && (arg.targetPos != null || arg.miss)) {
         arg.ticksLeft--;
         if (arg2 != null && arg2.player != null && arg2.level != null && arg2.options != null && arg2.gameMode != null) {
            if (arg.miss) {
               forceUse(arg2);
            } else {
               LocalPlayer player = arg2.player;
               Vec3 vec = player.getEyePosition();
               Vec3 vec2 = Vec3.directionFromRotation(player.getXRot(), player.getYRot());
               double d = player.blockInteractionRange();
               Vec3 vec3 = vec.add(vec2.x * d, vec2.y * d, vec2.z * d);
               BlockHitResult hit = arg2.level.clip(new ClipContext(vec, vec3, Block.OUTLINE, Fluid.NONE, player));
               if (hit.getType() != Type.BLOCK || !hit.getBlockPos().equals(arg.targetPos)) {
                  arg2.options.keyAttack.setDown(false);
                  arg2.options.keyUse.setDown(false);

                  while (arg2.options.keyAttack.consumeClick()) {
                  }

                  while (arg2.options.keyUse.consumeClick()) {
                  }
               }
            }
         }
      }
   }

   private static void forceUse(Minecraft arg) {
      LocalPlayer player = arg.player;

      while (arg.options.keyUse.consumeClick()) {
      }

      if (arg.options.keyUse.isDown() && !player.isUsingItem()) {
         int i = MappedFieldAccess.getInt(RIGHT_CLICK_DELAY_FIELD, arg, 0);
         if (i <= 0 && !arg.gameMode.isDestroying() && !player.isHandsBusy()) {
            for (InteractionHand hand : InteractionHand.values()) {
               ItemStack stack = player.getItemInHand(hand);
               if (!stack.isItemEnabled(arg.level.enabledFeatures())) {
                  break;
               }

               if (!stack.isEmpty() && arg.gameMode.useItem(player, hand) instanceof Success obj) {
                  if (obj.swingSource() == SwingSource.CLIENT) {
                     player.swing(hand);
                  }
                  break;
               }
            }

            i = 4;
         }

         MappedFieldAccess.setInt(RIGHT_CLICK_DELAY_FIELD, arg, Math.max(i, 2));
      }
   }
}
