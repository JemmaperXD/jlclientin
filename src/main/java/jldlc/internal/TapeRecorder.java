package jldlc.internal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public final class TapeRecorder {
   private static final int saveInterval = 1200;
   private static final long uploadInterval = 180000L;
   public final NeuroProfile profile;
   private final ReplayTape meta = new ReplayTape();
   private final List<TapeTick> ticks = new ArrayList<>();
   private final String tapeName;
   private final ArrayDeque<Integer> pendingPresses = new ArrayDeque<>();
   private boolean freshStart = true;
   private int presses;
   private int hitEntityId;
   private float hitU;
   private float hitV;
   private int savedTicks;
   private int savedHits;
   private int savedFailures;
   private boolean sessionCounted;
   private boolean uploadDirty;
   private long lastUpload = System.currentTimeMillis();
   public int hits;
   public int samples;
   public int failures;
   private int sampleStart;
   public int recorded;
   public boolean paused;
   public String pauseReason = "";

   public TapeRecorder(NeuroProfile arg, int i, Vec3 arg2, float f) {
      this.profile = arg;
      this.tapeName = arg.newTapeName();
      this.meta.created = System.currentTimeMillis();
      this.meta.source = i;
      this.meta.originX = Math.floor(arg2.x);
      this.meta.originY = Math.floor(arg2.y);
      this.meta.originZ = Math.floor(arg2.z);
      this.meta.unit = f;
   }

   public void presses(int i) {
      this.presses += i;
   }

   public void hit(Entity arg, Vec3 arg2, LocalPlayer arg3) {
      if (this.hitEntityId == 0) {
         AABB box = arg.getBoundingBox();
         double d = (box.minX + box.maxX) * 0.5;
         double d2 = (box.minZ + box.maxZ) * 0.5;
         Vec3 vec = arg3.getEyePosition();
         this.hitEntityId = arg.getId() == 0 ? 1 : arg.getId();
         this.hitU = (float)AimAngleMath.hitU(vec.x, vec.z, d, d2, (box.maxX - box.minX) * 0.5, arg2.x, arg2.z);
         this.hitV = (float)AimAngleMath.hitV(box.minY, box.maxY - box.minY, arg2.y);
      }
   }

   public void aim(Minecraft arg, List<? extends Entity> list) {
      LocalPlayer player = arg.player;
      if (this.hitEntityId == 0 && player != null && arg.level != null) {
         Vec3 vec = player.getEyePosition();
         Vec3 vec2 = vec.add(player.getViewVector(1.0F).scale(8.0));
         double d = 8.0;
         BlockHitResult hit2 = arg.level.clip(new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, player));
         if (hit2.getType() != Type.MISS) {
            d = hit2.getLocation().distanceTo(vec);
         }

         Entity entity = null;
         Vec3 vec3 = null;
         double d2 = d;

         for (Entity entity2 : list) {
            AABB box = entity2.getBoundingBox().inflate(entity2.getPickRadius());
            Optional opt = box.clip(vec, vec2);
            if (opt.isPresent() && ((Vec3)opt.get()).distanceTo(vec) < d2) {
               d2 = ((Vec3)opt.get()).distanceTo(vec);
               entity = entity2;
               vec3 = (Vec3)opt.get();
            }
         }

         if (entity != null) {
            this.hit(entity, vec3, player);
         }
      }
   }

   public void pause(String string) {
      this.paused = true;
      this.pauseReason = string;
      this.freshStart = true;
      this.presses = 0;
      this.hitEntityId = 0;
   }

   public void tick(Minecraft arg, List<? extends Entity> list) {
      LocalPlayer player = arg.player;
      if (player != null) {
         this.paused = false;
         this.pauseReason = "";
         TapeTick tme2 = new TapeTick();
         tme2.flags = 1 | (player.onGround() ? 2 : 0) | (this.freshStart ? 4 : 0);
         this.freshStart = false;
         tme2.yaw = player.getYRot();
         tme2.pitch = player.getXRot();
         Vec3 vec = player.getEyePosition();
         tme2.eyeX = (float)(vec.x - this.meta.originX);
         tme2.eyeY = (float)(vec.y - this.meta.originY);
         tme2.eyeZ = (float)(vec.z - this.meta.originZ);
         tme2.cooldown = player.getAttackStrengthScale(0.5F);
         tme2.presses = this.presses;
         tme2.hitId = this.hitEntityId;
         tme2.hitU = this.hitU;
         tme2.hitV = this.hitV;
         int i = Math.min(list.size(), 6);
         tme2.ids = new int[i];
         tme2.boxes = new float[i * 5];

         for (int i2 = 0; i2 < i; i2++) {
            Entity entity = (Entity)list.get(i2);
            AABB box = entity.getBoundingBox();
            tme2.ids[i2] = entity.getId() == 0 ? 1 : entity.getId();
            tme2.boxes[i2 * 5] = (float)((box.minX + box.maxX) * 0.5 - this.meta.originX);
            tme2.boxes[i2 * 5 + 1] = (float)(box.minY - this.meta.originY);
            tme2.boxes[i2 * 5 + 2] = (float)((box.minZ + box.maxZ) * 0.5 - this.meta.originZ);
            tme2.boxes[i2 * 5 + 3] = (float)((box.maxX - box.minX) * 0.5);
            tme2.boxes[i2 * 5 + 4] = (float)(box.maxY - box.minY);
         }

         int i3 = this.ticks.size();
         this.ticks.add(tme2);
         this.recorded++;
         if ((tme2.flags & 4) != 0) {
            this.sampleStart = i3;
         }

         if (this.hitEntityId != 0) {
            this.hits++;
            this.samples = this.samples + Math.max(0, Math.min(i3 - this.sampleStart, 60));
            this.sampleStart = i3;
            this.pendingPresses.clear();
         }

         int i4 = this.presses - (this.hitEntityId != 0 ? 1 : 0);
         if (this.hitEntityId == 0 && i4 > 0) {
            this.pendingPresses.add(i3);
         }

         while (!this.pendingPresses.isEmpty() && i3 - this.pendingPresses.peekFirst() > 8) {
            this.sampleStart = Math.max(this.sampleStart, this.pendingPresses.pollFirst());
            this.failures++;
         }

         this.presses = 0;
         this.hitEntityId = 0;
         if (this.ticks.size() - this.savedTicks >= 1200) {
            this.save();
         }
      }
   }

   public void save() {
      if (this.ticks.size() > this.savedTicks || this.failures != this.savedFailures || this.uploadDirty) {
         boolean flag = this.ticks.size() > this.savedTicks || this.uploadDirty;
         ArrayList list = new ArrayList<>(this.ticks);
         this.profile.add("ticks", list.size() - this.savedTicks);
         this.profile.add("hits", this.hits - this.savedHits);
         this.profile.add("filtered", this.failures - this.savedFailures);
         this.savedTicks = list.size();
         this.savedHits = this.hits;
         this.savedFailures = this.failures;
         this.profile.save();
         if (flag) {
            ReplayTape tmh2 = new ReplayTape();
            tmh2.created = this.meta.created;
            tmh2.unit = this.meta.unit;
            tmh2.originX = this.meta.originX;
            tmh2.originY = this.meta.originY;
            tmh2.originZ = this.meta.originZ;
            tmh2.source = this.meta.source;
            tmh2.ticks.addAll(list);
            this.profile.putTape(this.tapeName, tmh2);
            long l = System.currentTimeMillis();
            if (this.uploadDirty || l - this.lastUpload > 180000L) {
               this.uploadDirty = false;
               this.lastUpload = l;
               this.profile.uploadTape(this.tapeName, tmh2);
            }
         }
      }
   }

   public void finish() {
      while (!this.pendingPresses.isEmpty()) {
         this.pendingPresses.pollFirst();
         this.failures++;
      }

      if (this.recorded > 0 && !this.sessionCounted) {
         this.sessionCounted = true;
         this.profile.add("sessions", 1L);
      }

      this.uploadDirty = this.recorded > 0;
      this.save();
   }

   public int seconds() {
      return this.recorded / 20;
   }
}
