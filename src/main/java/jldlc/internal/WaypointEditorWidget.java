package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class WaypointEditorWidget extends SettingWidget {
   private static final float iuj = 17.0F;
   private static final float iuk = 11.0F;
   final TextFieldWidget name = new TextFieldWidget("Name (optional)", Icons.PIN, 24, TextFieldWidget.ANY);
   final TextFieldWidget xInput = new TextFieldWidget("", null, 10, TextFieldWidget.NUMBER);
   final TextFieldWidget yInput = new TextFieldWidget("", null, 10, TextFieldWidget.NUMBER);
   final TextFieldWidget zInput = new TextFieldWidget("", null, 10, TextFieldWidget.NUMBER);
   private int selectedColorIndex;
   private boolean customColorChosen;
   private WaypointData editedWaypoint;
   private ClickGuiScreen screen;
   private final SmoothDamp[] beadHoverAnims = new SmoothDamp[WaypointStore.COLORS.length];
   private final SmoothDamp[] beadSelectAnims = new SmoothDamp[WaypointStore.COLORS.length];
   private final SmoothDamp hereHoverAnim = new SmoothDamp(16.0F);
   private final SmoothDamp herePressAnim = new SmoothDamp(9.0F);
   private final SmoothDamp saveHoverAnim = new SmoothDamp(16.0F);
   private final SmoothDamp savePressAnim = new SmoothDamp(9.0F);
   private final SmoothDamp cancelHoverAnim = new SmoothDamp(16.0F);
   private final SmoothDamp cancelAppearAnim = new SmoothDamp(12.0F);

   public WaypointEditorWidget() {
      super(null);
      this.xInput.prefix = "X";
      this.yInput.prefix = "Y";
      this.zInput.prefix = "Z";
      this.name.next = this.xInput;
      this.xInput.next = this.yInput;
      this.yInput.next = this.zInput;
      this.zInput.next = this.name;
      Runnable task = this::submit;
      this.name.onSubmit = task;
      this.xInput.onSubmit = task;
      this.yInput.onSubmit = task;
      this.zInput.onSubmit = task;

      for (int i = 0; i < this.beadHoverAnims.length; i++) {
         this.beadHoverAnims[i] = new SmoothDamp(16.0F);
         this.beadSelectAnims[i] = new SmoothDamp(14.0F, i == 0 ? 1.0F : 0.0F);
      }
   }

   @Override
   public float height() {
      return 91.0F;
   }

   private float rowY(int i) {
      return switch (i) {
         case 0 -> this.y + 4.0F;
         case 1 -> this.y + 4.0F + 17.0F + 6.0F;
         case 2 -> this.y + 4.0F + 46.0F + 2.0F;
         default -> this.y + 4.0F + 46.0F + 2.0F + 11.0F + 8.0F;
      };
   }

   private float beadX(int i) {
      int i2 = WaypointStore.COLORS.length;
      float f = (this.w - 11.0F * i2) / (i2 - 1);
      return this.x + i * (11.0F + f);
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.screen = clickGuiScreen;
      if (this.editedWaypoint != null && !WaypointStore.inWorld().contains(this.editedWaypoint)) {
         this.cancelEditing();
      }

      float f2 = this.cancelAppearAnim.step(this.editedWaypoint != null, h);
      this.name.x = this.x;
      this.name.y = this.rowY(0);
      this.name.w = this.w;
      this.name.h = 17.0F;
      this.name.render(arg, clickGuiScreen, f, g, h);
      float f3 = (this.w - 10.0F) / 3.0F;
      TextFieldWidget[] iahs = new TextFieldWidget[]{this.xInput, this.yInput, this.zInput};

      for (int i = 0; i < 3; i++) {
         TextFieldWidget iah2 = iahs[i];
         iah2.x = this.x + i * (f3 + 5.0F);
         iah2.y = this.rowY(1);
         iah2.w = f3;
         iah2.h = 17.0F;
         iah2.render(arg, clickGuiScreen, f, g, h);
      }

      float f11 = this.rowY(2);
      boolean flag = !WaypointStore.COLOR.is("Theme") || this.customColorChosen || this.editedWaypoint != null && this.editedWaypoint.ownColor;
      Draw2D.pushAlpha(flag ? 1.0F : 0.65F);

      for (int i2 = 0; i2 < WaypointStore.COLORS.length; i2++) {
         float f4 = this.beadX(i2);
         float f5 = this.beadHoverAnims[i2].step(clickGuiScreen.canHover() && UiKit.inside(f, g, f4 - 2.0F, f11 - 2.0F, 15.0F, 15.0F), h);
         float f6 = this.beadSelectAnims[i2].step(i2 == this.selectedColorIndex, h);
         int i3 = WaypointStore.COLORS[i2];
         float f7 = f4 + 5.5F;
         float f8 = f11 + 5.5F;
         if (f6 > 0.01F) {
            Draw2D.circleOutline(arg, f7, f8, 7.5F, 1.2F, Colors.mulAlpha(ThemeManager.text, f6));
         }

         float f9 = 3.5F * (0.9F + 0.1F * f5 + 0.08F * EasingFunctions.outBack(f6));
         WaypointHudRenderer.bead(arg, f7, f8 - 0.5F * f5, f9, i3);
         if (f5 > 0.5F && !flag) {
            clickGuiScreen.hint(
               Localization.s(
                  "Pick a colour for this pin (else it takes the theme accent)",
                  "Выберите цвет для этой метки (иначе она берёт акцент темы)"
               )
            );
         }
      }

      Draw2D.popAlpha();
      float f12 = this.rowY(3);
      float f13 = 58.0F;
      float f14 = 58.0F * f2;
      float f15 = this.w - f13 - 6.0F - (f14 > 0.5F ? f14 + 6.0F * f2 : 0.0F);
      float f16 = this.hereHoverAnim.step(clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f12, f13, 17.0F), h);
      UiKit.secondaryButton(
         arg,
         Localization.s("Here", "Здесь"),
         Icons.LOCATE,
         this.x,
         f12,
         f13,
         17.0F,
         f16,
         this.herePressAnim.step(0.0F, h)
      );
      if (f16 > 0.5F) {
         clickGuiScreen.hint(
            Localization.s(
               "Fill in the block you are standing on",
               "Подставить блок, на котором вы стоите"
            )
         );
      }

      float f17 = this.x + f13 + 6.0F;
      float f18 = this.saveHoverAnim.step(clickGuiScreen.canHover() && UiKit.inside(f, g, f17, f12, f15, 17.0F), h);
      UiKit.primaryButton(
         arg,
         this.editedWaypoint != null
            ? Localization.s("Update", "Обновить")
            : Localization.s("Add waypoint", "Добавить метку"),
         this.editedWaypoint != null ? Icons.SAVE : Icons.PLUS,
         f17,
         f12,
         f15,
         17.0F,
         f18,
         this.savePressAnim.step(0.0F, h)
      );
      if (f14 > 0.5F) {
         float f19 = f17 + f15 + 6.0F;
         float f10 = this.cancelHoverAnim.step(clickGuiScreen.canHover() && UiKit.inside(f, g, f19, f12, f14, 17.0F), h);
         Draw2D.pushAlpha(f2);
         UiKit.secondaryButton(
            arg, f2 > 0.8F ? Localization.s("Cancel", "Отмена") : "", Icons.CLOSE, f19, f12, f14, 17.0F, f10, 0.0F
         );
         Draw2D.popAlpha();
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      this.screen = clickGuiScreen;

      for (TextFieldWidget iah2 : new TextFieldWidget[]{this.name, this.xInput, this.yInput, this.zInput}) {
         if (iah2.mouseClicked(clickGuiScreen, f, g, i)) {
            return true;
         }
      }

      if (i != 0) {
         return false;
      } else {
         float f4 = this.rowY(2);

         for (int i2 = 0; i2 < WaypointStore.COLORS.length; i2++) {
            if (UiKit.inside(f, g, this.beadX(i2) - 2.0F, f4 - 2.0F, 15.0F, 15.0F)) {
               this.selectedColorIndex = i2;
               this.customColorChosen = true;
               if (this.editedWaypoint != null) {
                  this.editedWaypoint.color = WaypointStore.COLORS[i2];
                  this.editedWaypoint.ownColor = true;
                  WaypointStore.changed();
               }

               return true;
            }
         }

         float f5 = this.rowY(3);
         float f6 = 58.0F;
         if (UiKit.inside(f, g, this.x, f5, f6, 17.0F)) {
            this.herePressAnim.set(1.0F);
            this.fillCurrentPosition();
            return true;
         } else {
            float f7 = this.editedWaypoint != null ? 58.0F : 0.0F;
            float f2 = this.w - f6 - 6.0F - (f7 > 0.0F ? f7 + 6.0F : 0.0F);
            float f3 = this.x + f6 + 6.0F;
            if (UiKit.inside(f, g, f3, f5, f2, 17.0F)) {
               this.savePressAnim.set(1.0F);
               this.submit();
               return true;
            } else if (this.editedWaypoint != null && UiKit.inside(f, g, f3 + f2 + 6.0F, f5, f7, 17.0F)) {
               this.cancelEditing();
               return true;
            } else {
               return false;
            }
         }
      }
   }

   private void fillCurrentPosition() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         this.xInput.setText(String.valueOf(client.player.getBlockX()));
         this.yInput.setText(String.valueOf(client.player.getBlockY()));
         this.zInput.setText(String.valueOf(client.player.getBlockZ()));
      }
   }

   void edit(WaypointData arg) {
      this.editedWaypoint = arg;
      this.customColorChosen = false;
      this.name.setText(arg.name);
      this.xInput.setText(formatCoord(arg.x));
      this.yInput.setText(formatCoord(arg.y));
      this.zInput.setText(formatCoord(arg.z));
      this.selectedColorIndex = 0;

      for (int i = 0; i < WaypointStore.COLORS.length; i++) {
         if ((WaypointStore.COLORS[i] & 16777215) == (arg.color & 16777215)) {
            this.selectedColorIndex = i;
         }
      }

      if (this.screen != null) {
         this.screen.focus(this.name);
      }
   }

   private void cancelEditing() {
      this.editedWaypoint = null;
      this.clearFields();
   }

   private void clearFields() {
      this.customColorChosen = false;
      this.name.setText("");
      this.xInput.setText("");
      this.yInput.setText("");
      this.zInput.setText("");
   }

   private static String formatCoord(double d) {
      return d == Math.floor(d) ? String.valueOf((long)d) : String.format(Locale.ROOT, "%.1f", d);
   }

   private static Double parseCoord(TextFieldWidget arg) {
      try {
         return arg.text.isBlank() ? null : Double.parseDouble(arg.text.trim());
      } catch (NumberFormatException numberFormatException) {
         return null;
      }
   }

   private void submit() {
      Double num = parseCoord(this.xInput);
      Double num2 = parseCoord(this.yInput);
      Double num3 = parseCoord(this.zInput);
      if (num != null && num2 != null && num3 != null) {
         String text2 = this.name.text.isBlank()
            ? Localization.s("Waypoint ", "Метка ") + (WaypointStore.inWorld().size() + 1)
            : this.name.text.trim();
         if (this.editedWaypoint != null) {
            this.editedWaypoint.name = text2;
            this.editedWaypoint.x = num;
            this.editedWaypoint.y = num2;
            this.editedWaypoint.z = num3;
            this.editedWaypoint.color = WaypointStore.COLORS[this.selectedColorIndex];
            this.editedWaypoint.ownColor = this.editedWaypoint.ownColor | this.customColorChosen;
            WaypointStore.changed();
            this.editedWaypoint = null;
            if (this.screen != null) {
               this.screen
                  .toast(
                     Localization.s("Updated “" + text2 + "”", "Обновлена «" + text2 + "»"),
                     Icons.SAVE,
                     false
                  );
            }
         } else {
            WaypointData wkq2 = WaypointStore.add(text2, num, num2, num3, WaypointStore.COLORS[this.selectedColorIndex]);
            if (this.customColorChosen) {
               wkq2.ownColor = true;
               WaypointStore.changed();
            }

            this.selectedColorIndex = (this.selectedColorIndex + 1) % WaypointStore.COLORS.length;
            if (this.screen != null) {
               this.screen
                  .toast(
                     Localization.s("Added “" + text2 + "”", "Добавлена «" + text2 + "»"),
                     Icons.PIN,
                     false
                  );
            }
         }

         this.clearFields();
         if (this.screen != null) {
            this.screen.focus(null);
         }
      } else {
         for (TextFieldWidget iah2 : new TextFieldWidget[]{this.xInput, this.yInput, this.zInput}) {
            if (parseCoord(iah2) == null) {
               iah2.error();
            }
         }

         if (this.screen != null) {
            this.screen
               .toast(
                  Localization.s(
                     "Enter X, Y and Z, or press Here",
                     "Введите X, Y и Z или нажмите «Здесь»"
                  ),
                  Icons.LOCATE,
                  true
               );
         }
      }
   }
}
