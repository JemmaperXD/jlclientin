package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.FriendList;
import jldlc.internal.ThemeManager;
import jldlc.internal.FrameClock;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;

public class Arrows extends Module {
   private static Arrows INSTANCE;
   private final NumberSetting rangeSetting = this.add(new NumberSetting("Range", 64.0, 8.0, 256.0, 8.0).suffix("m"));
   private final NumberSetting radiusSetting = this.add(new NumberSetting("Radius", 44.0, 20.0, 140.0, 2.0));
   private final NumberSetting sizeSetting = this.add(new NumberSetting("Size", 1.0, 0.6, 1.8, 0.05).percent());
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Theme"));
   private final BoolSetting friendsSetting = this.add(new BoolSetting("Friends", true));
   private final ThemeSetting friendColorSetting = this.add(new ThemeSetting("Friend color", "Mint"));
   private final BoolSetting distanceSetting = this.add(new BoolSetting("Distance", false));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Mobs", false));
   private final NumberSetting mobRangeSetting = this.add(new NumberSetting("Mob range", 64.0, 8.0, 256.0, 8.0).suffix("m"));
   private static final FontFace FONT = FontRegistry.semibold(5.6F);
   private final Map<Integer, SmoothDamp> fades = new HashMap<>();
   private final Set<Integer> seenIds = new HashSet<>();
   private long lastFrame = -1L;

   public Arrows() {
      super("Arrows", "Arrows pointing at players and mobs around you", Category.RENDER);
      INSTANCE = this;
      this.friendColorSetting.visibleWhen(this.friendsSetting::get);
      this.mobRangeSetting.visibleWhen(this.mobsSetting::get);
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Arrows arrows = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (arrows != null
         && arrows.isEnabled()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != arrows.lastFrame) {
            arrows.lastFrame = FrameClock.frame();
            arrows.draw(arg, client, arg2.getGameTimeDeltaPartialTick(true), FrameClock.delta());
         }
      } else {
         if (arrows != null) {
            arrows.fades.clear();
         }
      }
   }

   private void draw(GuiGraphics arg, Minecraft arg2, float f, float g) {
      Camera camera = arg2.gameRenderer.getMainCamera();
      Vec3 vec = camera.position();
      float f2 = camera.yRot();
      float f3 = arg.guiWidth() * 0.5F;
      float f4 = arg.guiHeight() * 0.5F;
      double d = this.rangeSetting.get();
      float f5 = (float)this.sizeSetting.get();
      ThemeManager.update(g);
      Draw2D.beginFrame();
      this.seenIds.clear();

      for (Player player : arg2.level.players()) {
         if (player != arg2.player && player != arg2.getCameraEntity() && !player.isSpectator() && player.isAlive()) {
            boolean flag = FriendList.isFriend(player);
            if (!flag || this.friendsSetting.get()) {
               int i = flag ? this.friendColorSetting.color() : this.colorSetting.color();
               this.drawArrow(arg, player, f, vec, f2, f3, f4, d, f5, g, i);
            }
         }
      }

      MobESP mobESP = MobESP.get();
      if (this.mobsSetting.get() && mobESP != null) {
         double d2 = this.mobRangeSetting.get();
         double d3 = (d2 + 4.0) * (d2 + 4.0);

         for (Entity entity : arg2.level.entitiesForRendering()) {
            if (entity != arg2.getCameraEntity() && entity.distanceToSqr(vec) <= d3 && mobESP.picks(entity)) {
               this.drawArrow(arg, entity, f, vec, f2, f3, f4, d2, f5, g, mobESP.colorOf(entity));
            }
         }
      }

      this.fades.keySet().retainAll(this.seenIds);
   }

   private void drawArrow(GuiGraphics arg, Entity arg2, float f, Vec3 arg3, float g, float h, float i, double d, float j, float k, int l) {
      Vec3 vec = arg2.getPosition(f);
      double d2 = vec.x - arg3.x;
      double d3 = vec.z - arg3.z;
      double d4 = Math.sqrt(d2 * d2 + d3 * d3 + (vec.y - arg3.y) * (vec.y - arg3.y));
      SmoothDamp vcj2 = this.fades.computeIfAbsent(arg2.getId(), integer -> new SmoothDamp(10.0F));
      this.seenIds.add(arg2.getId());
      float f2 = vcj2.step(d4 <= d, k);
      if (!(f2 <= 0.01F)) {
         double d5 = Math.toRadians(Math.toDegrees(Math.atan2(d3, d2)) - 90.0 - g);
         float f3 = (float)Math.max(0.25, 1.0 - d4 / Math.max(1.0, d));
         drawArrowShape(arg, h, i, (float)d5, (float)this.radiusSetting.get(), j, l | 0xFF000000, f2 * (0.45F + 0.55F * f3));
         if (this.distanceSetting.get()) {
            String text = Math.round(d4) + Localization.unit("m");
            float f4 = (float)this.radiusSetting.get() + 10.0F * j;
            float f5 = h + (float)Math.sin(d5) * f4;
            float f6 = i - (float)Math.cos(d5) * f4;
            float f7 = FONT.width(text);
            Draw2D.pushAlpha(f2);
            FONT.draw(arg, text, f5 - f7 * 0.5F + 0.5F, FONT.centerTop(f6) + 0.5F, -1946157056);
            FONT.draw(arg, text, f5 - f7 * 0.5F, FONT.centerTop(f6), -419430401);
            Draw2D.popAlpha();
         }
      }
   }

   private static void drawArrowShape(GuiGraphics arg, float f, float g, float h, float i, float j, int k, float l) {
      arg.pose().pushMatrix();
      arg.pose().translate(f, g);
      arg.pose().rotate(h);
      arg.pose().translate(0.0F, -i);
      Draw2D.pushAlpha(l);
      float f2 = 5.2F * j;
      float f3 = 4.2F * j;
      float f4 = 1.8F * j;
      Draw2D.shadow(arg, -f2, -f3, f2 * 2.0F, f3 * 2.0F, f3, 3.0F * j, 1174405120);
      Draw2D.line(arg, -f2, f3 * 0.5F, 0.0F, -f3 * 0.5F, f4, k);
      Draw2D.line(arg, f2, f3 * 0.5F, 0.0F, -f3 * 0.5F, f4, k);
      Draw2D.popAlpha();
      arg.pose().popMatrix();
   }
}
