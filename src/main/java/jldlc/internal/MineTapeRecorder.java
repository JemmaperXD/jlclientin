package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult.Type;

public final class MineTapeRecorder {
   private static final int ttm = 1200;
   private static final long ttn = 180000L;
   private static final int tto = 12;
   private static final int ttp = 40;
   private static final int ttq = 200;
   private static final double ttr = 24.0;
   public final NeuroProfile profile;
   private final String tapeName;
   private final MineRecording tape = new MineRecording();
   private final List<MineBlockHit> pendingHits = new ArrayList<>();
   private final int[] farmDelta = new int[2];
   private boolean originSet;
   private boolean freshStart = true;
   private int sessionStartTick;
   private ClientLevel world;
   private MineBounds mine;
   private int lastMineScanTick = -200;
   private BlockGridSnapshot prevSnapshot;
   private int savedTicks;
   private int savedBlocks;
   private int savedDecisions;
   private int savedRecorded;
   private int savedDiamonds;
   private int savedFarmed;
   private boolean sessionCounted;
   private boolean forceUpload;
   private long lastUploadMs = System.currentTimeMillis();
   public int blocks;
   public int decisions;
   public int diamonds;
   public int farmed;
   public int recorded;
   public boolean paused = true;
   public String pauseReason = "";

   public MineTapeRecorder(NeuroProfile arg, float f) {
      this.profile = arg;
      this.tapeName = arg.newTapeName();
      this.tape.created = System.currentTimeMillis();
      this.tape.unit = f;
   }

   public boolean mineFound() {
      return this.mine != null;
   }

   public int seconds() {
      return this.recorded / 20;
   }

   public int[] unsaved() {
      return new int[]{this.blocks - this.savedBlocks, this.decisions - this.savedDecisions, this.recorded - this.savedRecorded, this.diamonds - this.savedDiamonds, this.farmed - this.savedFarmed};
   }

   public void attack(Minecraft arg, BlockPos arg2, Direction arg3) {
      LocalPlayer player = arg.player;
      if (player != null && arg.level != null) {
         BlockState state = arg.level.getBlockState(arg2);
         byte b = BlockClassifier.kind(arg.level, arg2, state);
         if (MineBlockCodes.minable(b)) {
            if (this.mine != null && !this.mine.contains(arg2)) {
               b = 4;
            }

            this.pendingHits.add(new MineBlockHit(arg2.immutable(), arg3, hitPoint(arg, player, arg2, arg3), b));
         }
      }
   }

   public void broken(BlockState arg) {
      if (!this.paused && BlockClassifier.diamond(arg)) {
         this.diamonds++;
      }
   }

   private static Vec3 hitPoint(Minecraft arg, LocalPlayer arg2, BlockPos arg3, Direction arg4) {
      HitResult hit = arg.hitResult;
      if (hit instanceof BlockHitResult hit2 && hit.getType() == Type.BLOCK && hit2.getBlockPos().equals(arg3)) {
         return hit2.getLocation();
      } else {
         Vec3 vec = arg2.getEyePosition();
         Optional opt = new AABB(arg3).clip(vec, vec.add(arg2.getViewVector(1.0F).scale(6.0)));
         return opt.isPresent()
            ? (Vec3)opt.get()
            : Vec3.atCenterOf(arg3).add(arg4.getStepX() * 0.5, arg4.getStepY() * 0.5, arg4.getStepZ() * 0.5);
      }
   }

   public void pause(String string) {
      this.paused = true;
      this.pauseReason = string;
      this.freshStart = true;
      this.prevSnapshot = null;
      this.pendingHits.clear();
   }

   public void tick(Minecraft arg) {
      LocalPlayer player = arg.player;
      ClientLevel world = arg.level;
      if (player != null && world != null) {
         if (world != this.world) {
            this.world = world;
            this.mine = null;
            this.lastMineScanTick = -200;
            this.freshStart = true;
            this.prevSnapshot = null;
         }

         Vec3 vec = player.getEyePosition();
         if (!this.originSet) {
            this.originSet = true;
            this.tape.ox = (int)Math.floor(vec.x);
            this.tape.oy = (int)Math.floor(vec.y);
            this.tape.oz = (int)Math.floor(vec.z);
         }

         this.paused = false;
         this.pauseReason = "";
         int i = this.tape.ticks.size();
         this.updateMine(arg, player, i);
         Options options = arg.options;
         int i2 = (options.keyUp.isDown() ? 1 : 0)
            | (options.keyDown.isDown() ? 2 : 0)
            | (options.keyLeft.isDown() ? 4 : 0)
            | (options.keyRight.isDown() ? 8 : 0)
            | (options.keyJump.isDown() ? 16 : 0)
            | (player.isSprinting() ? 32 : 0)
            | (options.keyShift.isDown() ? 64 : 0);
         PlaystyleTick tuz2 = new PlaystyleTick();
         tuz2.flags = 1
            | (player.onGround() ? 2 : 0)
            | (this.freshStart ? 4 : 0)
            | (player.isSprinting() ? 8 : 0)
            | (player.isShiftKeyDown() ? 16 : 0)
            | ((i2 & 31) != 0 ? 32 : 0)
            | (options.keyAttack.isDown() ? 64 : 0);
         tuz2.keys = i2;
         if (this.freshStart) {
            this.sessionStartTick = i;
            this.freshStart = false;
            this.prevSnapshot = null;
         }

         tuz2.yaw = player.getYRot();
         tuz2.pitch = player.getXRot();
         tuz2.x = (float)(vec.x - this.tape.ox);
         tuz2.y = (float)(vec.y - this.tape.oy);
         tuz2.z = (float)(vec.z - this.tape.oz);
         tuz2.vx = (float)(player.getX() - player.xo);
         tuz2.vy = (float)(player.getY() - player.yo);
         tuz2.vz = (float)(player.getZ() - player.zo);
         tuz2.feetY = BlockClassifier.standing(world, player).getY() - this.tape.oy;
         BlockGridSnapshot tvn2 = BlockClassifier.snap(world, player, player.blockPosition(), this.mine, null, null);
         NearbyBlockCounter.diff(this.prevSnapshot, tvn2, vec.x, vec.y, vec.z, this.farmDelta);
         tuz2.farm = (short)Math.min(32767, this.farmDelta[0]);
         tuz2.dia = (byte)Math.min(127, this.farmDelta[1]);
         this.farmed = this.farmed + this.farmDelta[0];
         this.prevSnapshot = tvn2;
         tuz2.sx = tvn2.x0 - this.tape.ox;
         tuz2.sy = tvn2.y0 - this.tape.oy;
         tuz2.sz = tvn2.z0 - this.tape.oz;
         tuz2.snap = MineRecording.pack(tvn2.cells);
         this.tape.ticks.add(tuz2);

         for (MineBlockHit tte2 : this.pendingHits) {
            this.recordHit(tte2, i);
         }

         this.pendingHits.clear();
         this.recorded++;
         if (i + 1 - this.savedTicks >= 1200) {
            this.save();
         }
      } else {
         this.pause("dead");
      }
   }

   private void updateMine(Minecraft arg, LocalPlayer arg2, int i) {
      Vec3 vec = arg2.position();
      if (this.mine != null) {
         if (this.mine.distanceTo(vec) <= 24.0) {
            return;
         }

         this.mine = null;
         this.prevSnapshot = null;
      }

      if (i - this.lastMineScanTick >= 200) {
         this.lastMineScanTick = i;
         MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
         MineBounds pzc2 = MineBounds.detect(this.world, pzp2 != null ? pzp2.pos() : vec);
         if (pzc2 != null && pzc2.distanceTo(vec) <= 24.0) {
            this.mine = pzc2;
            this.prevSnapshot = null;
         }
      }
   }

   private void recordHit(MineBlockHit arg, int i) {
      RecordedHit tuw2 = new RecordedHit();
      tuw2.tick = i;
      tuw2.x = arg.pos().getX() - this.tape.ox;
      tuw2.y = arg.pos().getY() - this.tape.oy;
      tuw2.z = arg.pos().getZ() - this.tape.oz;
      tuw2.face = (byte)arg.side().ordinal();
      tuw2.px = (float)(arg.point().x - this.tape.ox);
      tuw2.py = (float)(arg.point().y - this.tape.oy);
      tuw2.pz = (float)(arg.point().z - this.tape.oz);
      tuw2.cell = arg.cell();
      int i2 = this.tape.hits.size();
      RecordedHit tuw3 = i2 > 0 ? this.tape.hits.get(i2 - 1) : null;
      this.tape.hits.add(tuw2);
      this.blocks++;
      int i3 = Math.max(this.sessionStartTick, i - 12);
      if (tuw3 != null && tuw3.tick >= this.sessionStartTick) {
         i3 = Math.max(i3, tuw3.tick);
      }

      if (i3 < i) {
         int i4 = this.findDecisionTick(tuw2, i, i3);
         PlaystyleTick tuz2 = this.tape.ticks.get(i4);
         if (tuz2.snap != null) {
            PlayerTickState tra2 = new PlayerTickState();
            tra2.ex = tuz2.x;
            tra2.ey = tuz2.y;
            tra2.ez = tuz2.z;
            tra2.yaw = tuz2.yaw;
            tra2.pitch = tuz2.pitch;
            if (i4 - 2 >= this.sessionStartTick) {
               PlaystyleTick tuz3 = this.tape.ticks.get(i4 - 2);
               tra2.vyaw = (float)(AimAngleMath.wrap(tuz2.yaw - tuz3.yaw) * 0.5);
               tra2.vpitch = (tuz2.pitch - tuz3.pitch) * 0.5F;
            } else if (i4 - 1 >= this.sessionStartTick) {
               PlaystyleTick tuz4 = this.tape.ticks.get(i4 - 1);
               tra2.vyaw = (float)AimAngleMath.wrap(tuz2.yaw - tuz4.yaw);
               tra2.vpitch = tuz2.pitch - tuz4.pitch;
            }

            tra2.vx = tuz2.vx;
            tra2.vz = tuz2.vz;
            tra2.ground = (tuz2.flags & 2) != 0;
            tra2.feetY = tuz2.feetY;
            if (tuw3 != null && i - tuw3.tick <= 40 && tuw3.tick <= i4 && tuw3.tick >= this.sessionStartTick) {
               tra2.hasPrev = true;
               tra2.px = tuw3.x;
               tra2.py = tuw3.y;
               tra2.pz = tuw3.z;
            }

            TapeDecision tut2 = new TapeDecision();
            tut2.tick = i4;
            tut2.hit = i2;
            tut2.ctx = tra2;
            this.tape.decisions.add(tut2);
            this.decisions++;
         }
      }
   }

   private int findDecisionTick(RecordedHit arg, int i, int j) {
      double d = aimDistance(this.tape.ticks.get(i), arg);

      for (int i2 = i - 1; i2 >= j; i2--) {
         double d2 = aimDistance(this.tape.ticks.get(i2), arg);
         if (d2 <= d + 0.3) {
            return i2;
         }

         d = d2;
      }

      return j;
   }

   private static double aimDistance(PlaystyleTick arg, RecordedHit arg2) {
      double d = arg2.px - arg.x;
      double d2 = arg2.py - arg.y;
      double d3 = arg2.pz - arg.z;
      double d4 = AimAngleMath.wrap(AimAngleMath.yawTo(d, d3) - arg.yaw);
      double d5 = AimAngleMath.pitchTo(d2, Math.sqrt(d * d + d3 * d3)) - arg.pitch;
      return Math.hypot(d4, d5);
   }

   public void save() {
      int i = this.tape.ticks.size();
      if (i > this.savedTicks || this.blocks != this.savedBlocks || this.forceUpload) {
         this.profile.add("mine.blocks", this.blocks - this.savedBlocks);
         this.profile.add("mine.decisions", this.decisions - this.savedDecisions);
         this.profile.add("mine.ticks", this.recorded - this.savedRecorded);
         this.profile.add("mine.diamonds", this.diamonds - this.savedDiamonds);
         this.profile.add("mine.farmed", this.farmed - this.savedFarmed);
         this.savedBlocks = this.blocks;
         this.savedDecisions = this.decisions;
         this.savedRecorded = this.recorded;
         this.savedDiamonds = this.diamonds;
         this.savedFarmed = this.farmed;
         this.savedTicks = i;
         this.profile.save();
         MineRecording tvc2 = this.tape.frozen();
         this.profile.putMineTape(this.tapeName, tvc2);
         long l = System.currentTimeMillis();
         if (this.forceUpload || l - this.lastUploadMs > 180000L) {
            this.forceUpload = false;
            this.lastUploadMs = l;
            this.profile.uploadMineTape(this.tapeName, tvc2);
         }
      }
   }

   public void finish() {
      if (this.recorded > 0 && !this.sessionCounted) {
         this.sessionCounted = true;
         this.profile.add("sessions", 1L);
      }

      this.forceUpload = this.recorded > 0;
      this.save();
   }
}
