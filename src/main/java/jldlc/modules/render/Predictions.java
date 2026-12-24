package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.PredictionRay;
import jldlc.internal.ProjectileProfile;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.TextFormat;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class Predictions extends Module {
   private static Predictions INSTANCE;
   private final BoolSetting pearlsSetting = this.add(new BoolSetting("Pearls", true));
   private final BoolSetting bowsSetting = this.add(new BoolSetting("Bows", true));
   private final BoolSetting tridentsSetting = this.add(new BoolSetting("Tridents", true));
   private final BoolSetting throwablesSetting = this.add(new BoolSetting("Throwables", true));
   private final BoolSetting flyingPearlsSetting = this.add(new BoolSetting("Flying pearls", true));
   private final BoolSetting pathSetting = this.add(new BoolSetting("Path", true));
   private final BoolSetting timeSetting = this.add(new BoolSetting("Time", false));
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Theme"));
   private static final int MAX_STEPS = 240;
   private static final FontFace FONT = FontRegistry.semibold(6.0F);
   private static final ProjectileProfile THROWABLE_PROFILE = new ProjectileProfile(1.5, 0.03, 0.99, 0.8, 0.0F, false);
   private static final ProjectileProfile POTION_PROFILE = new ProjectileProfile(0.5, 0.05, 0.99, 0.8, -20.0F, false);
   private static final ProjectileProfile XP_BOTTLE_PROFILE = new ProjectileProfile(0.7, 0.07, 0.99, 0.8, -20.0F, false);
   private static final ProjectileProfile TRIDENT_PROFILE = new ProjectileProfile(2.5, 0.05, 0.99, 0.99, 0.0F, true);
   private static final float[] MULTISHOT_ANGLES = new float[]{0.0F, -10.0F, 10.0F};
   private final PredictionRay[] ownRays = new PredictionRay[]{new PredictionRay(), new PredictionRay(), new PredictionRay()};
   private final List<PredictionRay> pearlRays = new ArrayList<>();
   private boolean multishot;
   private int rayCount = 1;
   private final List<ThrownEnderpearl> flyingPearls = new ArrayList<>();
   private final List<Entity> entities = new ArrayList<>();
   private final List<AABB> hitboxes = new ArrayList<>();
   private long lastScanTick = Long.MIN_VALUE;
   private ProjectileProfile lastProfile;
   private boolean lastMultishot;
   private int lastRayCount;
   private long cachedScanTick = Long.MIN_VALUE;
   private Vec3 lastEyePos;
   private Vec3 lastVelocity;
   private float lastPitch;
   private float lastYaw;
   private boolean lastOnGround;
   private long lastFrame = -1L;
   private final float[] scratchPoint = new float[2];
   private final float[] scratchSegment = new float[4];
   private final float[] scratchPoint2 = new float[2];

   public Predictions() {
      super("Predictions", "Where throws and shots will land", Category.RENDER);
      INSTANCE = this;
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Predictions predictions = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (predictions != null
         && predictions.isEnabled()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != predictions.lastFrame) {
            predictions.lastFrame = FrameClock.frame();
            predictions.update(arg, client, arg2.getGameTimeDeltaPartialTick(true));
         }
      }
   }

   private void update(GuiGraphics arg, Minecraft arg2, float f) {
      LocalPlayer player = arg2.player;
      long l = arg2.level.getGameTime();
      if (l != this.lastScanTick) {
         this.lastScanTick = l;
         this.scanEntities(arg2);
      }

      ProjectileProfile rnb2 = null;
      ItemStack stack = ItemStack.EMPTY;
      this.multishot = false;
      this.rayCount = 1;

      for (InteractionHand hand : InteractionHand.values()) {
         ItemStack stack2 = player.getItemInHand(hand);
         rnb2 = this.heldItemProfile(player, stack2);
         if (rnb2 != null) {
            break;
         }
      }

      if (rnb2 != null || !this.pearlRays.isEmpty()) {
         CameraProjection usn2;
         try {
            usn2 = CameraProjection.capture(f, arg.guiWidth(), arg.guiHeight());
         } catch (Throwable throwable) {
            return;
         }

         Draw2D.beginFrame();
         Draw2D.beginBatch();

         try {
            this.drawRays(arg, arg2, player, usn2, rnb2, f);
         } finally {
            Draw2D.endBatch();
         }
      }
   }

   private void drawRays(GuiGraphics arg, Minecraft arg2, LocalPlayer arg3, CameraProjection arg4, ProjectileProfile arg5, float f) {
      int i = this.colorSetting.color() | 0xFF000000;

      for (PredictionRay rmy2 : this.pearlRays) {
         this.drawRay(arg, arg4, rmy2, Colors.lerp(i, -1, 0.25F), 0.7F, 0);
      }

      if (arg5 != null) {
         Vec3 vec5 = arg3.getEyePosition(f).subtract(0.0, 0.1, 0.0);
         float f3 = arg3.getXRot();
         float f2 = arg3.getYRot();
         Vec3 vec = arg3.getDeltaMovement();
         boolean flag = Objects.equals(arg5, this.lastProfile)
            && this.lastMultishot == this.multishot
            && this.lastRayCount == this.rayCount
            && this.cachedScanTick == this.lastScanTick
            && vec5.equals(this.lastEyePos)
            && vec.equals(this.lastVelocity)
            && f3 == this.lastPitch
            && f2 == this.lastYaw
            && this.lastOnGround == arg3.onGround();
         this.lastProfile = arg5;
         this.lastMultishot = this.multishot;
         this.lastRayCount = this.rayCount;
         this.cachedScanTick = this.lastScanTick;
         this.lastEyePos = vec5;
         this.lastVelocity = vec;
         this.lastPitch = f3;
         this.lastYaw = f2;
         this.lastOnGround = arg3.onGround();
         if (flag) {
            for (int i3 = 0; i3 < (this.multishot ? this.rayCount : 1); i3++) {
               this.drawRay(arg, arg4, this.ownRays[i3], i, i3 == 0 ? 1.0F : 0.85F, 3);
            }

            return;
         }

         if (this.multishot) {
            Vec3 vec2 = directionVector(f3, f2);
            Vec3 vec3 = directionVector(f3 - 90.0F, f2);

            for (int i2 = 0; i2 < this.rayCount; i2++) {
               Vec3 vec4 = rotateAround(vec2, vec3, MULTISHOT_ANGLES[i2] * (float) (Math.PI / 180.0));
               this.simulate(arg2.level, arg3, vec5, vec4.scale(arg5.rnc), arg5, this.ownRays[i2]);
               this.drawRay(arg, arg4, this.ownRays[i2], i, i2 == 0 ? 1.0F : 0.85F, 3);
            }
         } else {
            Vec3 vec6 = throwDirection(f3 + arg5.rng, f2, f3);
            Vec3 vec7 = vec6.scale(arg5.rnc);
            vec7 = vec7.add(vec.x, arg3.onGround() ? 0.0 : vec.y, vec.z);
            this.simulate(arg2.level, arg3, vec5, vec7, arg5, this.ownRays[0]);
            this.drawRay(arg, arg4, this.ownRays[0], i, 1.0F, 3);
         }
      }
   }

   private static Vec3 directionVector(float f, float g) {
      float f2 = (float) (Math.PI / 180.0);
      float f3 = f * f2;
      float f4 = -g * f2;
      float f5 = Mth.cos(f4);
      float f6 = Mth.sin(f4);
      float f7 = Mth.cos(f3);
      float f8 = Mth.sin(f3);
      return new Vec3(f6 * f7, -f8, f5 * f7);
   }

   private static Vec3 rotateAround(Vec3 arg, Vec3 arg2, float f) {
      if (f == 0.0F) {
         return arg;
      } else {
         double d = Math.cos(f);
         double d2 = Math.sin(f);
         Vec3 vec = arg2.cross(arg);
         return arg.scale(d).add(vec.scale(d2)).add(arg2.scale(arg2.dot(arg) * (1.0 - d)));
      }
   }

   private ProjectileProfile heldItemProfile(LocalPlayer arg, ItemStack arg2) {
      if (arg2.isEmpty()) {
         return null;
      } else if (arg2.getItem() instanceof BowItem) {
         if (this.bowsSetting.get() && arg.isUsingItem() && arg.getUseItem() == arg2) {
            float f = BowItem.getPowerForTime(arg.getTicksUsingItem());
            return f < 0.1F ? null : new ProjectileProfile(f * 3.0, 0.05, 0.99, 0.6, 0.0F, true);
         } else {
            return null;
         }
      } else if (arg2.getItem() instanceof CrossbowItem) {
         if (this.bowsSetting.get() && CrossbowItem.isCharged(arg2)) {
            ChargedProjectiles chargedProjectilesComponent = (ChargedProjectiles)arg2.get(DataComponents.CHARGED_PROJECTILES);
            if (chargedProjectilesComponent != null && chargedProjectilesComponent.contains(Items.FIREWORK_ROCKET)) {
               return null;
            } else {
               this.multishot = true;
               this.rayCount = chargedProjectilesComponent != null && chargedProjectilesComponent.getItems().size() >= 3 ? 3 : 1;
               return new ProjectileProfile(3.15, 0.05, 0.99, 0.6, 0.0F, true);
            }
         } else {
            return null;
         }
      } else if (!(arg2.getItem() instanceof TridentItem)) {
         if (arg2.getItem() instanceof EnderpearlItem) {
            return this.pearlsSetting.get() ? THROWABLE_PROFILE : null;
         } else if (!this.throwablesSetting.get()) {
            return null;
         } else if (arg2.getItem() instanceof SnowballItem || arg2.getItem() instanceof EggItem) {
            return THROWABLE_PROFILE;
         } else if (arg2.getItem() instanceof ThrowablePotionItem) {
            return POTION_PROFILE;
         } else {
            return arg2.getItem() instanceof ExperienceBottleItem ? XP_BOTTLE_PROFILE : null;
         }
      } else {
         return this.tridentsSetting.get() && arg.isUsingItem() && arg.getUseItem() == arg2 ? TRIDENT_PROFILE : null;
      }
   }

   private void scanEntities(Minecraft arg) {
      this.entities.clear();
      this.hitboxes.clear();
      this.flyingPearls.clear();
      AABB box = arg.player.getBoundingBox().inflate(96.0, 64.0, 96.0);

      for (Entity entity : arg.level.getEntities(arg.player, box)) {
         if (entity instanceof LivingEntity living && living.isAlive() && !entity.isSpectator() && entity.isPickable()) {
            this.entities.add(entity);
            this.hitboxes.add(entity.getBoundingBox().inflate(0.3));
         } else if (entity instanceof ThrownEnderpearl enderPearl && this.flyingPearlsSetting.get() && !enderPearl.isRemoved()) {
            this.flyingPearls.add(enderPearl);
         }
      }

      while (this.pearlRays.size() < this.flyingPearls.size()) {
         this.pearlRays.add(new PredictionRay());
      }

      while (this.pearlRays.size() > this.flyingPearls.size()) {
         this.pearlRays.remove(this.pearlRays.size() - 1);
      }

      for (int i = 0; i < this.flyingPearls.size(); i++) {
         ThrownEnderpearl enderPearl2 = this.flyingPearls.get(i);
         ProjectileProfile rnb2 = new ProjectileProfile(0.0, enderPearl2.getGravity(), 0.99, 0.8, 0.0F, false);
         this.simulate(arg.level, enderPearl2.getOwner(), enderPearl2.position(), enderPearl2.getDeltaMovement(), rnb2, this.pearlRays.get(i));
      }
   }

   private static Vec3 throwDirection(float f, float g, float h) {
      float f2 = (float) (Math.PI / 180.0);
      double d = -Mth.sin(g * f2) * Mth.cos(h * f2);
      double d2 = -Mth.sin(f * f2);
      double d3 = Mth.cos(g * f2) * Mth.cos(h * f2);
      return new Vec3(d, d2, d3).normalize();
   }

   private void simulate(Level arg, Entity arg2, Vec3 arg3, Vec3 arg4, ProjectileProfile arg5, PredictionRay arg6) {
      arg6.n = 0;
      arg6.hit = Type.MISS;
      arg6.entity = null;
      double d = arg3.x;
      double d2 = arg3.y;
      double d3 = arg3.z;
      double d4 = arg4.x;
      double d5 = arg4.y;
      double d6 = arg4.z;
      arg6.add(d, d2, d3);
      boolean flag = false;
      int i = arg.getMinY() - 32;

      for (int i2 = 1; i2 <= 240; i2++) {
         if (!arg5.rnh) {
            double d7 = flag ? arg5.rnf : arg5.rne;
            d5 -= arg5.rnd;
            d4 *= d7;
            d5 *= d7;
            d6 *= d7;
         }

         double d18 = d + d4;
         double d8 = d2 + d5;
         double d9 = d3 + d6;
         Vec3 vec = new Vec3(d, d2, d3);
         Vec3 vec2 = new Vec3(d18, d8, d9);
         BlockHitResult hit2 = arg.clip(
            arg2 == null
               ? new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, CollisionContext.empty())
               : new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, arg2)
         );
         double d10 = hit2.getType() == Type.MISS ? Double.MAX_VALUE : hit2.getLocation().distanceToSqr(vec);
         Entity entity2 = null;
         Vec3 vec3 = null;
         double d11 = Math.min(d, d18);
         double d12 = Math.min(d2, d8);
         double d13 = Math.min(d3, d9);
         double d14 = Math.max(d, d18);
         double d15 = Math.max(d2, d8);
         double d16 = Math.max(d3, d9);
         int i3 = 0;

         for (int i4 = this.entities.size(); i3 < i4; i3++) {
            Entity entity3 = this.entities.get(i3);
            if (entity3 != arg2 || i2 >= 5) {
               AABB box = this.hitboxes.get(i3);
               if (!(box.maxX < d11)
                  && !(box.minX > d14)
                  && !(box.maxY < d12)
                  && !(box.minY > d15)
                  && !(box.maxZ < d13)
                  && !(box.minZ > d16)) {
                  Optional opt = box.clip(vec, vec2);
                  if (opt.isPresent()) {
                     double d17 = ((Vec3)opt.get()).distanceToSqr(vec);
                     if (d17 < d10) {
                        d10 = d17;
                        entity2 = entity3;
                        vec3 = (Vec3)opt.get();
                     }
                  }
               }
            }
         }

         if (entity2 != null) {
            arg6.hit = Type.ENTITY;
            arg6.entity = entity2;
            arg6.hitX = vec3.x;
            arg6.hitY = vec3.y;
            arg6.hitZ = vec3.z;
            arg6.add(vec3.x, vec3.y, vec3.z);
            arg6.ticks = i2;
            return;
         }

         if (hit2.getType() != Type.MISS) {
            Vec3 vec4 = hit2.getLocation();
            arg6.hit = Type.BLOCK;
            arg6.hitX = vec4.x;
            arg6.hitY = vec4.y;
            arg6.hitZ = vec4.z;
            arg6.face = hit2.getDirection();
            arg6.add(vec4.x, vec4.y, vec4.z);
            arg6.ticks = i2;
            return;
         }

         d = d18;
         d2 = d8;
         d3 = d9;
         arg6.add(d18, d8, d9);
         if (arg5.rnh) {
            double d19 = flag ? arg5.rnf : arg5.rne;
            d4 *= d19;
            d5 *= d19;
            d6 *= d19;
            d5 -= arg5.rnd;
         }

         flag = arg.getFluidState(BlockPos.containing(d18, d8, d9)).is(FluidTags.WATER);
         if (d8 < i) {
            return;
         }
      }
   }

   private void drawRay(GuiGraphics arg, CameraProjection arg2, PredictionRay arg3, int i, float f, int j) {
      if (arg3.n >= 2) {
         Draw2D.pushAlpha(f);
         if (this.pathSetting.get()) {
            this.drawPath(arg, arg2, arg3, i, j);
         }

         if (arg3.hit == Type.BLOCK) {
            this.drawImpactMark(arg, arg2, arg3.hitX, arg3.hitY, arg3.hitZ, arg3.face, 0.32, i);
         } else if (arg3.hit == Type.ENTITY && arg3.entity != null) {
            Vec3 vec = arg3.entity.position();
            int i2 = Colors.lerp(i, -45730, 0.65F);
            this.drawImpactMark(arg, arg2, vec.x, vec.y + 0.02, vec.z, Direction.UP, arg3.entity.getBbWidth() * 0.5 + 0.25, i2);
         }

         if (this.timeSetting.get() && arg3.hit != Type.MISS && arg2.project(arg3.hitX, arg3.hitY, arg3.hitZ, this.scratchPoint)) {
            String text = TextFormat.fixed(arg3.ticks / 20.0, 1) + Localization.unit("s");
            float f2 = FONT.width(text);
            FONT.draw(arg, text, this.scratchPoint[0] - f2 * 0.5F + 0.5F, FONT.centerTop(this.scratchPoint[1] + 12.0F) + 0.5F, -1879048192);
            FONT.draw(arg, text, this.scratchPoint[0] - f2 * 0.5F, FONT.centerTop(this.scratchPoint[1] + 12.0F), -268435457);
         }

         Draw2D.popAlpha();
      }
   }

   private void drawPath(GuiGraphics arg, CameraProjection arg2, PredictionRay arg3, int i, int j) {
      double[] ds = arg3.pts;
      double d = 0.0;

      for (int i2 = Math.max(1, j); i2 < arg3.n; i2++) {
         double d2 = ds[(i2 - 1) * 3];
         double d3 = ds[(i2 - 1) * 3 + 1];
         double d4 = ds[(i2 - 1) * 3 + 2];
         double d5 = ds[i2 * 3];
         double d6 = ds[i2 * 3 + 1];
         double d7 = ds[i2 * 3 + 2];
         d += Math.sqrt((d5 - d2) * (d5 - d2) + (d6 - d3) * (d6 - d3) + (d7 - d4) * (d7 - d4));
         if (arg2.projectSegment(d2, d3, d4, d5, d6, d7, 0.2F, this.scratchSegment, this.scratchPoint2)) {
            float f = (float)Math.min(1.0, d / 3.0);
            float f2 = arg2.unitsPerBlock(d5, d6, d7);
            float f3 = Math.max(0.9F, Math.min(2.0F, f2 * 0.03F));
            Draw2D.line(arg, this.scratchSegment[0], this.scratchSegment[1], this.scratchSegment[2], this.scratchSegment[3], f3, Colors.withAlpha(i, Math.round(210.0F * f)));
         }
      }
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private void drawImpactMark(GuiGraphics arg, CameraProjection arg2, double d, double e, double f, Direction arg3, double g, int i) {
      double d2;
      double d3;
      double d4;
      double d5;
      double d6;
      double d7;
      switch (arg3.getAxis()) {
         case Y:
            d2 = 1.0;
            d3 = 0.0;
            d4 = 0.0;
            d5 = 0.0;
            d6 = 0.0;
            d7 = 1.0;
            break;
         case Z:
            d2 = 1.0;
            d3 = 0.0;
            d4 = 0.0;
            d5 = 0.0;
            d6 = 1.0;
            d7 = 0.0;
            break;
         default:
            d2 = 0.0;
            d3 = 0.0;
            d4 = 1.0;
            d5 = 0.0;
            d6 = 1.0;
            d7 = 0.0;
      }

      d += arg3.getStepX() * 0.01;
      e += arg3.getStepY() * 0.01;
      f += arg3.getStepZ() * 0.01;
      float f2 = arg2.unitsPerBlock(d, e, f);
      if (!(f2 <= 0.0F)) {
         float f3 = Math.max(1.1F, Math.min(3.2F, f2 * 0.05F));
         int i2 = Colors.withAlpha(i, 235);
         byte b = 36;
         double d8 = 0.0;
         double d9 = 0.0;
         double d10 = 0.0;

         for (int i3 = 0; i3 <= b; i3++) {
            double d11 = (Math.PI * 2) * i3 / b;
            double d12 = d + (Math.cos(d11) * d2 + Math.sin(d11) * d5) * g;
            double d13 = e + (Math.cos(d11) * d3 + Math.sin(d11) * d6) * g;
            double d14 = f + (Math.cos(d11) * d4 + Math.sin(d11) * d7) * g;
            if (i3 > 0 && arg2.projectSegment(d8, d9, d10, d12, d13, d14, 0.1F, this.scratchSegment, this.scratchPoint2)) {
               Draw2D.line(arg, this.scratchSegment[0], this.scratchSegment[1], this.scratchSegment[2], this.scratchSegment[3], f3, i2);
            }

            d8 = d12;
            d9 = d13;
            d10 = d14;
         }

         double d18 = g * 0.7071;

         for (byte b2 = -1; b2 <= 1; b2 += 2) {
            double d19 = d + (d2 + d5 * b2) * d18;
            double d20 = e + (d3 + d6 * b2) * d18;
            double d21 = f + (d4 + d7 * b2) * d18;
            double d15 = d - (d2 + d5 * b2) * d18;
            double d16 = e - (d3 + d6 * b2) * d18;
            double d17 = f - (d4 + d7 * b2) * d18;
            if (arg2.projectSegment(d19, d20, d21, d15, d16, d17, 0.1F, this.scratchSegment, this.scratchPoint2)) {
               Draw2D.line(arg, this.scratchSegment[0], this.scratchSegment[1], this.scratchSegment[2], this.scratchSegment[3], f3, i2);
            }
         }
      }
   }
}
