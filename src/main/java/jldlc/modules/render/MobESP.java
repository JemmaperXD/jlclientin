package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.Colors;
import jldlc.internal.EntityFxRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.ItemListKind;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.DeltaTracker;

public class MobESP extends Module {
   private static MobESP instance;
   private final SetSetting mobs = this.add(
      new SetSetting(
         "Mobs",
         ItemListKind.MOBS,
         "minecraft:villager",
         "minecraft:zombie_villager",
         "minecraft:wandering_trader",
         "minecraft:iron_golem",
         "minecraft:snow_golem",
         "minecraft:magma_cube",
         "minecraft:wolf",
         "minecraft:cat",
         "minecraft:horse",
         "minecraft:donkey",
         "minecraft:mule",
         "minecraft:llama",
         "minecraft:parrot",
         "minecraft:allay",
         "minecraft:axolotl",
         "minecraft:shulker"
      )
   );
   private final EnumSetting mode = this.add(new EnumSetting("Mode", "Outline", "Outline", "Box"));
   private final BoolSetting mobColors = this.add(new BoolSetting("Mob colors", true));
   private final ThemeSetting color = this.add(new ThemeSetting("Color", "Theme"));
   private final BoolSetting onlyOwned = this.add(new BoolSetting("Only owned", false));
   private final NumberSetting range = this.add(new NumberSetting("Range", 96.0, 16.0, 256.0, 8.0).suffix("blocks"));
   private final NumberSetting outline = this.add(new NumberSetting("Outline", 1.0, 0.0, 1.0, 0.05).percent());
   private final NumberSetting width = this.add(new NumberSetting("Width", 1.5, 0.5, 4.0, 0.1));
   private final NumberSetting fill = this.add(new NumberSetting("Fill", 0.12, 0.0, 0.6, 0.01).percent());
   private final NumberSetting glow = this.add(new NumberSetting("Glow", 0.4, 0.0, 1.0, 0.05).percent());
   private boolean[] typeFlags = new boolean[0];
   private int flagsVersion = -1;
   private long lastFrame = -1L;
   private final double[][] corners = new double[8][3];
   private final float[][] projectedCorners = new float[8][2];
   private final boolean[] cornerVisible = new boolean[8];
   private final float[] segmentCoords = new float[4];
   private final float[] segmentScratch = new float[2];
   private static final int[][] EDGES = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private static final int[][] FACES = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};

   public MobESP() {
      super("MobESP", "Chosen mobs through walls, each in its colour", Category.RENDER);
      instance = this;
      this.color.visibleWhen(() -> !this.mobColors.get());
      this.outline.visibleWhen(() -> this.mode.is("Outline"));
      this.glow.visibleWhen(() -> this.mode.is("Outline"));
   }

   public static MobESP get() {
      return instance;
   }

   public boolean picks(Entity arg) {
      if (arg instanceof LivingEntity living && !(arg instanceof Player) && living.isAlive() && !arg.isRemoved()) {
         if (this.flagsVersion != this.mobs.version()) {
            this.refreshTypeFlags();
         }

         int i = BuiltInRegistries.ENTITY_TYPE.getId(arg.getType());
         return i >= 0 && i < this.typeFlags.length && this.typeFlags[i] ? !this.onlyOwned.get() || isOwned(arg) : false;
      } else {
         return false;
      }
   }

   public int colorOf(Entity arg) {
      return this.mobColors.get() ? kindColor(arg) : this.color.color() | 0xFF000000;
   }

   private void refreshTypeFlags() {
      boolean[] flags = new boolean[BuiltInRegistries.ENTITY_TYPE.size()];

      for (String text : this.mobs.ids()) {
         Identifier id = Identifier.tryParse(text);
         if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            int i = BuiltInRegistries.ENTITY_TYPE.getId((EntityType)BuiltInRegistries.ENTITY_TYPE.getValue(id));
            if (i >= 0 && i < flags.length) {
               flags[i] = true;
            }
         }
      }

      this.typeFlags = flags;
      this.flagsVersion = this.mobs.version();
   }

   private static boolean isOwned(Entity arg) {
      return !(arg instanceof TamableAnimal tameable && tameable.isTame()) && !(arg instanceof AbstractHorse abstractHorse && abstractHorse.isTamed())
         ? arg.hasCustomName() || arg instanceof Mob mob && mob.isLeashed()
         : true;
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static int kindColor(Entity arg) {
      EntityType entityType = arg.getType();
      if (entityType == EntityType.VILLAGER || entityType == EntityType.WANDERING_TRADER) {
         return -12723068;
      } else if (entityType == EntityType.ZOMBIE_VILLAGER) {
         return -6563510;
      } else if (entityType == EntityType.MAGMA_CUBE) {
         return -48077;
      } else if (entityType == EntityType.SLIME) {
         return -7607718;
      } else if (entityType == EntityType.IRON_GOLEM) {
         return -1517372;
      } else if (entityType == EntityType.SNOW_GOLEM) {
         return -1641217;
      } else if (entityType == EntityType.BLAZE) {
         return -20163;
      } else if (entityType == EntityType.WOLF || entityType == EntityType.CAT || entityType == EntityType.OCELOT || entityType == EntityType.FOX) {
         return -15253;
      } else if (entityType == EntityType.HORSE
         || entityType == EntityType.DONKEY
         || entityType == EntityType.MULE
         || entityType == EntityType.LLAMA
         || entityType == EntityType.TRADER_LLAMA
         || entityType == EntityType.CAMEL
         || entityType == EntityType.SKELETON_HORSE
         || entityType == EntityType.ZOMBIE_HORSE) {
         return -3632802;
      } else if (entityType == EntityType.PARROT || entityType == EntityType.ALLAY) {
         return -11544321;
      } else if (entityType == EntityType.AXOLOTL) {
         return -29992;
      } else if (entityType == EntityType.BEE) {
         return -11443;
      } else if (entityType == EntityType.SHULKER || entityType == EntityType.ENDERMAN || entityType == EntityType.ENDERMITE) {
         return -5018625;
      } else if (entityType == EntityType.PIGLIN || entityType == EntityType.PIGLIN_BRUTE || entityType == EntityType.ZOMBIFIED_PIGLIN) {
         return -11443;
      } else if (entityType == EntityType.COW || entityType == EntityType.MOOSHROOM) {
         return -4158870;
      } else if (entityType == EntityType.PIG || entityType == EntityType.HOGLIN) {
         return -25932;
      } else if (entityType == EntityType.SHEEP || entityType == EntityType.CHICKEN) {
         return -724502;
      } else if (entityType != EntityType.WITHER && entityType != EntityType.ENDER_DRAGON && entityType != EntityType.WARDEN) {
         MobCategory spawnGroup = entityType.getCategory();

         return switch (spawnGroup) {
            case MONSTER -> -41378;
            case CREATURE -> -8587360;
            case WATER_CREATURE, UNDERGROUND_WATER_CREATURE, WATER_AMBIENT, AXOLOTLS -> -11691009;
            case AMBIENT -> -5197638;
            default -> -1;
         };
      } else {
         return -53910;
      }
   }

   private List<LivingEntity> collectMobs(Minecraft arg, Vec3 arg2, double d) {
      ArrayList<LivingEntity> list = new ArrayList<>();
      double d2 = d * d;

      for (Entity entity : arg.level.entitiesForRendering()) {
         if (entity != arg.getCameraEntity() && this.picks(entity) && entity.distanceToSqr(arg2) <= d2) {
            list.add((LivingEntity)entity);
         }
      }

      list.sort((arg2x, arg3) -> Double.compare(arg2x.distanceToSqr(arg2), arg3.distanceToSqr(arg2)));
      return list;
   }

   public static void afterExtraction(LevelRenderState arg) {
      MobESP mobESP = instance;
      Minecraft client = Minecraft.getInstance();
      if (mobESP != null && mobESP.isEnabled() && mobESP.mode.is("Outline") && client.level != null && client.player != null) {
         Vec3 vec = client.gameRenderer.getMainCamera().position();
         List list = mobESP.collectMobs(client, vec, mobESP.range.get());
         if (!list.isEmpty()) {
            EntityFxRenderer.style(4).set((float)mobESP.fill.get(), (float)mobESP.outline.get(), (float)mobESP.width.get(), (float)mobESP.glow.get(), 0.4F, 0.6F);
            IdentityHashMap<EntityType<?>, ArrayList<LivingEntityRenderState>> identityHashMap = new IdentityHashMap<>();

            for (EntityRenderState entityRenderState : arg.entityRenderStates) {
               if (entityRenderState instanceof LivingEntityRenderState livingEntityRenderState && !(entityRenderState instanceof AvatarRenderState) && entityRenderState.entityType != null) {
                  identityHashMap.computeIfAbsent(entityRenderState.entityType, argx -> new ArrayList<>()).add(livingEntityRenderState);
               }
            }

            float f = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            IdentityHashMap identityHashMap2 = new IdentityHashMap();

            for (LivingEntity living : (Iterable<LivingEntity>)(list)) {
               List list2 = (List)identityHashMap.get(living.getType());
               if (list2 != null) {
                  Vec3 vec2 = living.getPosition(f);
                  LivingEntityRenderState livingEntityRenderState2 = null;
                  double d = 0.04;

                  for (LivingEntityRenderState livingEntityRenderState3 : (Iterable<LivingEntityRenderState>)(list2)) {
                     double d2 = livingEntityRenderState3.x - vec2.x;
                     double d3 = livingEntityRenderState3.y - vec2.y;
                     double d4 = livingEntityRenderState3.z - vec2.z;
                     double d5 = d2 * d2 + d3 * d3 + d4 * d4;
                     if (d5 < d && !identityHashMap2.containsKey(livingEntityRenderState3)) {
                        d = d5;
                        livingEntityRenderState2 = livingEntityRenderState3;
                     }
                  }

                  if (livingEntityRenderState2 != null) {
                     identityHashMap2.put(livingEntityRenderState2, Boolean.TRUE);
                     int i = mobESP.colorOf(living);
                     EntityFxRenderer.paint(livingEntityRenderState2, 4, i, Colors.lerp(i, -1, 0.35F));
                  }
               }
            }
         }
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      MobESP mobESP = instance;
      Minecraft client = Minecraft.getInstance();
      if (mobESP != null
         && mobESP.isEnabled()
         && mobESP.mode.is("Box")
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != mobESP.lastFrame) {
            mobESP.lastFrame = FrameClock.frame();
            float f = arg2.getGameTimeDeltaPartialTick(true);

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(f, arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            List list = mobESP.collectMobs(client, usn2.camera(), mobESP.range.get());
            if (!list.isEmpty()) {
               Draw2D.beginFrame();
               Draw2D.beginBatch();

               try {
                  for (int i = list.size() - 1; i >= 0; i--) {
                     LivingEntity living = (LivingEntity)list.get(i);
                     mobESP.renderBox(arg, usn2, living, living.getPosition(f), mobESP.colorOf(living));
                  }
               } finally {
                  Draw2D.endBatch();
               }
            }
         }
      }
   }

   private void renderBox(GuiGraphics arg, CameraProjection arg2, LivingEntity arg3, Vec3 arg4, int i) {
      double d = arg3.getBbWidth() * 0.5 + 0.02;
      double d2 = arg3.getBbHeight() + 0.02;

      for (int i2 = 0; i2 < 8; i2++) {
         this.corners[i2][0] = (i2 & 1) == 0 ? arg4.x - d : arg4.x + d;
         this.corners[i2][1] = (i2 & 2) == 0 ? arg4.y : arg4.y + d2;
         this.corners[i2][2] = (i2 & 4) == 0 ? arg4.z - d : arg4.z + d;
         this.cornerVisible[i2] = arg2.depth(this.corners[i2][0], this.corners[i2][1], this.corners[i2][2]) > 0.05F
            && arg2.project(this.corners[i2][0], this.corners[i2][1], this.corners[i2][2], this.projectedCorners[i2]);
      }

      float f = (float)this.fill.get();
      if (f > 0.005F) {
         Vec3 vec = arg2.camera();
         int i3 = Colors.withAlpha(i, Math.round(255.0F * f));
         int i4 = Colors.withAlpha(i, Math.round(255.0F * f * 0.25F));

         for (int i5 = 0; i5 < 6; i5++) {
            int[] is = FACES[i5];
            if (this.cornerVisible[is[0]] && this.cornerVisible[is[1]] && this.cornerVisible[is[2]] && this.cornerVisible[is[3]] && faceVisible(i5, vec, arg4, d, d2)) {
               Draw2D.quad(
                  arg,
                  this.projectedCorners[is[0]][0],
                  this.projectedCorners[is[0]][1],
                  (is[0] & 2) != 0 ? i3 : i4,
                  this.projectedCorners[is[1]][0],
                  this.projectedCorners[is[1]][1],
                  (is[1] & 2) != 0 ? i3 : i4,
                  this.projectedCorners[is[2]][0],
                  this.projectedCorners[is[2]][1],
                  (is[2] & 2) != 0 ? i3 : i4,
                  this.projectedCorners[is[3]][0],
                  this.projectedCorners[is[3]][1],
                  (is[3] & 2) != 0 ? i3 : i4
               );
            }
         }
      }

      float f2 = (float)this.width.get();
      int i6 = Colors.withAlpha(i, 220);

      for (int[] is2 : EDGES) {
         double[] ds = this.corners[is2[0]];
         double[] ds2 = this.corners[is2[1]];
         if (arg2.projectSegment(ds[0], ds[1], ds[2], ds2[0], ds2[1], ds2[2], 0.05F, this.segmentCoords, this.segmentScratch)) {
            Draw2D.line(arg, this.segmentCoords[0], this.segmentCoords[1], this.segmentCoords[2], this.segmentCoords[3], f2, i6);
         }
      }
   }

   private static boolean faceVisible(int i, Vec3 arg, Vec3 arg2, double d, double e) {
      return switch (i) {
         case 0 -> arg.y < arg2.y;
         case 1 -> arg.y > arg2.y + e;
         case 2 -> arg.z < arg2.z - d;
         case 3 -> arg.z > arg2.z + d;
         case 4 -> arg.x < arg2.x - d;
         default -> arg.x > arg2.x + d;
      };
   }
}
