package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.FriendList;
import jldlc.internal.Colors;
import jldlc.internal.EntityFxRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.EntityHealthReader;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.client.DeltaTracker;

public class PlayerESP extends Module {
   private static PlayerESP INSTANCE;
   private final EnumSetting modeSetting = this.add(new EnumSetting("Mode", "Outline", "Outline", "Box"));
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Theme"));
   private final BoolSetting friendsSetting = this.add(new BoolSetting("Friends", true));
   private final BoolSetting healthColorSetting = this.add(new BoolSetting("Health color", false));
   private final BoolSetting healthBarSetting = this.add(new BoolSetting("Health bar", true));
   private final NumberSetting outlineSetting = this.add(new NumberSetting("Outline", 1.0, 0.0, 1.0, 0.05).percent());
   private final NumberSetting widthSetting = this.add(new NumberSetting("Width", 1.5, 0.5, 4.0, 0.1));
   private final NumberSetting fillSetting = this.add(new NumberSetting("Fill", 0.1, 0.0, 0.6, 0.01).percent());
   private final NumberSetting glowSetting = this.add(new NumberSetting("Glow", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting glowSizeSetting = this.add(new NumberSetting("Glow size", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting animationSetting = this.add(new NumberSetting("Animation", 1.0, 0.0, 3.0, 0.1).unit("x"));
   private final NumberSetting rangeSetting = this.add(new NumberSetting("Range", 128.0, 16.0, 256.0, 8.0).suffix("blocks"));
   private final BoolSetting selfSetting = this.add(new BoolSetting("Self", false));
   static final int FRIEND = -10686326;
   private long lastFrame = -1L;
   private final float[] scratchPoint = new float[2];
   private final float[] scratchSegment = new float[4];
   private final float[] rlq = new float[2];
   private final double[][] cornerPositions = new double[8][3];
   private final float[][] cornerScreen = new float[8][2];
   private final boolean[] cornerVisible = new boolean[8];
   private static final int[][] BOX_EDGES = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private static final int[][] CUBE_FACES = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};
   private float screenMinX;
   private float screenMinY;
   private float screenMaxX;
   private float screenMaxY;
   private boolean boxOnScreen;

   public PlayerESP() {
      super("PlayerESP", "Players through walls: outline or box", Category.RENDER);
      INSTANCE = this;
      this.healthBarSetting.visibleWhen(() -> this.modeSetting.is("Box"));
      this.outlineSetting.visibleWhen(() -> this.modeSetting.is("Outline"));
      this.glowSetting.visibleWhen(() -> this.modeSetting.is("Outline"));
      this.glowSizeSetting.visibleWhen(() -> this.modeSetting.is("Outline") && this.glowSetting.get() > 0.0);
      this.animationSetting.visibleWhen(() -> this.modeSetting.is("Outline"));
   }

   private boolean shouldRender(Minecraft arg, Player arg2) {
      if (arg2 != arg.player) {
         if (!arg2.isAlive() || arg2.isSpectator() || arg2 == arg.getCameraEntity()) {
            return false;
         } else if (!this.friendsSetting.get() && FriendList.isFriend(arg2)) {
            return false;
         } else {
            double d = this.rangeSetting.get();
            return arg.player.distanceToSqr(arg2) <= d * d;
         }
      } else {
         return this.selfSetting.get() && !arg.options.getCameraType().isFirstPerson();
      }
   }

   private int playerColor(Player arg) {
      if (FriendList.isFriend(arg)) {
         return -10686326;
      } else {
         int i = this.colorSetting.color() | 0xFF000000;
         if (this.healthColorSetting.get()) {
            float f = EntityHealthReader.of(arg).fraction();
            return Colors.lerp(-45730, -10686326, f);
         } else {
            return i;
         }
      }
   }

   public static void afterExtraction(LevelRenderState arg) {
      PlayerESP playerESP = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (playerESP != null && playerESP.isEnabled() && playerESP.modeSetting.is("Outline") && client.level != null && client.player != null) {
         EntityFxRenderer.style(0)
            .set((float)playerESP.fillSetting.get(), (float)playerESP.outlineSetting.get(), (float)playerESP.widthSetting.get(), (float)playerESP.glowSetting.get(), (float)playerESP.glowSizeSetting.get(), (float)playerESP.animationSetting.get());
         int i = playerESP.colorSetting.color() | 0xFF000000;
         int i2 = playerESP.colorSetting.color2() | 0xFF000000;
         boolean flag = playerESP.healthColorSetting.get();

         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            if (entityRenderState instanceof AvatarRenderState playerEntityRenderState && client.level.getEntity(playerEntityRenderState.id) instanceof Player player && playerESP.shouldRender(client, player)) {
               boolean flag2 = FriendList.isFriend(player);
               int i3 = flag2 ? -10686326 : (flag ? Colors.lerp(-45730, -10686326, EntityHealthReader.of(player).fraction()) : i);
               int i4 = !flag2 && !flag ? i2 : Colors.lerp(i3, -1, 0.35F);
               EntityFxRenderer.paint(entityRenderState, 0, i3, i4);
            }
         }
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      PlayerESP playerESP = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (playerESP != null
         && playerESP.isEnabled()
         && !playerESP.modeSetting.is("Outline")
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != playerESP.lastFrame) {
            playerESP.lastFrame = FrameClock.frame();
            float f = arg2.getGameTimeDeltaPartialTick(true);

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(f, arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            Draw2D.beginBatch();

            try {
               for (Player player : client.level.players()) {
                  if (playerESP.shouldRender(client, player)) {
                     Vec3 vec = player.getPosition(f);
                     int i = playerESP.playerColor(player);
                     playerESP.drawPlayer(arg, usn2, player, vec, i);
                  }
               }
            } finally {
               Draw2D.endBatch();
            }
         }
      }
   }

   private void computeCorners(double d, double e, double f, double g, double h) {
      for (int i = 0; i < 8; i++) {
         this.cornerPositions[i][0] = (i & 1) == 0 ? d - g : d + g;
         this.cornerPositions[i][1] = (i & 2) == 0 ? e : e + h;
         this.cornerPositions[i][2] = (i & 4) == 0 ? f - g : f + g;
      }
   }

   private void drawPlayer(GuiGraphics arg, CameraProjection arg2, Player arg3, Vec3 arg4, int i) {
      double d = arg3.getBbWidth() * 0.5 + 0.02;
      this.computeCorners(arg4.x, arg4.y, arg4.z, d, arg3.getBbHeight() + 0.02);

      for (int i2 = 0; i2 < 8; i2++) {
         this.cornerVisible[i2] = arg2.depth(this.cornerPositions[i2][0], this.cornerPositions[i2][1], this.cornerPositions[i2][2]) > 0.05F
            && arg2.project(this.cornerPositions[i2][0], this.cornerPositions[i2][1], this.cornerPositions[i2][2], this.cornerScreen[i2]);
      }

      float f = (float)this.fillSetting.get();
      if (f > 0.005F) {
         Vec3 vec = arg2.camera();
         int i3 = Colors.withAlpha(i, Math.round(255.0F * f));
         int i4 = Colors.withAlpha(i, Math.round(255.0F * f * 0.25F));

         for (int i5 = 0; i5 < 6; i5++) {
            int[] is = CUBE_FACES[i5];
            if (this.cornerVisible[is[0]] && this.cornerVisible[is[1]] && this.cornerVisible[is[2]] && this.cornerVisible[is[3]] && this.faceVisible(i5, vec, arg4, d, arg3.getBbHeight())) {
               Draw2D.quad(
                  arg,
                  this.cornerScreen[is[0]][0],
                  this.cornerScreen[is[0]][1],
                  (is[0] & 2) != 0 ? i3 : i4,
                  this.cornerScreen[is[1]][0],
                  this.cornerScreen[is[1]][1],
                  (is[1] & 2) != 0 ? i3 : i4,
                  this.cornerScreen[is[2]][0],
                  this.cornerScreen[is[2]][1],
                  (is[2] & 2) != 0 ? i3 : i4,
                  this.cornerScreen[is[3]][0],
                  this.cornerScreen[is[3]][1],
                  (is[3] & 2) != 0 ? i3 : i4
               );
            }
         }
      }

      float f2 = (float)this.widthSetting.get();
      int i6 = Colors.withAlpha(i, 220);

      for (int[] is2 : BOX_EDGES) {
         double[] ds = this.cornerPositions[is2[0]];
         double[] ds2 = this.cornerPositions[is2[1]];
         if (arg2.projectSegment(ds[0], ds[1], ds[2], ds2[0], ds2[1], ds2[2], 0.05F, this.scratchSegment, this.rlq)) {
            Draw2D.line(arg, this.scratchSegment[0], this.scratchSegment[1], this.scratchSegment[2], this.scratchSegment[3], f2, i6);
         }
      }

      if (this.healthBarSetting.get()) {
         this.computeBounds(arg2);
         if (this.boxOnScreen) {
            this.drawHealthBar(arg, arg3);
         }
      }
   }

   private boolean faceVisible(int i, Vec3 arg, Vec3 arg2, double d, double e) {
      return switch (i) {
         case 0 -> arg.y < arg2.y;
         case 1 -> arg.y > arg2.y + e;
         case 2 -> arg.z < arg2.z - d;
         case 3 -> arg.z > arg2.z + d;
         case 4 -> arg.x < arg2.x - d;
         default -> arg.x > arg2.x + d;
      };
   }

   private void computeBounds(CameraProjection arg) {
      this.boxOnScreen = false;
      this.screenMinX = Float.MAX_VALUE;
      this.screenMinY = Float.MAX_VALUE;
      this.screenMaxX = -Float.MAX_VALUE;
      this.screenMaxY = -Float.MAX_VALUE;

      for (int i = 0; i < 8; i++) {
         if (arg.depth(this.cornerPositions[i][0], this.cornerPositions[i][1], this.cornerPositions[i][2]) <= 0.05F
            || !arg.project(this.cornerPositions[i][0], this.cornerPositions[i][1], this.cornerPositions[i][2], this.scratchPoint)) {
            return;
         }

         this.screenMinX = Math.min(this.screenMinX, this.scratchPoint[0]);
         this.screenMinY = Math.min(this.screenMinY, this.scratchPoint[1]);
         this.screenMaxX = Math.max(this.screenMaxX, this.scratchPoint[0]);
         this.screenMaxY = Math.max(this.screenMaxY, this.scratchPoint[1]);
      }

      this.boxOnScreen = this.screenMaxX - this.screenMinX > 1.0F && this.screenMaxY - this.screenMinY > 1.0F;
   }

   private void drawHealthBar(GuiGraphics arg, Player arg2) {
      float f = Mth.clamp(EntityHealthReader.of(arg2).fraction(), 0.0F, 1.0F);
      float f2 = this.screenMaxY - this.screenMinY;
      float f3 = Math.max(1.5F, Math.min(3.0F, f2 * 0.025F));
      float f4 = this.screenMinX - f3 - 3.0F;
      Draw2D.round(arg, f4 - 0.6F, this.screenMinY - 0.6F, f3 + 1.2F, f2 + 1.2F, f3 * 0.5F + 0.6F, Integer.MIN_VALUE);
      int i = Colors.lerp(-45730, -10686326, f);
      float f5 = f2 * f;
      Draw2D.round(arg, f4, this.screenMinY + f2 - f5, f3, f5, f3 * 0.5F, i);
   }
}
