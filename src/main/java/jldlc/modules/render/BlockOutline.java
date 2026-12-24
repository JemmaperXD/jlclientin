package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.HitResult.Type;

public class BlockOutline extends Module {
   private static BlockOutline INSTANCE;
   private final EnumSetting mode = this.add(new EnumSetting("Mode", "Box", "Box", "Corners", "Face"));
   private final ThemeSetting color = this.add(new ThemeSetting("Color", "Theme"));
   private final NumberSetting width = this.add(new NumberSetting("Width", 1.2, 0.5, 3.0, 0.1));
   private final NumberSetting cornerSize = this.add(new NumberSetting("Corner size", 0.25, 0.1, 0.5, 0.01).percent());
   private final NumberSetting fill = this.add(new NumberSetting("Fill", 0.12, 0.0, 0.5, 0.01).percent());
   private final NumberSetting glow = this.add(new NumberSetting("Glow", 0.5, 0.0, 1.0, 0.05).percent());
   private final BoolSetting smooth = this.add(new BoolSetting("Smooth", true));
   private final double[] boxBounds = new double[6];
   private boolean hasBox;
   private Direction hitFace = Direction.UP;
   private final SmoothDamp fade = new SmoothDamp(14.0F);
   private long lastFrame = -1L;
   private final double[][] corners = new double[8][3];
   private final float[] rcn = new float[4];
   private final float[] rco = new float[3];
   private final float[][] screenCorners = new float[8][3];
   private final boolean[] cornersVisible = new boolean[8];
   private final boolean[] facesVisible = new boolean[6];
   private static final int[][] FACE_CORNERS = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};
   private static final Direction[] FACE_DIRECTIONS = new Direction[]{
      Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
   };
   private static final int[][] EDGES = new int[][]{
      {0, 1, 0, 2},
      {2, 3, 1, 2},
      {4, 5, 0, 3},
      {6, 7, 1, 3},
      {0, 2, 2, 4},
      {1, 3, 2, 5},
      {4, 6, 3, 4},
      {5, 7, 3, 5},
      {0, 4, 0, 4},
      {1, 5, 0, 5},
      {2, 6, 1, 4},
      {3, 7, 1, 5}
   };

   public BlockOutline() {
      super("BlockOutline", "A clean outline on the block you aim at", Category.RENDER);
      INSTANCE = this;
      this.cornerSize.visibleWhen(() -> this.mode.is("Corners"));
   }

   public static boolean vanilla() {
      return INSTANCE == null || !INSTANCE.isEnabled();
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      BlockOutline blockOutline = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (blockOutline != null
         && blockOutline.isEnabled()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != blockOutline.lastFrame) {
            blockOutline.lastFrame = FrameClock.frame();
            blockOutline.drawOutline(arg, client, arg2.getGameTimeDeltaPartialTick(true), FrameClock.delta());
         }
      } else {
         if (blockOutline != null) {
            blockOutline.hasBox = false;
            blockOutline.fade.set(0.0F);
         }
      }
   }

   private void drawOutline(GuiGraphics arg, Minecraft arg2, float f, float g) {
      AABB box = null;
      if (arg2.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK) {
         BlockPos pos = hit.getBlockPos();
         BlockState state = arg2.level.getBlockState(pos);
         if (!state.isAir() && arg2.level.getWorldBorder().isWithinBounds(pos)) {
            VoxelShape voxelShape = state.getShape(arg2.level, pos, CollisionContext.of(arg2.getCameraEntity()));
            if (!voxelShape.isEmpty()) {
               box = voxelShape.bounds().move(pos);
               this.hitFace = hit.getDirection();
            }
         }
      }

      float f2 = this.fade.step(box != null, g);
      if (box != null) {
         if (this.hasBox && this.smooth.get() && !(f2 < 0.05F)) {
            double d = 1.0 - Math.exp(-g * 26.0);
            this.boxBounds[0] = this.boxBounds[0] + (box.minX - this.boxBounds[0]) * d;
            this.boxBounds[1] = this.boxBounds[1] + (box.minY - this.boxBounds[1]) * d;
            this.boxBounds[2] = this.boxBounds[2] + (box.minZ - this.boxBounds[2]) * d;
            this.boxBounds[3] = this.boxBounds[3] + (box.maxX - this.boxBounds[3]) * d;
            this.boxBounds[4] = this.boxBounds[4] + (box.maxY - this.boxBounds[4]) * d;
            this.boxBounds[5] = this.boxBounds[5] + (box.maxZ - this.boxBounds[5]) * d;
         } else {
            this.setBox(box);
         }

         this.hasBox = true;
      }

      if (this.hasBox && !(f2 <= 0.01F)) {
         CameraProjection usn2;
         try {
            usn2 = CameraProjection.capture(f, arg.guiWidth(), arg.guiHeight());
         } catch (Throwable throwable) {
            return;
         }

         double d2 = 0.002;

         for (int i = 0; i < 8; i++) {
            this.corners[i][0] = (i & 1) == 0 ? this.boxBounds[0] - d2 : this.boxBounds[3] + d2;
            this.corners[i][1] = (i & 2) == 0 ? this.boxBounds[1] - d2 : this.boxBounds[4] + d2;
            this.corners[i][2] = (i & 4) == 0 ? this.boxBounds[2] - d2 : this.boxBounds[5] + d2;
            this.cornersVisible[i] = usn2.depth(this.corners[i][0], this.corners[i][1], this.corners[i][2]) > 0.05F
               && usn2.project3(this.corners[i][0], this.corners[i][1], this.corners[i][2], this.screenCorners[i]);
         }

         Vec3 vec = usn2.camera();

         for (int i2 = 0; i2 < 6; i2++) {
            this.facesVisible[i2] = this.isFaceVisible(i2, vec);
         }

         boolean flag = this.mode.is("Face");
         int i3 = this.color.color() | 0xFF000000;
         Draw2D.beginFrame();
         Draw2D.pushAlpha(f2);
         this.drawFill(arg, i3, flag);
         this.drawEdges(arg, usn2, i3, flag);
         Draw2D.popAlpha();
      } else {
         this.hasBox = this.hasBox && f2 > 0.01F;
      }
   }

   private void drawFill(GuiGraphics arg, int i, boolean bl) {
      float f = (float)this.fill.get();
      if (!(f <= 0.005F)) {
         for (int i2 = 0; i2 < 6; i2++) {
            if (this.facesVisible[i2] && (!bl || FACE_DIRECTIONS[i2] == this.hitFace)) {
               int[] is = FACE_CORNERS[i2];
               if (this.cornersVisible[is[0]] && this.cornersVisible[is[1]] && this.cornersVisible[is[2]] && this.cornersVisible[is[3]]) {
                  int i3 = Colors.withAlpha(i, Math.round(255.0F * f * (FACE_DIRECTIONS[i2] == this.hitFace ? 1.0F : 0.55F)));
                  Draw2D.quad(
                     arg,
                     this.screenCorners[is[0]][0],
                     this.screenCorners[is[0]][1],
                     i3,
                     this.screenCorners[is[1]][0],
                     this.screenCorners[is[1]][1],
                     i3,
                     this.screenCorners[is[2]][0],
                     this.screenCorners[is[2]][1],
                     i3,
                     this.screenCorners[is[3]][0],
                     this.screenCorners[is[3]][1],
                     i3
                  );
               }
            }
         }
      }
   }

   private void drawEdges(GuiGraphics arg, CameraProjection arg2, int i, boolean bl) {
      float f = (float)this.width.get();
      float f2 = (float)this.glow.get();
      int i2 = Colors.withAlpha(i, 225);
      int i3 = Colors.withAlpha(i, Math.round(110.0F * f2));
      boolean flag = this.mode.is("Corners");
      double d = this.cornerSize.get();

      for (int[] is2 : EDGES) {
         boolean flag2 = bl
            ? (FACE_DIRECTIONS[is2[2]] == this.hitFace || FACE_DIRECTIONS[is2[3]] == this.hitFace) && (this.facesVisible[is2[2]] || this.facesVisible[is2[3]])
            : this.facesVisible[is2[2]] || this.facesVisible[is2[3]];
         if (flag2) {
            double[] ds = this.corners[is2[0]];
            double[] ds2 = this.corners[is2[1]];
            if (flag) {
               this.drawEdge(arg, arg2, ds, ds2, 0.0, d, f, i2, i3, f2);
               this.drawEdge(arg, arg2, ds, ds2, 1.0 - d, 1.0, f, i2, i3, f2);
            } else {
               this.drawEdge(arg, arg2, ds, ds2, 0.0, 1.0, f, i2, i3, f2);
            }
         }
      }
   }

   private void drawEdge(GuiGraphics arg, CameraProjection arg2, double[] ds, double[] es, double d, double e, float f, int i, int j, float g) {
      double d2 = ds[0] + (es[0] - ds[0]) * d;
      double d3 = ds[1] + (es[1] - ds[1]) * d;
      double d4 = ds[2] + (es[2] - ds[2]) * d;
      double d5 = ds[0] + (es[0] - ds[0]) * e;
      double d6 = ds[1] + (es[1] - ds[1]) * e;
      double d7 = ds[2] + (es[2] - ds[2]) * e;
      if (arg2.projectSegment(d2, d3, d4, d5, d6, d7, 0.05F, this.rcn, this.rco)) {
         if (g > 0.02F) {
            Draw2D.additive(true);
            Draw2D.softLine(arg, this.rcn[0], this.rcn[1], this.rcn[2], this.rcn[3], f, 2.5F + 3.5F * g, j);
            Draw2D.additive(false);
         }

         Draw2D.line(arg, this.rcn[0], this.rcn[1], this.rcn[2], this.rcn[3], f, i);
      }
   }

   private void setBox(AABB arg) {
      this.boxBounds[0] = arg.minX;
      this.boxBounds[1] = arg.minY;
      this.boxBounds[2] = arg.minZ;
      this.boxBounds[3] = arg.maxX;
      this.boxBounds[4] = arg.maxY;
      this.boxBounds[5] = arg.maxZ;
   }

   private boolean isFaceVisible(int i, Vec3 arg) {
      return switch (i) {
         case 0 -> arg.y < this.boxBounds[1];
         case 1 -> arg.y > this.boxBounds[4];
         case 2 -> arg.z < this.boxBounds[2];
         case 3 -> arg.z > this.boxBounds[5];
         case 4 -> arg.x < this.boxBounds[0];
         default -> arg.x > this.boxBounds[3];
      };
   }
}
