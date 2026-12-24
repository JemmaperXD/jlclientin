package jldlc.gui.screens;

import jldlc.internal.GlassTheme;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.WheelPage;
import jldlc.internal.WheelSlot;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public final class WheelScreen extends Screen {
   private static final float TAU = (float) (Math.PI * 2);
   private static final float iwh = 30.0F;
   private static final float iwi = 12.0F;
   private static final float iwj = 19.0F;
   private static final float iwk = 9.0F;
   private static final long iwl = 240000000L;
   private final WheelPage page;
   private final int activationKey;
   private final long openedAt = System.nanoTime();
   private final SmoothDamp openAnim = new SmoothDamp(20.0F);
   private final SmoothDamp pickerAnim = new SmoothDamp(18.0F);
   private final List<SmoothDamp> slotAnims = new ArrayList<>();
   private List<WheelSlot> slots = List.of();
   private int hoveredSlot = -1;
   private int assigningSlot = -1;
   private int pickerSegment;
   private boolean sticky;
   private boolean wasKeyDown = true;
   private boolean closing;
   private long lastFrame = -1L;
   private float animDelta = 0.016666668F;
   private static final int ixb = 37;

   public WheelScreen(WheelPage arg, int i) {
      super(Component.literal("Wheel"));
      this.page = arg;
      this.activationKey = i;
      this.sticky = i == -1;
   }

   private void tickFrame(GuiGraphics arg) {
      FrameClock.observe(arg);
      if (FrameClock.frame() != this.lastFrame) {
         this.lastFrame = FrameClock.frame();
         this.animDelta = FrameClock.delta() * (float)ThemeManager.ANIMATION.get();
         ThemeManager.update(this.animDelta);
         this.openAnim.step(true, this.animDelta);
      }
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      this.tickFrame(arg);
      GlassTheme.skip();
      Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, Colors.withAlpha(0, Math.round(64.0F * EasingFunctions.outCubic(this.openAnim.get()))));
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      this.tickFrame(arg);
      this.slots = this.page.slots();
      int i2 = this.slots.size();
      if (i2 == 0) {
         this.closeScreen();
      } else {
         while (this.slotAnims.size() < i2) {
            this.slotAnims.add(new SmoothDamp(18.0F));
         }

         float f2 = EasingFunctions.outCubic(this.openAnim.get());
         float f3 = this.width * 0.5F;
         float f4 = this.height * 0.5F;
         float f5 = this.pickerAnim.step(this.assigningSlot >= 0, this.animDelta);
         this.hoveredSlot = this.assigningSlot < 0 && !this.closing ? slotAt(i - f3, j - f4, i2) : -1;
         this.updateActivationKey();
         Draw2D.pushAlpha(f2 * (1.0F - 0.6F * f5));

         try {
            this.drawWheel(arg, f3, f4, i2, 0.9F + 0.1F * f2);
         } finally {
            Draw2D.popAlpha();
         }

         if (f5 > 0.01F) {
            Draw2D.pushAlpha(f5);

            try {
               this.drawPicker(arg, i, j, f5);
            } finally {
               Draw2D.popAlpha();
            }
         }
      }
   }

   private static float wheelRadius(int i) {
      return Math.max(50.0F, i * 42.0F / (float) (Math.PI * 2));
   }

   private static int slotAt(float f, float g, int i) {
      if (f * f + g * g < 144.0F) {
         return -1;
      } else {
         float f2 = (float)(Math.atan2(f, -g) / (float) (Math.PI * 2));
         if (f2 < 0.0F) {
            f2++;
         }

         return (int)Math.floor(f2 * i + 0.5F) % i;
      }
   }

   private void drawWheel(GuiGraphics arg, float f, float g, int i, float h) {
      float f2 = wheelRadius(i) * h;
      float f3 = 30.0F * h;
      float f4 = f2 + f3 * 0.5F;
      float f5 = f3 * 0.5F / f2 / (float) (Math.PI * 2);
      float f6 = Math.max(0.004F, 1.0F / i - 2.0F * f5 - 0.012F);
      int i2 = Colors.withAlpha(ThemeManager.window, 236);
      int i3 = Colors.withAlpha(Colors.lerp(ThemeManager.window, ThemeManager.accent(), 0.32F), 246);

      for (int i4 = 0; i4 < i; i4++) {
         WheelSlot ivx2 = this.slots.get(i4);
         float f7 = this.slotAnims.get(i4).step(i4 == this.hoveredSlot, this.animDelta);
         float f8 = (float)i4 / i - f6 * 0.5F;
         float f9 = 3.0F * f7;
         Draw2D.arc(arg, f, g, f4 + f9 + 0.8F, f3 + f9 + 1.6F, f8, f6, Colors.lerp(Colors.withAlpha(16777215, 26), ThemeManager.accent(210), f7));
         Draw2D.arc(arg, f, g, f4 + f9, f3 + f9, f8, f6, Colors.lerp(i2, i3, f7));
         float f10 = (float)i4 / i * (float) (Math.PI * 2);
         float f11 = f2 + f9 * 0.5F;
         float f12 = f + (float)Math.sin(f10) * f11;
         float f13 = g - (float)Math.cos(f10) * f11;
         boolean flag = ivx2.note() != null && !ivx2.note().isEmpty();
         if (ivx2.icon().isEmpty()) {
            IconRenderer.draw(arg, Icons.PLUS, f12, f13, 9.0F * h, Colors.lerp(ThemeManager.textMuted, ThemeManager.accent(), f7));
         } else if (!(this.pickerAnim.get() > 0.01F)) {
            float f14 = (ivx2.usable() ? 1.15F + 0.15F * f7 : 0.8F) * h * Draw2D.alpha();
            float f15 = flag ? 3.0F : 0.0F;
            arg.pose().pushMatrix();
            arg.pose().translate(f12, f13 - f15);
            arg.pose().scale(f14, f14);
            arg.renderItem(ivx2.icon(), -8, -8);
            arg.pose().popMatrix();
            if (ivx2.cooldown() > 0.001F) {
               Draw2D.arc(
                  arg, f12, f13 - f15, 11.0F * h, 1.5F, 0.0F, Math.min(1.0F, ivx2.cooldown()), ThemeManager.accent(), ThemeManager.accent2(), ThemeManager.accent2(), ThemeManager.accent()
               );
            }

            if (flag) {
               UiKit.SMALL
                  .drawCentered(
                     arg, ivx2.note(), f12, UiKit.SMALL.centerTop(f13 + 10.5F * h), ivx2.usable() ? Colors.lerp(ThemeManager.textDim, ThemeManager.text, f7) : -1096636
                  );
            }
         }
      }

      float f16 = Math.min(22.0F, f2 - f3 * 0.5F - 6.0F);
      Draw2D.circle(arg, f, g, f16, Colors.withAlpha(ThemeManager.window, 236));
      Draw2D.circleOutline(arg, f, g, f16, 1.0F, Colors.withAlpha(16777215, 26));
      if (this.hoveredSlot >= 0) {
         float f17 = Math.min(0.2F, 0.8F / i);
         Draw2D.arc(arg, f, g, f16 + 2.4F, 1.6F, (float)this.hoveredSlot / i - f17 * 0.5F, f17, ThemeManager.accent());
      }

      UiKit.SMALL
         .drawCentered(arg, UiKit.SMALL.ellipsize(this.page.title(), f16 * 2.0F - 6.0F), f, UiKit.SMALL.centerTop(g), this.hoveredSlot >= 0 ? ThemeManager.text : ThemeManager.textDim);
      float f18 = g + f4 + 16.0F;
      if (this.hoveredSlot >= 0 && !this.slots.get(this.hoveredSlot).icon().isEmpty()) {
         WheelSlot ivx3 = this.slots.get(this.hoveredSlot);
         String text3 = UiKit.NAME.ellipsize(ivx3.title(), 170.0F);
         float f19 = UiKit.NAME.width(text3) + 18.0F;
         Draw2D.round(arg, f - f19 * 0.5F, f18 - 8.0F, f19, 16.0F, 8.0F, Colors.withAlpha(ThemeManager.window, 236));
         Draw2D.outline(arg, f - f19 * 0.5F, f18 - 8.0F, f19, 16.0F, 8.0F, 1.0F, ThemeManager.accent(150));
         UiKit.NAME.drawCentered(arg, text3, f, UiKit.NAME.centerTop(f18), ivx3.usable() ? ThemeManager.text : ThemeManager.textDim);
      } else {
         String text2 = this.hoveredSlot >= 0
            ? Localization.s(
               "Click: choose an item", "Клик: выбрать предмет"
            )
            : (
               this.page.editable()
                  ? Localization.s(
                     "Right click a segment: change its item",
                     "ПКМ по ячейке: сменить предмет"
                  )
                  : (
                     this.sticky
                        ? Localization.s("Click an item", "Кликните по предмету")
                        : Localization.s(
                           "Let go over an item",
                           "Отпустите кнопку над предметом"
                        )
                  )
            );
         UiKit.SMALL.drawCentered(arg, text2, f, UiKit.SMALL.centerTop(f18), Colors.withAlpha(16777215, 170));
      }
   }

   private void updateActivationKey() {
      if (!this.closing && this.assigningSlot < 0 && this.minecraft != null) {
         boolean flag = this.activationKey != -1 && KeyCodes.isDown(this.minecraft, this.activationKey);
         if (this.sticky) {
            if (flag && !this.wasKeyDown) {
               this.closeScreen();
            }
         } else if (!flag) {
            if (this.hoveredSlot >= 0) {
               this.pickSlot(this.hoveredSlot);
            } else if (System.nanoTime() - this.openedAt < 240000000L) {
               this.sticky = true;
            } else {
               this.closeScreen();
            }
         }

         this.wasKeyDown = flag;
      }
   }

   private void pickSlot(int i) {
      if (!this.closing && i >= 0 && i < this.slots.size()) {
         if (this.page.editable() && this.slots.get(i).icon().isEmpty()) {
            this.openPicker(i);
         } else {
            this.page.pick(i);
            this.closeScreen();
         }
      }
   }

   private void openPicker(int i) {
      this.assigningSlot = i;
      this.pickerSegment = i;
      this.sticky = true;
      this.wasKeyDown = true;
   }

   private void closeScreen() {
      if (!this.closing) {
         this.closing = true;
         if (this.minecraft != null) {
            this.minecraft.schedule(() -> {
               if (this.minecraft.screen == this) {
                  this.minecraft.setScreen(null);
               }
            });
         }
      }
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      if (this.closing) {
         return true;
      } else if (this.assigningSlot >= 0) {
         this.handlePickerClick((float)arg.x(), (float)arg.y(), arg.button());
         return true;
      } else {
         int i = this.slots.isEmpty()
            ? -1
            : slotAt((float)arg.x() - this.width * 0.5F, (float)arg.y() - this.height * 0.5F, this.slots.size());
         if (i < 0) {
            return true;
         } else {
            if (arg.button() == 1 && this.page.editable()) {
               this.openPicker(i);
            } else if (arg.button() == 0 && (!KeyCodes.isMouse(this.activationKey) || KeyCodes.mouseButton(this.activationKey) != 0)) {
               this.pickSlot(i);
            }

            return true;
         }
      }
   }

   public boolean keyPressed(KeyEvent arg) {
      int i = arg.key();
      if (i == 256) {
         if (this.assigningSlot >= 0) {
            this.assigningSlot = -1;
         } else {
            this.closeScreen();
         }
      } else if (this.assigningSlot < 0 && i >= 49 && i <= 57 && i != KeyCodes.baseKey(this.activationKey)) {
         this.pickSlot(i - 49);
      }

      return true;
   }

   private static int invSlotOf(int i) {
      return i < 27 ? 9 + i : (i < 36 ? i - 27 : 40);
   }

   private float pickerWidth() {
      return 189.0F;
   }

   private float pickerHeight() {
      return 130.0F;
   }

   private float pickerSlotX(int i) {
      return this.width * 0.5F - this.pickerWidth() * 0.5F + 9.0F + (i < 36 ? i % 9 : 0) * 19.0F;
   }

   private float pickerSlotY(int i) {
      float f = this.height * 0.5F - this.pickerHeight() * 0.5F + 17.0F;
      return i < 27 ? f + i / 9 * 19.0F : (i < 36 ? f + 57.0F + 4.0F : f + 76.0F + 9.0F);
   }

   private void drawPicker(GuiGraphics arg, float f, float g, float h) {
      float f2 = this.pickerWidth();
      float f3 = this.pickerHeight();
      float f4 = this.width * 0.5F - f2 * 0.5F;
      float f5 = this.height * 0.5F - f3 * 0.5F + (1.0F - h) * 5.0F;
      float f6 = ThemeManager.r(8.0F);
      Draw2D.shadow(arg, f4, f5 + 3.0F, f2, f3, f6, 14.0F, ThemeManager.shadow);
      Draw2D.round(arg, f4, f5, f2, f3, f6, Colors.withAlpha(ThemeManager.window, 255));
      Draw2D.outline(arg, f4, f5, f2, f3, f6, 1.0F, ThemeManager.stroke);
      UiKit.VALUE
         .draw(
            arg,
            Localization.s("Segment ", "Ячейка ")
               + (this.pickerSegment + 1)
               + Localization.s(": pick an item", ": выберите предмет"),
            f4 + 9.0F,
            UiKit.VALUE.centerTop(f5 + 9.5F),
            ThemeManager.text
         );
      Inventory playerInventory = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getInventory() : null;
      float f7 = ThemeManager.r(3.5F);

      for (int i = 0; i < 37; i++) {
         float f8 = this.pickerSlotX(i);
         float f9 = this.pickerSlotY(i) + (1.0F - h) * 5.0F;
         ItemStack stack = playerInventory == null ? ItemStack.EMPTY : playerInventory.getItem(invSlotOf(i));
         boolean flag = !stack.isEmpty() && UiKit.inside(f, g, f8, f9, 17.5F, 17.5F);
         Draw2D.round(arg, f8, f9, 17.5F, 17.5F, f7, flag ? ThemeManager.fieldHover : ThemeManager.field);
         if (flag) {
            Draw2D.outline(arg, f8, f9, 17.5F, 17.5F, f7, 1.0F, ThemeManager.accent());
         }

         if (!stack.isEmpty() && h > 0.5F) {
            arg.pose().pushMatrix();
            arg.pose().translate(f8 + 8.75F, f9 + 8.75F);
            arg.renderItem(stack, -8, -8);
            arg.pose().popMatrix();
         }
      }

      float f10 = this.pickerSlotY(36) + (1.0F - h) * 5.0F + 8.75F;
      UiKit.SMALL
         .draw(
            arg,
            Localization.s("offhand", "вторая рука"),
            this.pickerSlotX(36) + 19.0F + 3.0F,
            UiKit.SMALL.centerTop(f10),
            ThemeManager.textMuted
         );
      float f11 = this.clearButtonWidth();
      float f12 = f4 + f2 - 9.0F - f11;
      boolean flag2 = UiKit.inside(f, g, f12, f10 - 7.0F, f11, 14.0F);
      Draw2D.round(arg, f12, f10 - 7.0F, f11, 14.0F, ThemeManager.r(4.0F), flag2 ? ThemeManager.fieldHover : ThemeManager.field);
      UiKit.VALUE
         .drawCentered(
            arg,
            Localization.s("Clear", "Очистить"),
            f12 + f11 * 0.5F,
            UiKit.VALUE.centerTop(f10),
            flag2 ? ThemeManager.text : ThemeManager.textDim
         );
   }

   private float clearButtonWidth() {
      return UiKit.VALUE.width(Localization.s("Clear", "Очистить")) + 14.0F;
   }

   private void handlePickerClick(float f, float g, int i) {
      float f2 = this.pickerWidth();
      float f3 = this.pickerHeight();
      float f4 = this.width * 0.5F - f2 * 0.5F;
      float f5 = this.height * 0.5F - f3 * 0.5F;
      if (i == 0 && UiKit.inside(f, g, f4, f5, f2, f3)) {
         float f6 = this.pickerSlotY(36) + 8.75F;
         float f7 = this.clearButtonWidth();
         if (UiKit.inside(f, g, f4 + f2 - 9.0F - f7, f6 - 7.0F, f7, 14.0F)) {
            this.page.assign(this.assigningSlot, ItemStack.EMPTY);
            this.assigningSlot = -1;
         } else if (this.minecraft != null && this.minecraft.player != null) {
            Inventory playerInventory = this.minecraft.player.getInventory();

            for (int i2 = 0; i2 < 37; i2++) {
               ItemStack stack = playerInventory.getItem(invSlotOf(i2));
               if (!stack.isEmpty() && UiKit.inside(f, g, this.pickerSlotX(i2), this.pickerSlotY(i2), 17.5F, 17.5F)) {
                  this.page.assign(this.assigningSlot, stack);
                  this.assigningSlot = -1;
                  return;
               }
            }
         }
      } else {
         this.assigningSlot = -1;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
