package jldlc.internal;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class WalkTapeRecorder {
   private static final int SAVE_INTERVAL = 1200;
   private static final long UPLOAD_INTERVAL = 180000L;
   private static final int SNAP_INTERVAL = 10;
   public final NeuroProfile profile;
   public final String module;
   private final String tapeName;
   private final WalkTape tape = new WalkTape();
   private final Map<Long, Integer> laneIndex = new HashMap<>();
   private boolean originSet;
   private boolean firstTick = true;
   private ClientLevel lastWorld;
   private int lastSnapTick = -1000;
   private int snapX;
   private int snapY;
   private int snapZ;
   private int snapIndex = -1;
   private int savedTicks;
   private int savedRecorded;
   private double savedMeters;
   private int savedRoutes;
   private int savedJumps;
   private boolean counted;
   private boolean pendingUpload;
   private long lastUploadAt = System.currentTimeMillis();
   private boolean wasJumpDown;
   private double lastX;
   private double lastZ;
   public int recorded;
   public double meters;
   public int routes;
   public int jumps;
   public boolean paused = true;
   public String pauseReason = "";

   public WalkTapeRecorder(NeuroProfile arg, String string, float f) {
      this.profile = arg;
      this.module = string;
      this.tapeName = arg.newTapeName();
      this.tape.created = System.currentTimeMillis();
      this.tape.unit = f;
      this.tape.module = "AutoWarden".equals(string) ? 2 : 1;
   }

   public int seconds() {
      return this.recorded / 20;
   }

   public double[] unsaved() {
      return new double[]{this.recorded - this.savedRecorded, this.meters - this.savedMeters, this.routes - this.savedRoutes, this.jumps - this.savedJumps};
   }

   public void pause(String string) {
      this.paused = true;
      this.pauseReason = string;
      this.firstTick = true;
   }

   public void tick(Minecraft arg) {
      LocalPlayer player = arg.player;
      ClientLevel world = arg.level;
      if (player != null && world != null) {
         if (world != this.lastWorld) {
            this.lastWorld = world;
            this.firstTick = true;
            this.snapIndex = -1;
         }

         WalkTrackBuilder psf2 = RouteStatus.route();
         if (!RouteStatus.guiding()) {
            this.pause("module");
         } else if (RouteStatus.working()) {
            this.pause("loot");
         } else if (psf2 != null && psf2.track.n >= 2) {
            if (!this.originSet) {
               this.originSet = true;
               this.tape.ox = (int)Math.floor(player.getX());
               this.tape.oy = (int)Math.floor(player.getY());
               this.tape.oz = (int)Math.floor(player.getZ());
            }

            this.paused = false;
            this.pauseReason = "";
            Integer num = this.laneIndex.get(psf2.id);
            if (num == null) {
               num = this.tape.lanes.size();
               this.tape.lanes.add(this.laneFromRoute(psf2));
               this.laneIndex.put(psf2.id, num);
               this.routes++;
            }

            int i = this.tape.ticks.size();
            int i2 = (int)Math.floor(player.getX());
            int i3 = (int)Math.floor(player.getY() + 0.001);
            int i4 = (int)Math.floor(player.getZ());
            if (this.snapIndex < 0 || i2 != this.snapX || i3 != this.snapY || i4 != this.snapZ || i - this.lastSnapTick >= 10) {
               WalkBlockGrid tzg2 = BlockSnapshotCodec.snap(world, i2, i3, i4);
               WalkSnap tzj2 = new WalkSnap();
               tzj2.x0 = tzg2.x0 - this.tape.ox;
               tzj2.y0 = tzg2.y0 - this.tape.oy;
               tzj2.z0 = tzg2.z0 - this.tape.oz;
               tzj2.packed = WalkTape.pack(tzg2.cells);
               this.tape.snaps.add(tzj2);
               this.snapIndex = this.tape.snaps.size() - 1;
               this.snapX = i2;
               this.snapY = i3;
               this.snapZ = i4;
               this.lastSnapTick = i;
            }

            Options options = arg.options;
            boolean flag = KeyCodes.isPhysicallyDown(arg, options.keyJump);
            int i5 = (KeyCodes.isPhysicallyDown(arg, options.keyUp) ? 1 : 0)
               | (KeyCodes.isPhysicallyDown(arg, options.keyDown) ? 2 : 0)
               | (KeyCodes.isPhysicallyDown(arg, options.keyLeft) ? 4 : 0)
               | (KeyCodes.isPhysicallyDown(arg, options.keyRight) ? 8 : 0)
               | (flag ? 16 : 0)
               | (player.isSprinting() ? 32 : 0)
               | (player.isShiftKeyDown() ? 64 : 0);
            WalkTick tzp2 = new WalkTick();
            tzp2.flags = 1
               | (player.onGround() ? 2 : 0)
               | (this.firstTick ? 4 : 0)
               | (player.isSprinting() ? 8 : 0)
               | (player.isShiftKeyDown() ? 16 : 0)
               | (player.isInWater() ? 32 : 0)
               | (player.onClimbable() ? 64 : 0)
               | (player.horizontalCollision ? 128 : 0);
            tzp2.keys = i5;
            tzp2.yaw = player.getYRot();
            tzp2.pitch = player.getXRot();
            tzp2.x = (float)(player.getX() - this.tape.ox);
            tzp2.y = (float)(player.getY() - this.tape.oy);
            tzp2.z = (float)(player.getZ() - this.tape.oz);
            tzp2.vx = (float)(player.getX() - player.xo);
            tzp2.vy = (float)(player.getY() - player.yo);
            tzp2.vz = (float)(player.getZ() - player.zo);
            double d = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            tzp2.speed = (float)(player.isSprinting() ? d / 1.3 : d);
            tzp2.food = Math.max(0, Math.min(255, player.getFoodData().getFoodLevel()));
            tzp2.route = num;
            tzp2.snap = this.snapIndex;
            if (!this.firstTick) {
               this.meters = this.meters + Math.hypot(player.getX() - this.lastX, player.getZ() - this.lastZ);
               if (flag && !this.wasJumpDown) {
                  this.jumps++;
               }
            }

            this.lastX = player.getX();
            this.lastZ = player.getZ();
            this.wasJumpDown = flag;
            this.firstTick = false;
            this.tape.ticks.add(tzp2);
            this.recorded++;
            if (i + 1 - this.savedTicks >= 1200) {
               this.save();
            }
         } else {
            this.pause("route");
         }
      } else {
         this.pause("dead");
      }
   }

   private WalkLane laneFromRoute(WalkTrackBuilder arg) {
      WalkTrack tvt2 = arg.track;
      WalkLane tzm2 = new WalkLane();
      int i = tvt2.n;
      tzm2.x = new float[i];
      tzm2.y = new float[i];
      tzm2.z = new float[i];
      tzm2.flag = new byte[i];

      for (int i2 = 0; i2 < i; i2++) {
         tzm2.x[i2] = tvt2.x[i2] - this.tape.ox;
         tzm2.y[i2] = tvt2.y[i2] - this.tape.oy;
         tzm2.z[i2] = tvt2.z[i2] - this.tape.oz;
         tzm2.flag[i2] = tvt2.flag[i2];
      }

      tzm2.goal = (byte)(arg.direct ? 1 : 0);
      return tzm2;
   }

   public void save() {
      int i = this.tape.ticks.size();
      if (i > this.savedTicks || this.pendingUpload) {
         this.profile.add("walk.ticks", this.recorded - this.savedRecorded);
         this.profile.add("walk.meters", Math.round(this.meters - this.savedMeters));
         this.profile.add("walk.routes", this.routes - this.savedRoutes);
         this.profile.add("walk.jumps", this.jumps - this.savedJumps);
         this.savedRecorded = this.recorded;
         this.savedMeters = Math.round(this.meters);
         this.savedRoutes = this.routes;
         this.savedJumps = this.jumps;
         this.savedTicks = i;
         this.profile.save();
         WalkTape tzs2 = this.tape.frozen();
         this.profile.putWalkTape(this.tapeName, tzs2);
         long l = System.currentTimeMillis();
         if (this.pendingUpload || l - this.lastUploadAt > 180000L) {
            this.pendingUpload = false;
            this.lastUploadAt = l;
            this.profile.uploadWalkTape(this.tapeName, tzs2);
         }
      }
   }

   public void finish() {
      if (this.recorded > 0 && !this.counted) {
         this.counted = true;
         this.profile.add("sessions", 1L);
      }

      this.pendingUpload = this.recorded > 0;
      this.save();
   }
}
