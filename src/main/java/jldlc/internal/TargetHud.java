package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.misc.NameProtect;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

public final class TargetHud extends HudElement {
   public static final BoolSetting PLAYERS_ONLY = new BoolSetting("Players only", true);
   public static final BoolSetting ITEMS = new BoolSetting("Armor and hands", true);
   public static final List<Setting> OPTIONS = List.of(PLAYERS_ONLY, ITEMS);
   private static final float WIDTH = 168.0F;
   private static final float HEIGHT_WITH_ITEMS = 46.0F;
   private static final float HEIGHT_PLAIN = 40.0F;
   private static final float AVATAR_X = 8.0F;
   private static final float AVATAR_SIZE = 30.0F;
   private static final float AVATAR_RADIUS = 15.0F;
   private static final float RING_THICKNESS = 2.4F;
   private static final float DURABILITY_BAR_Y = 10.5F;
   private static final long ATTACK_MEMORY_MS = 6000L;
   private static final long TARGET_TIMEOUT_MS = 900L;
   private static final double MAX_TARGET_DISTANCE = 10.0;
   private static final int GREEN = -12595334;
   private static final int YELLOW = -865972;
   private static final int RED = -1092784;
   private static final int ABSORPTION_GOLD = -670639;
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static LivingEntity lastAttacked;
   private static long lastAttackTime;
   private LivingEntity target;
   private long lastSeenTime;
   private TargetSnapshot snapshot;
   private boolean preview;
   private int lastHurtTime;
   private final SmoothDamp health = new SmoothDamp(9.0F, 1.0F);
   private final SmoothDamp healthTrail = new SmoothDamp(4.5F, 1.0F);
   private final SmoothDamp absorption = new SmoothDamp(9.0F);
   private final SmoothDamp hitFlash = new SmoothDamp(6.0F);
   private final SmoothDamp lowHealth = new SmoothDamp(10.0F);
   private final SmoothDamp fadeOut = new SmoothDamp(9.0F);
   private long trailHoldUntil;

   TargetHud() {
      super("target", "Target", true, 1, 1, 0.0F, 44.0F);
   }

   @Override
   public List<Setting> settings() {
      return OPTIONS;
   }

   public static void onAttack(Entity arg) {
      if (arg instanceof LivingEntity living) {
         lastAttacked = living;
         lastAttackTime = System.currentTimeMillis();
      }
   }

   @Override
   void update(float f, boolean bl) {
      Minecraft client = Minecraft.getInstance();
      long l = System.currentTimeMillis();
      LivingEntity living = this.enabled.get() ? findTarget(client, l) : null;
      if (living != null) {
         this.lastSeenTime = l;
         if (living != this.target) {
            if (this.target != null) {
               this.fadeOut.set(1.0F);
            }

            this.target = living;
            this.lastHurtTime = living.hurtTime;
            HealthSnapshot vyd2 = EntityHealthReader.of(living);
            float f2 = vyd2.fraction();
            this.health.set(f2);
            this.healthTrail.set(f2);
            this.absorption.set(vyd2.unknown() ? 0.0F : Math.min(1.0F, vyd2.absorption() / vyd2.max()));
            this.lowHealth.set(f2 < 0.3F ? 1.0F : 0.0F);
         }
      } else if (this.target != null && (l - this.lastSeenTime > 900L || !isValidTarget(client, this.target))) {
         this.target = null;
      }

      this.preview = false;
      if (this.target != null) {
         this.snapshot = snapshotOf(this.target, client);
      } else if (bl && client.player != null) {
         this.snapshot = previewSnapshot(client.player);
         this.preview = true;
      }

      if (this.snapshot != null) {
         float f3 = this.snapshot.jjp ? 1.0F : Math.min(1.0F, this.snapshot.health / Math.max(1.0F, this.snapshot.maxHealth));
         float f4 = this.health.get();
         if (f3 < f4 - 0.001F && this.healthTrail.get() <= f4 + 0.001F) {
            this.trailHoldUntil = l + 350L;
            this.healthTrail.set(Math.max(this.healthTrail.get(), f4));
         }

         this.health.step(f3, f);
         if (f3 > this.healthTrail.get() || l > this.trailHoldUntil) {
            this.healthTrail.step(Math.max(f3, this.health.get()), f);
         }

         this.absorption.step(this.snapshot.jjp ? 0.0F : Math.min(1.0F, this.snapshot.absorption / Math.max(1.0F, this.snapshot.maxHealth)), f);
         this.lowHealth.step(f3 < 0.3F ? 1.0F : 0.0F, f);
         if (this.target != null && this.target.hurtTime > this.lastHurtTime) {
            this.hitFlash.set(1.0F);
         }

         this.lastHurtTime = this.target != null ? this.target.hurtTime : 0;
         this.hitFlash.step(0.0F, f);
         this.fadeOut.step(0.0F, f);
      }
   }

   private static LivingEntity findTarget(Minecraft arg, long l) {
      if (lastAttacked != null && l - lastAttackTime < 6000L && isValidTarget(arg, lastAttacked)) {
         return lastAttacked;
      } else if (arg.crosshairPickEntity instanceof LivingEntity living && !(living instanceof ArmorStand) && isValidTarget(arg, living)) {
         return living;
      } else {
         LocalPlayer player3 = arg.player;
         if (player3 != null && arg.level != null) {
            Vec3 vec3 = player3.getEyePosition();
            Vec3 vec = player3.getViewVector(1.0F);
            Player player = null;
            double d = Math.cos(Math.toRadians(5.0));

            for (Player player2 : arg.level.players()) {
               if (player2 != player3 && isValidTarget(arg, player2)) {
                  Vec3 vec2 = player2.getBoundingBox().getCenter().subtract(vec3);
                  double d2 = vec2.length();
                  if (!(d2 > 10.0) && !(d2 < 0.01)) {
                     double d3 = vec2.scale(1.0 / d2).dot(vec);
                     if (d3 > d && player3.hasLineOfSight(player2)) {
                        d = d3;
                        player = player2;
                     }
                  }
               }
            }

            return player;
         } else {
            return null;
         }
      }
   }

   private static boolean isValidTarget(Minecraft arg, LivingEntity arg2) {
      if (arg.level == null
         || arg.player == null
         || arg2 == arg.player
         || !arg2.isAlive()
         || arg2.isRemoved()
         || arg.level.getEntity(arg2.getId()) != arg2) {
         return false;
      } else {
         return PLAYERS_ONLY.get() && !(arg2 instanceof Player) ? false : arg.player.distanceToSqr(arg2) < 576.0;
      }
   }

   private static TargetSnapshot snapshotOf(LivingEntity arg, Minecraft arg2) {
      PlayerSkin skinTextures = arg instanceof AbstractClientPlayer abstractClientPlayer ? abstractClientPlayer.getSkin() : null;
      HealthSnapshot vyd2 = EntityHealthReader.of(arg);
      ItemStack[] stacks = new ItemStack[4];

      for (int i = 0; i < 4; i++) {
         stacks[i] = arg.getItemBySlot(ARMOR_SLOTS[i]);
      }

      float f = arg2.player != null ? (float)Math.sqrt(arg2.player.distanceToSqr(arg)) : 0.0F;
      return new TargetSnapshot(
         NameProtect.protect(arg.getName().getString()),
         skinTextures,
         vyd2.health(),
         vyd2.max(),
         vyd2.absorption(),
         vyd2.unknown(),
         stacks,
         arg.getMainHandItem(),
         arg.getOffhandItem(),
         f,
         arg.hurtTime
      );
   }

   private static TargetSnapshot previewSnapshot(LocalPlayer arg) {
      ItemStack[] stacks = new ItemStack[]{
         damagedPreviewStack(Items.NETHERITE_HELMET, 0.08F), damagedPreviewStack(Items.NETHERITE_CHESTPLATE, 0.35F), damagedPreviewStack(Items.DIAMOND_LEGGINGS, 0.62F), damagedPreviewStack(Items.DIAMOND_BOOTS, 0.86F)
      };
      return new TargetSnapshot(
         NameProtect.protect(arg.getName().getString()),
         arg.getSkin(),
         13.5F,
         20.0F,
         4.0F,
         false,
         stacks,
         damagedPreviewStack(Items.NETHERITE_SWORD, 0.2F),
         new ItemStack(Items.TOTEM_OF_UNDYING),
         3.4F,
         0
      );
   }

   private static ItemStack damagedPreviewStack(Item arg, float f) {
      ItemStack stack = new ItemStack(arg);
      if (stack.isDamageableItem()) {
         stack.setDamageValue(Math.round(stack.getMaxDamage() * f));
      }

      return stack;
   }

   @Override
   boolean hasContent(boolean bl) {
      return this.target != null || bl && this.snapshot != null;
   }

   @Override
   boolean canGhost() {
      return true;
   }

   @Override
   boolean isSample() {
      return this.preview;
   }

   @Override
   float width() {
      return 168.0F;
   }

   @Override
   float height() {
      return ITEMS.get() ? 46.0F : 40.0F;
   }

   @Override
   void draw(GuiGraphics arg, float f, boolean bl) {
      TargetSnapshot jjj2 = this.snapshot;
      if (jjj2 != null) {
         float f2 = 168.0F;
         float f3 = this.height();
         float f4 = ThemeManager.r(9.0F);
         HudManager.panel(arg, f2, f3, f4);
         float f5 = EasingFunctions.outCubic(this.fadeOut.get());
         arg.pose().pushMatrix();
         arg.pose().translate(0.0F, f3 * 0.5F);
         arg.pose().scale(1.0F, 1.0F - 0.18F * f5);
         arg.pose().translate(0.0F, -f3 * 0.5F);
         Draw2D.pushAlpha(1.0F - 0.85F * f5);
         this.drawAvatar(arg, jjj2, 8.0F, (f3 - 30.0F) * 0.5F);
         this.drawInfo(arg, jjj2, 46.0F, f3);
         this.drawHealthRing(arg, jjj2, f2 - 8.0F - 15.0F, f3 * 0.5F);
         Draw2D.popAlpha();
         arg.pose().popMatrix();
      }
   }

   private void drawAvatar(GuiGraphics arg, TargetSnapshot arg2, float f, float g) {
      float f2 = Math.min(15.0F, ThemeManager.r(7.0F));
      float f3 = EasingFunctions.outCubic(this.hitFlash.get());
      float f4 = 1.0F - 0.07F * f3;
      arg.pose().pushMatrix();
      arg.pose().translate(f + 15.0F, g + 15.0F);
      arg.pose().scale(f4, f4);
      float f5 = -15.0F;
      PanelEffects.shadow(arg, f5, f5, 30.0F, 30.0F, f2, 0.8F, ThemeManager.lightness());
      int i = Colors.lerp(-1, -34182, f3);
      boolean flag = arg2.skin != null && PlayerHeadRenderer.draw(arg, arg2.skin, f5, f5, 30.0F, f2, i);
      if (!flag) {
         Draw2D.round(arg, f5, f5, 30.0F, 30.0F, f2, ThemeManager.field);
         String text = arg2.name.isEmpty() ? "?" : arg2.name.substring(0, 1).toUpperCase(Locale.ROOT);
         HudManager.RING.drawCentered(arg, text, 0.0F, HudManager.RING.centerTop(0.0F), ThemeManager.textDim);
      }

      Draw2D.outlineGradientV(arg, f5, f5, 30.0F, 30.0F, f2, 1.0F, 956301311, 184549375);
      arg.pose().popMatrix();
   }

   private void drawInfo(GuiGraphics arg, TargetSnapshot arg2, float f, float g) {
      float f2 = 123.0F;
      boolean flag = ITEMS.get();
      float f3 = flag ? 12.5F : g * 0.5F - 4.0F;
      String text2 = Localization.unit("m");
      String text3 = arg2.distance < 10.0F ? TextFormat.fixed(arg2.distance, 1) + text2 : Math.round(arg2.distance) + text2;
      float f4 = HudManager.SMALL.width(text3);
      String text4 = HudManager.TITLE.ellipsize(arg2.name, f2 - f - f4 - 5.0F);
      float f5 = HudManager.TITLE.draw(arg, text4, f, HudManager.TITLE.centerTop(f3), ThemeManager.text);
      HudManager.SMALL.draw(arg, text3, f5 + 4.0F, HudManager.SMALL.centerTop(f3 + 0.4F), ThemeManager.textMuted);
      if (!flag) {
         String text5 = arg2.jjp
            ? Localization.s("Invisible", "Невидимка")
            : (arg2.absorption > 0.05F ? Localization.s("Absorbing", "Поглощение") : "");
         if (!text5.isEmpty()) {
            HudManager.SUB.draw(arg, text5, f, HudManager.SUB.centerTop(f3 + 9.0F), ThemeManager.textMuted);
         }
      } else {
         float f6 = 22.5F;
         float f7 = f;

         for (ItemStack stack : arg2.armor) {
            this.drawItem(arg, stack, f7, f6);
            f7 += 12.0F;
         }

         f7 += 2.0F;
         Draw2D.rect(arg, f7 - 0.5F, f6 + 2.0F, 1.0F, 7.5F, Colors.mulAlpha(ThemeManager.textMuted, 0.3F));
         f7 += 3.5F;
         this.drawItem(arg, arg2.mainHand, f7, f6);
         f7 += 12.0F;
         this.drawItem(arg, arg2.offHand, f7, f6);
      }
   }

   private void drawItem(GuiGraphics arg, ItemStack arg2, float f, float g) {
      if (arg2 != null && !arg2.isEmpty()) {
         float f2 = Draw2D.alpha();
         float f3 = 0.65625F * Math.min(1.0F, f2 * 2.5F);
         if (f3 > 0.02F) {
            arg.pose().pushMatrix();
            arg.pose().translate(f + 5.25F, g + 5.25F);
            arg.pose().scale(f3, f3);
            arg.renderItem(arg2, -8, -8);
            arg.pose().popMatrix();
         }

         if (arg2.isDamageableItem() && arg2.getMaxDamage() > 0) {
            float f4 = 1.0F - (float)arg2.getDamageValue() / arg2.getMaxDamage();
            float f5 = 8.5F;
            float f6 = g + 10.5F + 2.2F;
            Draw2D.round(arg, f + 1.0F, f6, f5, 1.3F, 0.65F, ThemeManager.track);
            Draw2D.round(arg, f + 1.0F, f6, Math.max(1.3F, f5 * f4), 1.3F, 0.65F, durabilityColor(f4));
         }
      } else {
         Draw2D.round(arg, f + 5.25F - 1.2F, g + 5.25F - 1.2F, 2.4F, 2.4F, 1.2F, Colors.mulAlpha(ThemeManager.textMuted, 0.35F));
      }
   }

   private static int durabilityColor(float f) {
      return f > 0.5F ? Colors.lerp(-865972, -12595334, (f - 0.5F) * 2.0F) : Colors.lerp(-1092784, -865972, f * 2.0F);
   }

   private void drawHealthRing(GuiGraphics arg, TargetSnapshot arg2, float f, float g) {
      Draw2D.arc(arg, f, g, 15.0F, 2.4F, 0.0F, 1.0F, Colors.mulAlpha(ThemeManager.text, 0.12F));
      if (arg2.jjp) {
         float f6 = (float)(System.nanoTime() / 1.0E9 * 0.6 % 1.0);
         Draw2D.arc(arg, f, g, 15.0F, 2.4F, f6, 0.22F, Colors.mulAlpha(ThemeManager.textMuted, 0.9F));
         HudManager.RING.drawCentered(arg, "?", f, HudManager.RING.centerTop(g), ThemeManager.text);
      } else {
         float f2 = this.health.get();
         float f3 = this.healthTrail.get();
         if (f3 > f2 + 0.002F) {
            Draw2D.arc(arg, f, g, 15.0F, 2.4F, 0.0F, f3, Colors.withAlpha(-1092784, 150));
         }

         int i = Colors.lerp(ThemeManager.accent(), -1092784, this.lowHealth.get());
         Draw2D.arc(arg, f, g, 15.0F, 2.4F, 0.0F, f2, i);
         float f4 = this.absorption.get();
         if (f4 > 0.003F) {
            Draw2D.arc(arg, f, g, 17.6F, 1.1F, 0.0F, f4, -670639);
         }

         float f5 = arg2.health + arg2.absorption;
         String text2 = !(f5 >= 100.0F) && !(Math.abs(f5 - Math.round(f5)) < 0.05F) ? TextFormat.fixed(f5, 1) : String.valueOf(Math.round(f5));
         HudManager.RING.drawCentered(arg, text2, f, HudManager.RING.centerTop(g - 1.8F), arg2.absorption > 0.05F ? -670639 : ThemeManager.text);
         HudManager.TINY.drawCentered(arg, Localization.s("hp", "хп"), f, HudManager.TINY.centerTop(g + 5.2F), ThemeManager.textMuted);
      }
   }
}
