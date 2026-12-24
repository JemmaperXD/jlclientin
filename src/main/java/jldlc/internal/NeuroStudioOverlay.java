package jldlc.internal;

import jldlc.Jldlc;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.combat.KillAura;
import jldlc.modules.combat.NeuroRotation;
import jldlc.modules.player.AutoMine;
import jldlc.net.CloudFiles;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class NeuroStudioOverlay extends ClickGuiPanel {
   private static final float WINDOW_WIDTH = 510.0F;
   private static final float WINDOW_HEIGHT = 360.0F;
   private static final float igq = 12.0F;
   private static final float igr = 30.0F;
   private static final float igs = 16.0F;
   private static final float PROFILE_LIST_WIDTH = 146.0F;
   private static final float igu = 30.0F;
   private static final float igv = 16.0F;
   private static final float igw = 10.0F;
   private final TextFieldWidget newProfileField = new TextFieldWidget("New profile", Icons.PLUS, 24, TextFieldWidget.ANY);
   private final float panelX;
   private final float panelY;
   private final SmoothDamp openAnim = new SmoothDamp(16.0F);
   private final SmoothDamp listScrollAnim = new SmoothDamp(18.0F);
   private final List<ClickZone> clickZones = new ArrayList<>();
   private List<NeuroProfile> profiles = new ArrayList<>();
   private NeuroProfile selectedProfile;
   private float profileScroll;
   private boolean versionsView;
   private float versionScrollShown;
   private float versionScroll;
   private float mouseX;
   private float mouseY;
   private String pendingDeleteKey;
   private long pendingDeleteAt;
   private boolean closeRequested;
   private String hoverHint;
   private NeuroProfile pendingDeleteProfile;
   private long pendingDeleteProfileAt;
   private long clearRecordingsAt;
   private TrainingJob lastJob;
   private ClickGuiScreen screen;

   private NeuroStudioOverlay(float f, float g) {
      this.panelX = (f - 510.0F) * 0.5F;
      this.panelY = (g - 360.0F) * 0.5F;
      this.newProfileField.onSubmit = this::createProfile;
      this.refreshProfiles();
      NeuroProfile tiq2 = NeuroRotation.activeProfile();
      this.selectedProfile = tiq2 != null ? this.findProfile(tiq2.name) : (this.profiles.isEmpty() ? null : this.profiles.get(this.profiles.size() - 1));
      this.lastJob = TrainingCoordinator.job();
      if (this.selectedProfile != null) {
         this.selectedProfile.prefetch();
      }
   }

   public static void open() {
      if (Minecraft.getInstance().screen instanceof ClickGuiScreen clickGuiScreen) {
         clickGuiScreen.openOverlay(new NeuroStudioOverlay(540.0F, 409.0F));
      }
   }

   public static void openMine() {
      if (Minecraft.getInstance().screen instanceof ClickGuiScreen clickGuiScreen) {
         NeuroStudioOverlay ign2 = new NeuroStudioOverlay(540.0F, 409.0F);
         ign2.ihx();
         clickGuiScreen.openOverlay(ign2);
      }
   }

   public static void openWalk(String string) {
      if (Minecraft.getInstance().screen instanceof ClickGuiScreen clickGuiScreen) {
         NeuroStudioOverlay ign2 = new NeuroStudioOverlay(540.0F, 409.0F);
         ign2.ihw(string);
         clickGuiScreen.openOverlay(ign2);
      }
   }

   private void ihw(String string) {
      NeuroProfile tiq2 = NeuroRotation.walkProfile();
      if (tiq2 == null) {
         for (NeuroProfile tiq3 : this.profiles) {
            if (tiq3.walk()) {
               tiq2 = tiq3;
            }
         }
      }

      for (int i = 1; tiq2 == null && i <= 9; i++) {
         try {
            tiq2 = NeuroProfile.create(Localization.s("Walking", "Ходьба") + (i == 1 ? "" : " " + i));
            tiq2.set("purpose", "Walk");
            tiq2.save();
         } catch (IOException iOException) {
         }
      }

      if (tiq2 != null && string != null) {
         tiq2.set("walk.with", string);
         tiq2.save();
      }

      this.refreshProfiles();
      if (tiq2 != null) {
         this.selectedProfile = this.findProfile(tiq2.name);
         if (this.selectedProfile != null) {
            this.selectedProfile.prefetch();
         }
      }
   }

   private void ihx() {
      NeuroProfile tiq2 = NeuroRotation.mineProfile();
      if (tiq2 == null) {
         for (NeuroProfile tiq3 : this.profiles) {
            if (tiq3.mine()) {
               tiq2 = tiq3;
            }
         }
      }

      for (int i = 1; tiq2 == null && i <= 9; i++) {
         try {
            tiq2 = NeuroProfile.create(Localization.s("Mine", "Шахта") + (i == 1 ? "" : " " + i));
            tiq2.set("purpose", "Mine");
            tiq2.save();
         } catch (IOException iOException) {
         }
      }

      this.refreshProfiles();
      if (tiq2 != null) {
         this.selectedProfile = this.findProfile(tiq2.name);
         if (this.selectedProfile != null) {
            this.selectedProfile.prefetch();
         }
      }
   }

   private void refreshProfiles() {
      this.profiles = NeuroProfile.list();
      if (this.selectedProfile != null) {
         this.selectedProfile = this.findProfile(this.selectedProfile.name);
      }
   }

   private NeuroProfile findProfile(String string) {
      for (NeuroProfile tiq2 : this.profiles) {
         if (tiq2.name.equals(string)) {
            return tiq2;
         }
      }

      return null;
   }

   private void createProfile() {
      String text2 = this.newProfileField.text;
      if (NeuroProfile.clean(text2).isEmpty()) {
         text2 = Localization.s("Profile ", "Профиль ") + (this.profiles.size() + 1);
      }

      try {
         NeuroProfile tiq2 = NeuroProfile.create(text2);
         this.newProfileField.setText("");
         this.refreshProfiles();
         this.selectedProfile = this.findProfile(tiq2.name);
         if (NeuroRotation.activeProfile() == null) {
            NeuroRotation.activate(this.selectedProfile);
         }

         this.toast(Localization.s("Profile created", "Профиль создан"), Icons.CHECK, false);
      } catch (IOException iOException) {
         this.newProfileField.error();
         this.toast(
            "exists".equals(iOException.getMessage())
               ? Localization.s("That name is taken", "Такое имя уже есть")
               : Localization.s("Can't create it", "Не получилось создать"),
            Icons.CLOSE,
            true
         );
      }
   }

   private void toast(String string, Icons arg, boolean bl) {
      if (this.screen != null) {
         this.screen.toast(string, arg, bl);
      }
   }

   @Override
   public TextFieldWidget field() {
      return this.newProfileField;
   }

   @Override
   public boolean gone() {
      return this.closeRequested && this.openAnim.get() <= 0.01F;
   }

   @Override
   public boolean closing() {
      return this.closeRequested;
   }

   @Override
   void close() {
      this.closeRequested = true;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h, float i, float j) {
      this.screen = clickGuiScreen;
      this.mouseX = f;
      this.mouseY = g;
      float f2 = EasingFunctions.outCubic(this.openAnim.step(this.closeRequested ? 0.0F : 1.0F, h));
      if (!(f2 <= 0.01F)) {
         if (this.closeRequested) {
            f = -10000.0F;
            g = -10000.0F;
         }

         this.pollTrainingJob();
         this.clickZones.clear();
         this.hoverHint = null;
         float f3 = ThemeManager.r(10.0F);
         float f4 = ThemeManager.lightness();
         Draw2D.round(arg, 0.0F, 0.0F, i, j, ThemeManager.r(12.0F), Colors.withAlpha(0, Math.round(110.0F * f2)));
         Draw2D.pushAlpha(f2);
         arg.pose().pushMatrix();
         float f5 = 0.96F + 0.04F * f2;
         arg.pose().translate(this.panelX + 255.0F, this.panelY + 180.0F + (1.0F - f2) * 6.0F);
         arg.pose().scale(f5, f5);
         arg.pose().translate(-(this.panelX + 255.0F), -(this.panelY + 180.0F));
         Draw2D.shadow(arg, this.panelX, this.panelY + 4.0F, 510.0F, 360.0F, f3, 18.0F, ThemeManager.shadow);
         Draw2D.round(arg, this.panelX, this.panelY, 510.0F, 360.0F, f3, Colors.withAlpha(ThemeManager.window, 252));
         Draw2D.round(arg, this.panelX, this.panelY, 510.0F, 360.0F, f3, ThemeManager.card);
         PanelEffects.sheen(arg, this.panelX, this.panelY, 510.0F, 50.0F, f3, 0.8F * (1.0F - 0.7F * f4));
         Draw2D.outline(arg, this.panelX, this.panelY, 510.0F, 360.0F, f3, 1.0F, ThemeManager.stroke);
         PanelEffects.rim(arg, this.panelX, this.panelY, 510.0F, 360.0F, f3, f4, 1.0F);
         this.iie(arg, f, g);
         this.iii(arg, clickGuiScreen, f, g, h);
         if (this.selectedProfile == null) {
            this.iik(arg);
         } else {
            float f6 = this.panelX + 12.0F + 146.0F + 10.0F;
            float f7 = this.panelX + 510.0F - 12.0F - f6;
            float f8 = (f7 - 10.0F) * 0.5F;
            float f9 = this.panelY + 30.0F + 4.0F;
            this.iiq(arg, f, g, f6, f9, f8);
            this.iir(arg, f, g, f6 + f8 + 10.0F, f9, f8);
         }

         this.drawFooter(arg);
         arg.pose().popMatrix();
         Draw2D.popAlpha();
      }
   }

   private void pollTrainingJob() {
      TrainingJob tct2 = TrainingCoordinator.job();
      if (tct2 != null && tct2 != this.lastJob && tct2.done) {
         this.lastJob = tct2;
         if (tct2.error == null && tct2.walkResult != null) {
            this.toast(
               Localization.s(
                     "Walking model ready · keys like you ",
                     "Модель ходьбы готова · клавиши как у тебя "
                  )
                  + Math.round(tct2.walkResult.keysAcc)
                  + "% · "
                  + Localization.s("turns ", "поворот ")
                  + Math.round(tct2.walkResult.yawSim)
                  + "%",
               Icons.CHECK,
               false
            );
         } else if (tct2.error == null && tct2.mineResult != null) {
            this.toast(
               Localization.s(
                     "Mine model ready · picks like you ",
                     "Модель шахты готова · выбор как у тебя "
                  )
                  + Math.round(tct2.mineResult.top1)
                  + "% · "
                  + Localization.s("hand ", "рука ")
                  + Math.round(tct2.mineResult.hand.similarity)
                  + "%",
               Icons.CHECK,
               false
            );
         } else if (tct2.error == null && tct2.result != null && tct2.aura) {
            this.toast(
               Localization.s("Aura model ready · X ", "Модель ауры готова · X ")
                  + ijd(tct2.result.axisScore(0))
                  + " · Y "
                  + ijd(tct2.result.axisScore(1)),
               Icons.CHECK,
               false
            );
         } else if (tct2.error == null && tct2.result != null) {
            this.toast(
               Localization.s("Model ready · similarity ", "Модель готова · сходство ")
                  + Math.round(tct2.result.similarity)
                  + "%",
               Icons.CHECK,
               false
            );
         } else if (tct2.error != null) {
            this.toast(iid(tct2.error, tct2.aura, tct2.mine, tct2.walk), Icons.CLOSE, !"cancel".equals(tct2.error));
         }
      }
   }

   private static String iid(String string, boolean bl, boolean bl2, boolean bl3) {
      return switch (string) {
         case "few" -> bl3
            ? Localization.s(
               "Too little data: walk the lines for at least 3–5 minutes",
               "Мало данных: походи по линиям хотя бы 3–5 минут"
            )
            : (
               bl2
                  ? Localization.s(
                     "Too little data: mine for at least 3–5 minutes",
                     "Мало данных: покопай хотя бы 3–5 минут"
                  )
                  : (
                     bl
                        ? Localization.s(
                           "Too little data: record at least 2 minutes of fighting",
                           "Мало данных: запиши хотя бы 2 минуты боя"
                        )
                        : Localization.s(
                           "Too little data: record at least 30 good hits",
                           "Мало данных: запиши хотя бы 30 удачных ударов"
                        )
                  )
            );
         case "none" -> Localization.s("No recordings yet", "Записей пока нет");
         case "cancel" -> Localization.s("Training cancelled", "Обучение отменено");
         default -> Localization.s(
            "Training failed (see the log)", "Ошибка обучения (см. лог)"
         );
      };
   }

   private void iie(GuiGraphics arg, float f, float g) {
      float f2 = this.panelY + 15.0F + 1.0F;
      IconRenderer.draw(arg, Icons.LAYERS, this.panelX + 12.0F + 5.0F, f2, 10.0F, ThemeManager.accent());
      String text2 = Localization.s("Neuro studio", "Нейро-студия");
      UiKit.CARD_TITLE.draw(arg, text2, this.panelX + 12.0F + 16.0F, UiKit.CARD_TITLE.centerTop(f2), ThemeManager.text);
      boolean flag = this.selectedProfile != null && this.selectedProfile.aura();
      boolean flag2 = this.selectedProfile != null && this.selectedProfile.mine();
      boolean flag3 = this.selectedProfile != null && this.selectedProfile.walk();
      NeuroProfile tiq2 = flag ? KillAura.studioProfile() : (flag2 ? NeuroRotation.mineProfile() : (flag3 ? NeuroRotation.walkProfile() : NeuroRotation.activeProfile()));
      boolean flag4 = flag && this.selectedProfile != null && KillAura.usesStudio(KillAura.studioProfile());
      String text3;
      if (flag3) {
         text3 = tiq2 == null
            ? Localization.s(
               "AutoEnd / AutoWarden: built-in walking",
               "AutoEnd / AutoWarden: своя ходьба"
            )
            : Localization.s("walking uses: ", "ходьба берёт: ") + tiq2.name;
      } else if (flag) {
         text3 = flag4 && tiq2 != null
            ? Localization.s("aura uses: ", "аура берёт: ") + tiq2.name
            : Localization.s("aura uses: Profile 1", "аура берёт: Профиль 1");
      } else if (flag2) {
         text3 = tiq2 == null
            ? Localization.s("AutoMine: built-in", "AutoMine: встроенный")
            : Localization.s("AutoMine uses: ", "AutoMine берёт: ") + tiq2.name;
      } else {
         text3 = tiq2 == null
            ? Localization.s("no active profile", "нет активного профиля")
            : Localization.s("aim uses: ", "аим берёт: ") + tiq2.name;
      }

      boolean flag5 = flag ? flag4 : tiq2 != null;
      float f3 = this.panelX + 12.0F + 16.0F + UiKit.CARD_TITLE.width(text2) + 8.0F + Math.max(16.0F, UiKit.SMALL.width(text3) + 9.0F);
      UiKit.drawChip(arg, text3, f3, f2, flag5 ? ThemeManager.accent() : ThemeManager.textMuted, ThemeManager.stroke, 0.0F);
      Object obj = flag ? Jldlc.getInstance().getModuleManager().getByName("KillAura") : NeuroRotation.get();
      if (obj != null) {
         String text4 = ((Module)obj).getDisplayName();
         String text5 = text4
            + (
               ((Module)obj).isEnabled()
                  ? Localization.s(" on", " вкл")
                  : Localization.s(" off", " выкл")
            );
         float f4 = Math.max(16.0F, UiKit.SMALL.width(text5) + 9.0F);
         float f5 = f3 + 6.0F;
         boolean flag6 = UiKit.inside(f, g, f5, f2 - 5.5F, f4, 11.0F);
         UiKit.drawChip(arg, text5, f5 + f4, f2, ((Module)obj).isEnabled() ? ThemeManager.accent() : ThemeManager.textMuted, ThemeManager.stroke, flag6 ? 1.0F : 0.0F);
         this.clickZones.add(new ClickZone(f5, f2 - 5.5F, f4, 11.0F, () -> ((Module)obj).toggle(), null));
         if (flag6) {
            this.hoverHint = flag
               ? Localization.s(
                  "Click — turn KillAura on / off",
                  "Клик — включить / выключить KillAura"
               )
               : (
                  flag3
                     ? Localization.s(
                        "Click — NeuroRotation on / off: AutoEnd and AutoWarden walk with your model only while it is on",
                        "Клик — вкл / выкл NeuroRotation: AutoEnd и AutoWarden ходят твоей моделью, только пока он включён"
                     )
                     : (
                        flag2
                           ? Localization.s(
                              "Click — NeuroRotation on / off: AutoMine digs with your model only while it is on",
                              "Клик — вкл / выкл NeuroRotation: AutoMine копает твоей моделью, только пока он включён"
                           )
                           : Localization.s(
                              "Click — turn the aim on / off",
                              "Клик — включить / выключить аим"
                           )
                     )
               );
         }
      }

      float f6 = 16.0F;
      float f7 = this.panelX + 510.0F - 12.0F - f6;
      float f8 = this.panelY + (30.0F - f6) * 0.5F + 1.0F;
      boolean flag7 = UiKit.inside(f, g, f7, f8, f6, f6);
      UiKit.iconButton(arg, Icons.CLOSE, f7, f8, f6, flag7 ? 1.0F : 0.0F, false, 1.0F);
      this.clickZones.add(new ClickZone(f7, f8, f6, f6, this::close, null));
   }

   private float iif() {
      return this.panelY + 30.0F + 16.0F;
   }

   private float iig() {
      return this.panelY + 360.0F - 16.0F - 8.0F - 26.0F - this.iif();
   }

   private float iih() {
      return Math.max(0.0F, this.profiles.size() * 34.0F - 4.0F - this.iig());
   }

   private void iii(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float f2 = this.panelX + 12.0F;
      this.section(arg, Localization.s("Profiles", "Профили"), f2, this.panelY + 30.0F + 4.0F);
      float f3 = this.iif();
      float f4 = this.iig();
      float f5 = this.listScrollAnim.step(Math.max(0.0F, Math.min(this.profileScroll, this.iih())), h);
      NeuroProfile tiq2 = NeuroRotation.activeProfile();
      TrainingJob tct2 = TrainingCoordinator.job();
      Draw2D.pushScissor(arg, f2 - 2.0F, f3 - 2.0F, 150.0F, f4 + 4.0F);
      float f6 = ThemeManager.r(6.0F);

      for (int i = 0; i < this.profiles.size(); i++) {
         NeuroProfile tiq3 = this.profiles.get(i);
         boolean flag = tiq3.aura();
         float f7 = f3 + i * 34.0F - f5;
         if (!(f7 + 30.0F < f3 - 2.0F) && !(f7 > f3 + f4 + 2.0F)) {
            boolean flag2 = UiKit.inside(f, g, f2, f7, 146.0F, 30.0F) && UiKit.inside(f, g, f2, f3, 146.0F, f4);
            boolean flag3 = tiq3 == this.selectedProfile;
            int i2 = flag3 ? Colors.lerp(ThemeManager.field, ThemeManager.accent(), 0.18F) : ThemeManager.field;
            Draw2D.round(arg, f2, f7, 146.0F, 30.0F, f6, flag2 ? Colors.lerp(i2, ThemeManager.fieldHover, 0.6F) : i2);
            if (flag3) {
               Draw2D.outline(arg, f2, f7, 146.0F, 30.0F, f6, 1.1F, ThemeManager.accent(200));
            }

            float f8 = f2 + 8.0F;
            if (flag
               ? KillAura.usesStudio(tiq3)
               : (tiq3.mine() ? NeuroRotation.mineProfile() == tiq3 : (tiq3.walk() ? NeuroRotation.walkProfile() == tiq3 : tiq2 == tiq3))) {
               Draw2D.circle(arg, f2 + 7.0F, f7 + 15.0F, 2.5F, ThemeManager.accent());
               f8 = f2 + 14.0F;
            }

            UiKit.NAME.draw(arg, UiKit.NAME.ellipsize(tiq3.name, 146.0F - (f8 - f2) - 22.0F), f8, UiKit.NAME.centerTop(f7 + 10.0F), ThemeManager.text);
            boolean flag4 = tct2 != null && !tct2.done && tct2.profile == tiq3;
            String text2;
            if (flag4) {
               text2 = Localization.s("training ", "обучение ")
                  + (tct2.progress.epoch + 1)
                  + "/"
                  + tct2.progress.epochs;
            } else if (TrainingCoordinator.mode() == TrainingMode.RECORD && TrainingCoordinator.sessionProfile() == tiq3) {
               text2 = Localization.s("recording…", "идёт запись…");
            } else if (tiq3.walk()) {
               WalkModel txs2 = tiq3.walkModel();
               text2 = minutes(tiq3.getLong("walk.ticks", 0L) / 20L)
                  + "  ·  "
                  + (
                     txs2 == null
                        ? Localization.s("walk none", "ходьба нет")
                        : Localization.s("walk ", "ходьба ")
                           + Math.round(txs2.keysAcc)
                           + "%"
                  );
            } else if (tiq3.mine()) {
               MineModel ttb2 = tiq3.mineModel();
               text2 = tiq3.getLong("mine.blocks", 0L)
                  + Localization.s(" blocks", " бл.")
                  + "  ·  "
                  + (
                     ttb2 == null
                        ? Localization.s("mine none", "шахта нет")
                        : Localization.s("mine ", "шахта ")
                           + Math.round(ttb2.top1)
                           + "%"
                  );
            } else {
               AimModel tck2 = tiq3.model(flag);
               String text3 = flag
                  ? Localization.s("aura ", "аура ")
                  : Localization.s("model ", "модель ");
               text2 = tiq3.getLong("hits", 0L)
                  + Localization.s(" hits", " уд.")
                  + "  ·  "
                  + (
                     tck2 == null
                        ? text3 + Localization.s("none", "нет")
                        : text3 + Math.round(tck2.similarity) + "%"
                  );
            }

            UiKit.SMALL
               .draw(
                  arg,
                  UiKit.SMALL.ellipsize(text2, 146.0F - (f8 - f2) - 8.0F),
                  f8,
                  UiKit.SMALL.centerTop(f7 + 20.5F),
                  flag4 ? ThemeManager.accent() : ThemeManager.textMuted
               );
            if (flag2 || this.pendingDeleteProfile == tiq3) {
               float f13 = 14.0F;
               float f9 = f2 + 146.0F - f13 - 5.0F;
               float f10 = f7 + (30.0F - f13) * 0.5F;
               boolean flag5 = this.pendingDeleteProfile == tiq3 && System.currentTimeMillis() - this.pendingDeleteProfileAt < 3000L;
               boolean flag6 = UiKit.inside(f, g, f9, f10, f13, f13);
               UiKit.iconButton(arg, Icons.TRASH, f9, f10, f13, flag6 ? 1.0F : 0.0F, flag5, 1.0F);
               this.clickZones.add(new ClickZone(f9, f10, f13, f13, () -> this.iij(tiq3), null));
               if (flag6) {
                  this.hoverHint = flag5
                     ? Localization.s(
                        "Click again to delete it with all recordings",
                        "Ещё клик — удалить вместе с записями"
                     )
                     : Localization.s("Delete the profile", "Удалить профиль");
               }
            }

            this.clickZones.add(new ClickZone(f2, f7, 146.0F, 30.0F, () -> this.selectProfile(tiq3), () -> {
               this.selectProfile(tiq3);
               if (tiq3.aura()) {
                  KillAura.useStudio(tiq3);
               } else if (tiq3.walk()) {
                  NeuroRotation.useForWalk(tiq3);
               } else if (tiq3.mine()) {
                  NeuroRotation.useForMine(tiq3);
               } else {
                  NeuroRotation.activate(tiq3);
               }
            }));
            if (flag2 && this.hoverHint == null) {
               this.hoverHint = flag
                  ? Localization.s(
                     "Click — open  ·  right click — KillAura uses it",
                     "Клик — открыть  ·  ПКМ — KillAura берёт его"
                  )
                  : (
                     tiq3.mine()
                        ? Localization.s(
                           "Click — open  ·  right click — AutoMine digs with it",
                           "Клик — открыть  ·  ПКМ — AutoMine копает им"
                        )
                        : (
                           tiq3.walk()
                              ? Localization.s(
                                 "Click — open  ·  right click — AutoEnd / AutoWarden walk with it",
                                 "Клик — открыть  ·  ПКМ — AutoEnd / AutoWarden ходят им"
                              )
                              : Localization.s(
                                 "Click — open  ·  right click — the aim uses it",
                                 "Клик — открыть  ·  ПКМ — аим берёт его"
                              )
                        )
                  );
            }
         }
      }

      if (this.profiles.isEmpty()) {
         UiKit.SMALL
            .draw(
               arg,
               Localization.s("No profiles yet", "Профилей пока нет"),
               f2 + 4.0F,
               UiKit.SMALL.centerTop(f3 + 10.0F),
               ThemeManager.textMuted
            );
      }

      Draw2D.popScissor(arg);
      float f11 = this.panelY + 360.0F - 16.0F - 8.0F - 20.0F;
      this.newProfileField.x = f2;
      this.newProfileField.y = f11;
      this.newProfileField.w = 124.0F;
      this.newProfileField.h = 18.0F;
      this.newProfileField.render(arg, clickGuiScreen, f, g, 0.016F);
      float f12 = f2 + 146.0F - 18.0F;
      boolean flag7 = UiKit.inside(f, g, f12, f11, 18.0F, 18.0F);
      UiKit.primaryButton(arg, "", Icons.PLUS, f12, f11, 18.0F, 18.0F, flag7 ? 1.0F : 0.0F, 0.0F);
      this.clickZones.add(new ClickZone(f12, f11, 18.0F, 18.0F, this::createProfile, null));
      if (flag7) {
         this.hoverHint = Localization.s("Create a profile", "Создать профиль");
      }
   }

   private void iij(NeuroProfile arg) {
      long l = System.currentTimeMillis();
      if (this.pendingDeleteProfile == arg && l - this.pendingDeleteProfileAt <= 3000L) {
         this.pendingDeleteProfile = null;
         if (TrainingCoordinator.sessionProfile() == arg) {
            TrainingCoordinator.stop();
         }

         if (TrainingCoordinator.training() && TrainingCoordinator.job().profile == arg) {
            TrainingCoordinator.cancelTraining();
         }

         if (NeuroRotation.activeProfile() == arg) {
            NeuroRotation.activate(null);
         }

         if (NeuroRotation.mineProfile() == arg) {
            NeuroRotation.activateMine(null);
         }

         if (NeuroRotation.walkProfile() == arg) {
            NeuroRotation.activateWalk(null);
         }

         if (KillAura.studioProfile() == arg) {
            KillAura.useStudio(null);
         }

         try {
            NeuroProfile.delete(arg);
            this.toast(Localization.s("Profile deleted", "Профиль удалён"), Icons.TRASH, false);
         } catch (IOException iOException) {
            this.toast(
               Localization.s("Can't delete it", "Не получилось удалить"), Icons.CLOSE, true
            );
         }

         this.refreshProfiles();
         if (this.selectedProfile == null && !this.profiles.isEmpty()) {
            this.selectedProfile = this.profiles.get(0);
         }
      } else {
         this.pendingDeleteProfile = arg;
         this.pendingDeleteProfileAt = l;
      }
   }

   private void iik(GuiGraphics arg) {
      float f = this.panelX + 12.0F + 146.0F + 10.0F;
      float f2 = this.panelX + 510.0F - 12.0F - f;
      float f3 = this.panelY + 180.0F - 10.0F;
      UiKit.CARD_TITLE
         .drawCentered(
            arg,
            Localization.s("Create a profile on the left", "Создай профиль слева"),
            f + f2 * 0.5F,
            UiKit.CARD_TITLE.centerTop(f3),
            ThemeManager.textDim
         );
      UiKit.SMALL
         .drawCentered(
            arg,
            Localization.s(
               "One profile = one aim style: record, train, use",
               "Профиль = один стиль аима: записал, обучил, пользуешься"
            ),
            f + f2 * 0.5F,
            UiKit.SMALL.centerTop(f3 + 14.0F),
            ThemeManager.textMuted
         );
   }

   private void iil(GuiGraphics arg, float f, float g, float h, float i, float j) {
      NeuroProfile tiq2 = this.selectedProfile;
      float f2 = this.section(arg, Localization.s("Mining recording", "Запись копания"), h, i);
      MineTapeRecorder ttl2 = TrainingCoordinator.mineRecorder();
      boolean flag = ttl2 != null && TrainingCoordinator.sessionProfile() == tiq2;
      long l = tiq2.getLong("mine.blocks", 0L);
      long l2 = tiq2.getLong("mine.decisions", 0L);
      long l3 = tiq2.getLong("mine.ticks", 0L);
      long l4 = tiq2.getLong("mine.diamonds", 0L);
      long l5 = tiq2.getLong("mine.farmed", 0L);
      if (flag) {
         int[] is2 = ttl2.unsaved();
         l += is2[0];
         l2 += is2[1];
         l3 += is2[2];
         l4 += is2[3];
         l5 += is2[4];
      }

      float f7 = (j - 6.0F) * 0.5F;
      this.statCard(
         arg,
         Localization.s("blocks clicked", "кликов по блокам"),
         String.valueOf(l),
         h,
         f2,
         f7,
         false
      );
      this.statCard(
         arg,
         Localization.s("farmed with 3x3", "нафармлено с 3×3"),
         String.valueOf(l5),
         h + f7 + 6.0F,
         f2,
         f7,
         true
      );
      f2 += 30.0F;
      this.statCard(arg, Localization.s("recorded", "записано"), minutes(l3 / 20L), h, f2, f7, false);
      this.statCard(
         arg,
         Localization.s("diamonds", "алмазов"),
         String.valueOf(l4),
         h + f7 + 6.0F,
         f2,
         f7,
         false
      );
      f2 += 32.0F;
      float f3 = 18.0F;
      float f4 = j - 50.0F;
      boolean flag2 = UiKit.inside(f, g, h, f2, f4, f3);
      if (flag) {
         UiKit.primaryButton(
            arg, Localization.s("Stop", "Стоп"), Icons.PAUSE, h, f2, f4, f3, flag2 ? 1.0F : 0.0F, 0.0F
         );
         this.clickZones.add(new ClickZone(h, f2, f4, f3, TrainingCoordinator::stop, null));
      } else {
         UiKit.primaryButton(
            arg,
            Localization.s("Record mining", "Записать копание"),
            Icons.PLAY,
            h,
            f2,
            f4,
            f3,
            flag2 ? 1.0F : 0.0F,
            0.0F
         );
         this.clickZones.add(new ClickZone(h, f2, f4, f3, () -> {
            TrainingCoordinator.startMining(tiq2);
            this.close();
            if (this.screen != null) {
               this.screen.onClose();
            }
         }, null));
      }

      if (flag2) {
         this.hoverHint = Localization.s(
            "Mine yourself with a pickaxe: what you break, your turns and walking are recorded",
            "Копай сам киркой: пишется что ломаешь, как крутишь камеру и как ходишь"
         );
      }

      float f5 = h + f4 + 6.0F;
      float f6 = j - f4 - 6.0F;
      boolean flag3 = System.currentTimeMillis() - this.clearRecordingsAt < 3000L;
      boolean flag4 = UiKit.inside(f, g, f5, f2, f6, f3);
      UiKit.secondaryButton(
         arg,
         flag3 ? Localization.s("Sure?", "Точно?") : "",
         Icons.TRASH,
         f5,
         f2,
         f6,
         f3,
         flag4 ? 1.0F : 0.0F,
         0.0F
      );
      this.clickZones.add(new ClickZone(f5, f2, f6, f3, () -> this.clearRecordings(tiq2), null));
      if (flag4) {
         this.hoverHint = Localization.s(
            "Delete all recordings of this profile (the model stays)",
            "Удалить все записи профиля (модель останется)"
         );
      }

      f2 += f3 + 6.0F;
      String text;
      int i2;
      if (flag && ttl2.paused) {
         text = Localization.s("Paused: ", "Пауза: ") + NeuroStatusHud.reasonText(ttl2.pauseReason);
         i2 = -678620;
      } else if (flag) {
         text = (
               ttl2.mineFound()
                  ? Localization.s(
                     "Mine found · recording", "Шахта найдена · пишу"
                  )
                  : Localization.s(
                     "No mine board near · recording all blocks",
                     "Табличка шахты не видна · пишу все блоки"
                  )
            )
            + Localization.s(" · choices ", " · решений ")
            + l2;
         i2 = ttl2.mineFound() ? ThemeManager.accent() : ThemeManager.textDim;
      } else {
         text = l2 > 0L
            ? Localization.s("Choices to learn from: ", "Решений для учёбы: ") + l2
            : Localization.s(
               "5–10 minutes of mining is enough to train",
               "Для обучения хватит 5–10 минут копания"
            );
         i2 = ThemeManager.textMuted;
      }

      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text, j), h, UiKit.SMALL.centerTop(f2 + 4.0F), i2);
      f2 += 16.0F;
      f2 = this.section(arg, Localization.s("What is recorded", "Что пишется"), h, f2);
      String[] texts = new String[]{
         Localization.s("what you break and in which order", "что ломаешь и в каком порядке"),
         Localization.s(
            "your turns: speed, start, overshoots",
            "поворот камеры: скорость, разгон, перелёты"
         ),
         Localization.s(
            "movement: W A S D, jumps, sprint",
            "движение: W A S D, прыжки, спринт"
         ),
         Localization.s(
            "how much you farmed: learns from your best moments",
            "сколько нафармил: учится на твоих лучших моментах"
         ),
         Localization.s(
            "a 3D snapshot of the blocks around you every tick",
            "3D-снимок блоков вокруг каждый тик"
         )
      };

      for (String text2 : texts) {
         Draw2D.circle(arg, h + 2.0F, f2 + 5.5F, 1.4F, ThemeManager.accent());
         UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, j - 8.0F), h + 7.0F, UiKit.SMALL.centerTop(f2 + 5.5F), ThemeManager.textDim);
         f2 += 11.0F;
      }

      f2 += 4.0F;
      double d = TrainingCoordinator.unit(Minecraft.getInstance());
      MineModel ttb2 = tiq2.mineModel();
      String text3 = Localization.s("Sensitivity: ", "Сенса: ")
         + fixed3(d)
         + Localization.s("°/count", "°/отсчёт")
         + cloudSuffix(tiq2);
      if (ttb2 != null && ttb2.hand.unit > 0.0F && Math.abs(ttb2.hand.unit - d) / ttb2.hand.unit > 0.15) {
         text3 = text3 + Localization.s("  ·  model: ", "  ·  у модели: ") + fixed3(ttb2.hand.unit);
      }

      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text3, j), h, UiKit.SMALL.centerTop(f2 + 5.0F), ThemeManager.textMuted);
   }

   private static String iim(NeuroProfile arg) {
      return "AutoWarden"
            .equals(arg.get("walk.with", "AutoEnd"))
         ? "AutoWarden"
         : "AutoEnd";
   }

   private void iin(GuiGraphics arg, float f, float g, float h, float i, float j) {
      NeuroProfile tiq2 = this.selectedProfile;
      float f2 = this.section(arg, Localization.s("Walking recording", "Запись ходьбы"), h, i);
      WalkTapeRecorder tyd2 = TrainingCoordinator.walkRecorder();
      boolean flag = tyd2 != null && TrainingCoordinator.sessionProfile() == tiq2;
      long l = tiq2.getLong("walk.ticks", 0L);
      long l2 = tiq2.getLong("walk.meters", 0L);
      long l3 = tiq2.getLong("walk.routes", 0L);
      long l4 = tiq2.getLong("walk.jumps", 0L);
      if (flag) {
         double[] ds = tyd2.unsaved();
         l += Math.round(ds[0]);
         l2 += Math.round(ds[1]);
         l3 += Math.round(ds[2]);
         l4 += Math.round(ds[3]);
      }

      float f7 = (j - 6.0F) * 0.5F;
      this.statCard(arg, Localization.s("recorded", "записано"), minutes(l / 20L), h, f2, f7, true);
      this.statCard(
         arg,
         Localization.s("walked", "пройдено"),
         l2 + Localization.s(" m", " м"),
         h + f7 + 6.0F,
         f2,
         f7,
         false
      );
      f2 += 30.0F;
      this.statCard(arg, Localization.s("routes", "маршрутов"), String.valueOf(l3), h, f2, f7, false);
      this.statCard(arg, Localization.s("jumps", "прыжков"), String.valueOf(l4), h + f7 + 6.0F, f2, f7, false);
      f2 += 32.0F;
      String text = flag ? tyd2.module : iim(tiq2);
      this.ijr(
         arg,
         f,
         g,
         Localization.s("Lines from", "Линии от"),
         text,
         h,
         f2,
         j,
         () -> {
            if (!flag) {
               tiq2.set(
                  "walk.with",
                  "AutoEnd".equals(iim(tiq2)) ? "AutoWarden" : "AutoEnd"
               );
               tiq2.save();
            }
         },
         () -> {
            if (!flag) {
               tiq2.set(
                  "walk.with",
                  "AutoEnd".equals(iim(tiq2)) ? "AutoWarden" : "AutoEnd"
               );
               tiq2.save();
            }
         },
         Localization.s(
            "Which module plans the routes and does the looting while you walk",
            "Какой модуль строит маршруты и лутает, пока ты идёшь"
         )
      );
      f2 += 20.0F;
      float f3 = 18.0F;
      float f4 = j - 50.0F;
      boolean flag2 = UiKit.inside(f, g, h, f2, f4, f3);
      if (flag) {
         UiKit.primaryButton(
            arg,
            Localization.s("Stop", "Стоп"),
            Icons.PAUSE,
            h,
            f2,
            f4,
            f3,
            flag2 ? 1.0F : 0.0F,
            0.0F
         );
         this.clickZones.add(new ClickZone(h, f2, f4, f3, TrainingCoordinator::stop, null));
      } else {
         UiKit.primaryButton(
            arg,
            Localization.s("Record walking", "Записать ходьбу"),
            Icons.PLAY,
            h,
            f2,
            f4,
            f3,
            flag2 ? 1.0F : 0.0F,
            0.0F
         );
         this.clickZones.add(new ClickZone(h, f2, f4, f3, () -> {
            TrainingCoordinator.startWalking(tiq2, iim(tiq2));
            this.close();
            if (this.screen != null) {
               this.screen.onClose();
            }
         }, null));
      }

      if (flag2) {
         this.hoverHint = Localization.s(
            "The module draws the route, you walk it yourself; it loots by itself",
            "Модуль рисует маршрут, идёшь по нему сам; лутает он сам"
         );
      }

      float f5 = h + f4 + 6.0F;
      float f6 = j - f4 - 6.0F;
      boolean flag3 = System.currentTimeMillis() - this.clearRecordingsAt < 3000L;
      boolean flag4 = UiKit.inside(f, g, f5, f2, f6, f3);
      UiKit.secondaryButton(
         arg,
         flag3 ? Localization.s("Sure?", "Точно?") : "",
         Icons.TRASH,
         f5,
         f2,
         f6,
         f3,
         flag4 ? 1.0F : 0.0F,
         0.0F
      );
      this.clickZones.add(new ClickZone(f5, f2, f6, f3, () -> this.clearRecordings(tiq2), null));
      if (flag4) {
         this.hoverHint = Localization.s(
            "Delete all recordings of this profile (the model stays)",
            "Удалить все записи профиля (модель останется)"
         );
      }

      f2 += f3 + 6.0F;
      String text2;
      int i2;
      if (flag && tyd2.paused) {
         text2 = Localization.s("Paused: ", "Пауза: ") + NeuroStatusHud.reasonText(tyd2.pauseReason);
         i2 = -678620;
      } else if (flag) {
         text2 = Localization.s("Walk along the line · routes ", "Иди по линии · маршрутов ")
            + l3;
         i2 = ThemeManager.accent();
      } else {
         text2 = l > 0L
            ? Localization.s("Recorded: ", "Записано: ") + minutes(l / 20L)
            : Localization.s(
               "5–10 minutes of walking is enough to train",
               "Для обучения хватит 5–10 минут ходьбы"
            );
         i2 = ThemeManager.textMuted;
      }

      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, j), h, UiKit.SMALL.centerTop(f2 + 4.0F), i2);
      f2 += 16.0F;
      f2 = this.section(arg, Localization.s("What is recorded", "Что пишется"), h, f2);
      String[] texts = new String[]{
         Localization.s(
            "how you follow the line: W A S D, sprint, jumps",
            "как идёшь по линии: W A S D, спринт, прыжки"
         ),
         Localization.s(
            "your speed and your camera turns while walking",
            "твоя скорость и поворот камеры при ходьбе"
         ),
         Localization.s(
            "how you correct when you leave the line",
            "как поправляешься, если ушёл с линии"
         ),
         Localization.s(
            "looting is not recorded: the bot does it",
            "лутание не пишется: его делает бот"
         )
      };

      for (String text3 : texts) {
         Draw2D.circle(arg, h + 2.0F, f2 + 5.5F, 1.4F, ThemeManager.accent());
         UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text3, j - 8.0F), h + 7.0F, UiKit.SMALL.centerTop(f2 + 5.5F), ThemeManager.textDim);
         f2 += 11.0F;
      }

      f2 += 4.0F;
      double d = TrainingCoordinator.unit(Minecraft.getInstance());
      String text4 = Localization.s("Sensitivity: ", "Сенса: ")
         + fixed3(d)
         + Localization.s("°/count", "°/отсчёт")
         + cloudSuffix(tiq2);
      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text4, j), h, UiKit.SMALL.centerTop(f2 + 5.0F), ThemeManager.textMuted);
   }

   private void iio(GuiGraphics arg, float f, float g, NeuroProfile arg2, float h, float i, float j) {
      WalkModel txs2 = arg2.walkModel();
      if (txs2 == null) {
         boolean flag3 = "old".equals(arg2.walkIssue());
         UiKit.LABEL
            .draw(
               arg,
               flag3
                  ? Localization.s(
                     "Old model: train again", "Старая модель: обучи заново"
                  )
                  : Localization.s("Not trained yet", "Ещё не обучена"),
               h,
               UiKit.LABEL.centerTop(i + 6.0F),
               ThemeManager.textMuted
            );
         i += 16.0F;
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "Walk the lines yourself for 5–10 minutes, then train",
                        "Походи по линиям сам 5–10 минут, потом обучи"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 4.0F),
               ThemeManager.textMuted
            );
      } else {
         String text2 = new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(txs2.created));
         UiKit.LABEL
            .draw(
               arg,
               Localization.s("Walks like you ", "Ходьба как у тебя ")
                  + Math.round(txs2.keysAcc)
                  + "%",
               h,
               UiKit.LABEL.centerTop(i + 6.0F),
               txs2.keysAcc > txs2.keysBase + 5.0 ? ThemeManager.accent() : ThemeManager.text
            );
         UiKit.SMALL
            .drawRight(arg, text2 + "  ·  " + minutes(txs2.samples / 20), h + j, UiKit.SMALL.centerTop(i + 6.0F), ThemeManager.textMuted);
         i += 15.0F;
         WalkStyleStats txp2 = txs2.style;
         this.statRow(
            arg,
            Localization.s("Keys · just the usual", "Клавиши · просто обычные"),
            ijd(txs2.keysAcc) + " · " + ijd(txs2.keysBase),
            h,
            i,
            j
         );
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s("Camera turns · ceiling", "Поворот камеры · потолок"),
            ijd(txs2.yawSim) + " · " + ijd(txs2.yawCeil),
            h,
            i,
            j
         );
         i += 12.0F;
         this.statRow(
            arg, Localization.s("Camera pitch", "Наклон камеры"), ijd(txs2.pitchSim), h, i, j
         );
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s("Jumps · sprint", "Прыжки · спринт"),
            ijd(txs2.jumpAcc) + " · " + ijd(txs2.sprintAcc),
            h,
            i,
            j
         );
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s("Your pace · sprint", "Твой темп · спринт"),
            fixed1(txp2.speed)
               + Localization.s(" m/s · ", " м/с · ")
               + Math.round(txp2.sprintShare * 100.0F)
               + "%",
            h,
            i,
            j
         );
         i += 12.0F;
         double d = iip(txs2);
         this.statRow(
            arg,
            Localization.s("Bot now", "Бот сейчас"),
            d < 0.0
               ? Localization.s("not walking yet", "ещё не ходил")
               : fixed1(d) + Localization.s(" m/s", " м/с"),
            h,
            i,
            j
         );
         i += 12.0F;
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "checked on walking it never saw",
                        "проверено на ходьбе, которой не видела"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 4.0F),
               ThemeManager.textMuted
            );
         i += 13.0F;
         float f2 = 18.0F;
         boolean flag = NeuroRotation.walksWith(arg2);
         boolean flag2 = UiKit.inside(f, g, h, i, j, f2);
         if (flag) {
            UiKit.secondaryButton(
               arg,
               Localization.s(
                  "AutoEnd / AutoWarden walk with it",
                  "AutoEnd / AutoWarden ходят ей"
               ),
               Icons.CHECK,
               h,
               i,
               j,
               f2,
               flag2 ? 1.0F : 0.0F,
               0.0F
            );
            this.clickZones
               .add(
                  new ClickZone(
                     h,
                     i,
                     j,
                     f2,
                     () -> {
                        NeuroRotation.activateWalk(null);
                        this.toast(
                           Localization.s(
                              "The modules walk on their own again",
                              "Модули снова ходят сами"
                           ),
                           Icons.INFO,
                           false
                        );
                     },
                     null
                  )
               );
            if (flag2) {
               this.hoverHint = Localization.s(
                  "Click — back to the built-in walking",
                  "Клик — вернуть встроенную ходьбу"
               );
            }
         } else {
            UiKit.primaryButton(
               arg,
               Localization.s(
                  "Use in AutoEnd / AutoWarden",
                  "Использовать в AutoEnd / AutoWarden"
               ),
               Icons.CHECK,
               h,
               i,
               j,
               f2,
               flag2 ? 1.0F : 0.0F,
               0.0F
            );
            this.clickZones
               .add(
                  new ClickZone(
                     h,
                     i,
                     j,
                     f2,
                     () -> {
                        NeuroRotation.useForWalk(arg2);
                        this.toast(
                           Localization.s(
                              "AutoEnd and AutoWarden walk like you now (NeuroRotation on)",
                              "AutoEnd и AutoWarden ходят как ты (NeuroRotation включён)"
                           ),
                           Icons.CHECK,
                           false
                        );
                     },
                     null
                  )
               );
            if (flag2) {
               this.hoverHint = Localization.s(
                  "The modules walk their routes with this model",
                  "Модули ходят по маршрутам этой моделью"
               );
            }
         }
      }
   }

   private static double iip(WalkModel arg) {
      double d = -1.0;

      for (WalkBrain tvz2 : new WalkBrain[]{
         AutoEndModule.mainInstance() == null ? null : AutoEndModule.mainInstance().walkBrain(), AutoWarden.mainInstance() == null ? null : AutoWarden.mainInstance().walkBrain()
      }) {
         if (tvz2 != null && tvz2.model == arg) {
            d = Math.max(d, tvz2.speed());
         }
      }

      return d;
   }

   private void iiq(GuiGraphics arg, float f, float g, float h, float i, float j) {
      NeuroProfile tiq2 = this.selectedProfile;
      if (tiq2.walk()) {
         this.iin(arg, f, g, h, i, j);
      } else if (tiq2.mine()) {
         this.iil(arg, f, g, h, i, j);
      } else {
         float f2 = this.section(arg, Localization.s("Recording", "Запись"), h, i);
         long l = tiq2.getLong("hits", 0L);
         long l2 = tiq2.getLong("filtered", 0L);
         long l3 = tiq2.getLong("ticks", 0L);
         boolean flag = TrainingCoordinator.mode() == TrainingMode.RECORD && TrainingCoordinator.sessionProfile() == tiq2 && TrainingCoordinator.recorder() != null;
         if (flag) {
            l += TrainingCoordinator.recorder().hits;
            l2 += TrainingCoordinator.recorder().failures;
            l3 += TrainingCoordinator.recorder().recorded;
         }

         float f3 = (j - 6.0F) * 0.5F;
         this.statCard(arg, Localization.s("good hits", "удачных ударов"), String.valueOf(l), h, f2, f3, true);
         this.statCard(
            arg,
            Localization.s("misses filtered", "промахов отсеяно"),
            String.valueOf(l2),
            h + f3 + 6.0F,
            f2,
            f3,
            false
         );
         f2 += 30.0F;
         this.statCard(arg, Localization.s("recorded", "записано"), minutes(l3 / 20L), h, f2, f3, false);
         this.statCard(
            arg,
            Localization.s("sessions", "сессий"),
            String.valueOf(tiq2.getLong("sessions", 0L)),
            h + f3 + 6.0F,
            f2,
            f3,
            false
         );
         f2 += 32.0F;
         float f4 = 18.0F;
         float f5 = j - 50.0F;
         boolean flag2 = UiKit.inside(f, g, h, f2, f5, f4);
         if (flag) {
            UiKit.primaryButton(
               arg,
               Localization.s("Stop", "Стоп"),
               Icons.PAUSE,
               h,
               f2,
               f5,
               f4,
               flag2 ? 1.0F : 0.0F,
               0.0F
            );
            this.clickZones.add(new ClickZone(h, f2, f5, f4, TrainingCoordinator::stop, null));
         } else {
            UiKit.primaryButton(
               arg,
               Localization.s("Record on stands", "Запись со стендами"),
               Icons.PLAY,
               h,
               f2,
               f5,
               f4,
               flag2 ? 1.0F : 0.0F,
               0.0F
            );
            this.clickZones.add(new ClickZone(h, f2, f5, f4, () -> {
               TrainingCoordinator.startRecording(tiq2);
               this.close();
               if (this.screen != null) {
                  this.screen.onClose();
               }
            }, null));
         }

         if (flag2) {
            this.hoverHint = Localization.s(
               "Stands appear around you: hit them yourself, only good aiming is kept",
               "Вокруг появятся стенды: бей их сам, в обучение идут только удачные наведения"
            );
         }

         float f6 = h + f5 + 6.0F;
         float f7 = j - f5 - 6.0F;
         boolean flag3 = System.currentTimeMillis() - this.clearRecordingsAt < 3000L;
         boolean flag4 = UiKit.inside(f, g, f6, f2, f7, f4);
         UiKit.secondaryButton(
            arg,
            flag3 ? Localization.s("Sure?", "Точно?") : "",
            Icons.TRASH,
            f6,
            f2,
            f7,
            f4,
            flag4 ? 1.0F : 0.0F,
            0.0F
         );
         this.clickZones.add(new ClickZone(f6, f2, f7, f4, () -> this.clearRecordings(tiq2), null));
         if (flag4) {
            this.hoverHint = Localization.s(
               "Delete all recordings of this profile (the model stays)",
               "Удалить все записи профиля (модель останется)"
            );
         }

         f2 += f4 + 6.0F;
         this.ijq(
            arg,
            f,
            g,
            Localization.s("Record real fights", "Писать реальные бои"),
            tiq2.fights(),
            h,
            f2,
            j,
            () -> {
               tiq2.set("fights", !tiq2.fights());
               tiq2.save();
            },
            Localization.s(
               "Also records your fights with players while AimAssist and the bots are off (into the profile in use)",
               "Пишет и твои бои с игроками, пока AimAssist и боты выключены (в профиль, который используется)"
            )
         );
         f2 += 22.0F;
         f2 = this.section(arg, Localization.s("Stands", "Стенды"), h, f2);
         this.ijs(
            arg,
            f,
            g,
            Localization.s("Count", "Количество"),
            String.valueOf(tiq2.standCount()),
            h,
            f2,
            j,
            () -> ijg(tiq2, "stands.count", tiq2.standCount() - 1),
            () -> ijg(tiq2, "stands.count", tiq2.standCount() + 1),
            Localization.s(
               "More stands — more switching between targets",
               "Больше стендов — больше переводов между целями"
            )
         );
         f2 += 16.0F;
         this.ijr(
            arg,
            f,
            g,
            Localization.s("Behaviour", "Поведение"),
            ijk(tiq2.standMode()),
            h,
            f2,
            j,
            () -> ijj(tiq2, "stands.mode", NeuroProfile.STAND_MODES, tiq2.standMode(), 1),
            () -> ijj(tiq2, "stands.mode", NeuroProfile.STAND_MODES, tiq2.standMode(), -1),
            Localization.s(
               "Mix switches between duel, strafe, jumps, walking",
               "Микс чередует дуэль, стрейф, прыжки, ходьбу"
            )
         );
         f2 += 16.0F;
         String text = fixed1(tiq2.standNear()) + "–" + fixed1(tiq2.standFar()) + Localization.s(" m", " м");
         this.ijs(
            arg,
            f,
            g,
            Localization.s("Distance", "Дистанция"),
            text,
            h,
            f2,
            j,
            () -> iji(tiq2, -0.3),
            () -> iji(tiq2, 0.3),
            Localization.s(
               "How far the stands keep; aiming counts even out of reach",
               "Как далеко держатся стенды; наведение засчитывается и вне досягаемости"
            )
         );
         f2 += 16.0F;
         this.ijs(
            arg,
            f,
            g,
            Localization.s("Speed", "Скорость"),
            Math.round(tiq2.standSpeed() * 100.0) + "%",
            h,
            f2,
            j,
            () -> ijh(tiq2, "stands.speed", Math.max(0.3, tiq2.standSpeed() - 0.1)),
            () -> ijh(tiq2, "stands.speed", Math.min(1.6, tiq2.standSpeed() + 0.1)),
            Localization.s(
               "How fast the stands move",
               "Как быстро двигаются стенды"
            )
         );
         f2 += 20.0F;
         double d = TrainingCoordinator.unit(Minecraft.getInstance());
         AimModel tck2 = tiq2.model(tiq2.aura());
         String text2 = Localization.s("Sensitivity: ", "Сенса: ")
            + fixed3(d)
            + Localization.s("°/count", "°/отсчёт")
            + cloudSuffix(tiq2);
         if (tck2 != null && tck2.unit > 0.0F && Math.abs(tck2.unit - d) / tck2.unit > 0.15) {
            text2 = text2
               + Localization.s("  ·  model: ", "  ·  у модели: ")
               + fixed3(tck2.unit);
         }

         UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, j), h, UiKit.SMALL.centerTop(f2 + 5.0F), ThemeManager.textMuted);
      }
   }

   private void iir(GuiGraphics arg, float f, float g, float h, float i, float j) {
      NeuroProfile tiq2 = this.selectedProfile;
      boolean flag = tiq2.aura();
      boolean flag2 = tiq2.mine();
      boolean flag3 = tiq2.walk();
      boolean flag4 = flag2 || flag3;
      float f2 = i;
      if (!flag4 || flag2) {
         f2 = this.section(arg, Localization.s("Trainer", "Тренер"), h, i);
      }

      if (!flag4) {
         f2 = this.iis(arg, f, g, tiq2, flag, flag2, flag3, h, f2, j);
      }

      if (!flag && !flag3) {
         this.ijq(
            arg,
            f,
            g,
            Localization.s("Drop overshoots", "Без перелётов"),
            tiq2.clean(),
            h,
            f2,
            j,
            () -> {
               tiq2.set("trainer.clean", !tiq2.clean());
               tiq2.save();
            },
            Localization.s(
               "Cuts the moments you flew past the target out of the data",
               "Вырезает из данных моменты, где ты пролетал цель"
            )
         );
         f2 += 16.0F;
      }

      if (flag2) {
         int i2 = tiq2.mineBoost();
         this.ijr(
            arg,
            f,
            g,
            Localization.s("Net boost", "Буст сети"),
            i2 == 0 ? Localization.s("off", "выкл") : "+" + i2 + "%",
            h,
            f2,
            j,
            () -> ijf(tiq2, 1),
            () -> ijf(tiq2, -1),
            Localization.s(
               "How much better than you: faster hand and reaction, more of your best moves (by what you farmed)",
               "На сколько лучше тебя: быстрее рука и реакция, больше твоих самых удачных решений (по нафармленному)"
            )
         );
         f2 += 16.0F;
      }

      if (!flag4 || flag2) {
         f2 += 6.0F;
      }

      this.iit(arg, f, g, tiq2, h, f2, j);
   }

   private float iis(GuiGraphics arg, float f, float g, NeuroProfile arg2, boolean bl, boolean bl2, boolean bl3, float h, float i, float j) {
      this.ijr(
         arg,
         f,
         g,
         Localization.s("Purpose", "Назначение"),
         bl
            ? "KillAura"
            : (
               bl2
                  ? Localization.s("Mine", "Шахта")
                  : (
                     bl3
                        ? Localization.s("Walking", "Ходьба")
                        : Localization.s("Bots", "Боты")
                  )
            ),
         h,
         i,
         j,
         () -> ijj(arg2, "purpose", NeuroProfile.PURPOSES, arg2.purpose(), 1),
         () -> ijj(arg2, "purpose", NeuroProfile.PURPOSES, arg2.purpose(), -1),
         bl
            ? Localization.s(
               "KillAura: learns all your tracking near a target, similarity per axis X / Y",
               "KillAura: учит весь твой трекинг рядом с целью, сходство по осям X / Y"
            )
            : (
               bl3
                  ? Localization.s(
                     "Walking: learns how you follow a route — keys, pace, camera, corrections; AutoEnd and AutoWarden walk with it",
                     "Ходьба: учит как ты идёшь по маршруту — клавиши, темп, камера, поправки; так ходят AutoEnd и AutoWarden"
                  )
                  : (
                     bl2
                        ? Localization.s(
                           "Mine: learns how you dig — which block next, your turns, your walking; AutoMine digs with it",
                           "Шахта: учит как ты копаешь — какой блок следующий, поворот и ходьбу; так копает AutoMine"
                        )
                        : Localization.s(
                           "Bots: learns the aiming that ended in a hit; AutoMine, AutoEnd, AutoWarden turn with it",
                           "Боты: учит наведение, которое закончилось ударом; им крутят AutoMine, AutoEnd, AutoWarden"
                        )
                  )
            )
      );
      i += 16.0F;
      this.ijr(
         arg,
         f,
         g,
         Localization.s("Quality", "Качество"),
         ijl(arg2.quality()),
         h,
         i,
         j,
         () -> ijj(arg2, "trainer.quality", NeuroProfile.QUALITIES, arg2.quality(), 1),
         () -> ijj(arg2, "trainer.quality", NeuroProfile.QUALITIES, arg2.quality(), -1),
         Localization.s(
            "More epochs learn finer, take longer",
            "Больше эпох — точнее, но дольше"
         )
      );
      i += 16.0F;
      this.ijr(
         arg,
         f,
         g,
         Localization.s("Network", "Сеть"),
         ijm(arg2.size()),
         h,
         i,
         j,
         () -> ijj(arg2, "trainer.size", NeuroProfile.SIZES, arg2.size(), 1),
         () -> ijj(arg2, "trainer.size", NeuroProfile.SIZES, arg2.size(), -1),
         Localization.s(
            "Bigger needs more data; medium suits most",
            "Большой нужно больше данных; средняя подходит почти всем"
         )
      );
      i += 16.0F;
      this.ijq(
         arg,
         f,
         g,
         Localization.s("Mirror left / right", "Зеркалить лево / право"),
         arg2.mirror(),
         h,
         i,
         j,
         () -> {
            arg2.set("trainer.mirror", !arg2.mirror());
            arg2.save();
         },
         Localization.s(
            "Learns both directions from each flick: twice the data",
            "Учит оба направления из каждого флика: данных вдвое больше"
         )
      );
      return i + 16.0F;
   }

   private void iit(GuiGraphics arg, float f, float g, NeuroProfile arg2, float h, float i, float j) {
      boolean flag = arg2.aura();
      boolean flag2 = arg2.mine();
      boolean flag3 = arg2.walk();
      TrainingJob tct2 = TrainingCoordinator.job();
      boolean flag4 = tct2 != null && !tct2.done && tct2.profile == arg2;
      float f2 = 18.0F;
      if (flag4) {
         TrainingProgress tmw2 = tct2.progress;
         float f3 = tmw2.epochs <= 0 ? 0.0F : Math.min(1.0F, (tmw2.epoch + ("check".equals(tmw2.phase) ? 1.0F : 0.5F)) / tmw2.epochs);
         float f4 = j - 56.0F;
         Draw2D.round(arg, h, i + 6.0F, f4, 6.0F, 3.0F, ThemeManager.track);
         Draw2D.gradientH(arg, h, i + 6.0F, Math.max(6.0F, f4 * f3), 6.0F, 3.0F, ThemeManager.accent(), ThemeManager.accent2());
         String text3 = tmw2.phase;

         String text2 = switch (text3) {
            case "data" -> Localization.s("reading data…", "читаю данные…");
            case "cloud" -> Localization.s(
               "loading recordings from the cloud…",
               "загружаю записи из облака…"
            );
            case "brain" -> Localization.s(
                  "learning your picks ", "учу выбор блоков "
               )
               + (tmw2.epoch + 1)
               + "/"
               + tmw2.epochs;
            case "legs", "walk" -> Localization.s(
                  "learning your walking ", "учу ходьбу "
               )
               + (tmw2.epoch + 1)
               + "/"
               + tmw2.epochs;
            case "check" -> Localization.s(
               "checking on unseen walking…", "проверяю на новой ходьбе…"
            );
            case "tune" -> Localization.s(
               "matching X / Y texture…", "подгоняю текстуру X / Y…"
            );
            case "finish" -> Localization.s("finishing…", "заканчиваю…");
            default -> Localization.s("epoch ", "эпоха ")
               + (tmw2.epoch + 1)
               + "/"
               + tmw2.epochs
               + "  ·  "
               + Localization.s("horizon ", "горизонт ")
               + tmw2.horizon;
         };
         UiKit.SMALL.draw(arg, text2, h, UiKit.SMALL.centerTop(i + 17.0F), ThemeManager.textDim);
         float f8 = h + j - 50.0F;
         boolean flag9 = UiKit.inside(f, g, f8, i, 50.0F, f2);
         UiKit.secondaryButton(
            arg, Localization.s("Cancel", "Отмена"), Icons.CLOSE, f8, i, 50.0F, f2, flag9 ? 1.0F : 0.0F, 0.0F
         );
         this.clickZones.add(new ClickZone(f8, i, 50.0F, f2, TrainingCoordinator::cancelTraining, null));
         i += 24.0F;
         this.lineChart(arg, tmw2.curve, h, i, j, 16.0F);
         i += 20.0F;
      } else {
         boolean flag5 = TrainingCoordinator.training();
         boolean flag6 = UiKit.inside(f, g, h, i, j, f2);
         if (flag5) {
            UiKit.secondaryButton(
               arg,
               Localization.s("Another profile is training", "Обучается другой профиль"),
               Icons.CLOCK,
               h,
               i,
               j,
               f2,
               0.0F,
               0.0F
            );
         } else {
            UiKit.primaryButton(arg, Localization.s("Train", "Обучить"), Icons.REFRESH, h, i, j, f2, flag6 ? 1.0F : 0.0F, 0.0F);
            this.clickZones.add(new ClickZone(h, i, j, f2, () -> {
               TrainingCoordinator.train(arg2);
               this.lastJob = null;
            }, null));
            if (flag6) {
               this.hoverHint = Localization.s(
                  "Trains in the background, you can keep playing",
                  "Обучается в фоне, можно играть дальше"
               );
            }
         }

         i += f2 + 6.0F;
         if (tct2 != null && tct2.done && tct2.profile == arg2 && tct2.error != null && !"cancel".equals(tct2.error)) {
            UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(iid(tct2.error, tct2.aura, tct2.mine, tct2.walk), j), h, UiKit.SMALL.centerTop(i + 4.0F), -1750963);
            i += 12.0F;
         }
      }

      if (flag3) {
         float f7 = i + 2.0F;
         i = this.section(arg, Localization.s("Walking model", "Модель ходьбы"), h, f7);
         this.iiz(arg, f, g, arg2, h + j, f7 + 5.0F);
         if (this.versionsView) {
            this.ija(arg, f, g, arg2, h, i, j);
         } else {
            this.iio(arg, f, g, arg2, h, i, j);
         }
      } else if (flag2) {
         float f6 = i + 2.0F;
         i = this.section(arg, Localization.s("Mine model", "Модель шахты"), h, f6);
         this.iiz(arg, f, g, arg2, h + j, f6 + 5.0F);
         if (this.versionsView) {
            this.ija(arg, f, g, arg2, h, i, j);
         } else {
            this.iiv(arg, f, g, arg2, h, i, j);
         }
      } else {
         float f5 = i + 2.0F;
         i = this.section(
            arg,
            flag
               ? Localization.s("Aura model", "Модель ауры")
               : Localization.s("Model", "Модель"),
            h,
            f5
         );
         this.iiz(arg, f, g, arg2, h + j, f5 + 5.0F);
         if (this.versionsView) {
            this.ija(arg, f, g, arg2, h, i, j);
         } else {
            AimModel tck2 = arg2.model(flag);
            if (tck2 == null) {
               UiKit.LABEL
                  .draw(
                     arg,
                     Localization.s("Not trained yet", "Ещё не обучена"),
                     h,
                     UiKit.LABEL.centerTop(i + 6.0F),
                     ThemeManager.textMuted
                  );
               i += 16.0F;
               String text5 = flag
                  ? Localization.s(
                     "Fight stands (Duel / Strafe) for 3–5 minutes, then train",
                     "Подерись со стендами (Дуэль / Стрейф) 3–5 минут, потом обучи"
                  )
                  : Localization.s(
                     "Record 3–5 minutes on stands, then train",
                     "Запиши 3–5 минут на стендах, потом обучи"
                  );
               UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text5, j), h, UiKit.SMALL.centerTop(i + 4.0F), ThemeManager.textMuted);
            } else if (flag) {
               this.iiu(arg, f, g, arg2, tck2, h, i, j);
            } else {
               String text4 = new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(tck2.created));
               UiKit.LABEL
                  .draw(
                     arg,
                     Localization.s("Similarity ", "Сходство ")
                        + Math.round(tck2.similarity)
                        + "%",
                     h,
                     UiKit.LABEL.centerTop(i + 6.0F),
                     ThemeManager.text
                  );
               UiKit.SMALL
                  .drawRight(
                     arg,
                     text4 + "  ·  " + tck2.hits + Localization.s(" hits", " уд."),
                     h + j,
                     UiKit.SMALL.centerTop(i + 6.0F),
                     ThemeManager.textMuted
                  );
               i += 15.0F;
               this.statRow(
                  arg,
                  Localization.s("Peak speed", "Пик скорости"),
                  fixed1(tck2.userPeak) + " / " + fixed1(tck2.modelPeak) + "°",
                  h,
                  i,
                  j
               );
               i += 12.0F;
               this.statRow(
                  arg,
                  Localization.s("Time to target", "Время наведения"),
                  fixed1(tck2.userEntry)
                     + " / "
                     + fixed1(tck2.modelEntry)
                     + Localization.s(" t", " т"),
                  h,
                  i,
                  j
               );
               i += 12.0F;
               this.statRow(
                  arg,
                  Localization.s("Overshoots", "Перелёты"),
                  Math.round(tck2.overshootUser * 100.0) + "% / " + Math.round(tck2.overshootModel * 100.0) + "%",
                  h,
                  i,
                  j
               );
               i += 12.0F;
               if (tck2.axes.length >= 21) {
                  this.statRow(
                     arg,
                     Localization.s("Similarity X / Y", "Сходство X / Y"),
                     ijd(tck2.axisScore(0)) + " / " + ijd(tck2.axisScore(1)),
                     h,
                     i,
                     j
                  );
                  i += 12.0F;
               }

               UiKit.SMALL
                  .draw(
                     arg,
                     Localization.s("you / model", "ты / модель"),
                     h,
                     UiKit.SMALL.centerTop(i + 4.0F),
                     ThemeManager.textMuted
                  );
               i += 12.0F;
               boolean flag7 = NeuroRotation.activeProfile() == arg2;
               boolean flag8 = UiKit.inside(f, g, h, i, j, f2);
               if (flag7) {
                  UiKit.secondaryButton(arg, Localization.s("In use", "Используется"), Icons.CHECK, h, i, j, f2, 0.0F, 0.0F);
               } else {
                  UiKit.primaryButton(
                     arg,
                     Localization.s("Use", "Использовать"),
                     Icons.CHECK,
                     h,
                     i,
                     j,
                     f2,
                     flag8 ? 1.0F : 0.0F,
                     0.0F
                  );
                  this.clickZones.add(new ClickZone(h, i, j, f2, () -> NeuroRotation.activate(arg2), null));
                  if (flag8) {
                     this.hoverHint = Localization.s(
                        "AutoMine, AutoEnd and AutoWarden turn with it while NeuroRotation is on",
                        "AutoMine, AutoEnd и AutoWarden крутят им, пока включён NeuroRotation"
                     );
                  }
               }
            }
         }
      }
   }

   private void iiu(GuiGraphics arg, float f, float g, NeuroProfile arg2, AimModel arg3, float h, float i, float j) {
      String text2 = new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(arg3.created));
      UiKit.LABEL
         .draw(
            arg,
            Localization.s("Similarity ", "Сходство ") + Math.round(arg3.similarity) + "%",
            h,
            UiKit.LABEL.centerTop(i + 6.0F),
            ThemeManager.text
         );
      UiKit.SMALL
         .drawRight(arg, text2 + "  ·  " + minutes(arg3.steps / 20), h + j, UiKit.SMALL.centerTop(i + 6.0F), ThemeManager.textMuted);
      i += 15.0F;
      if (arg3.axes.length >= 21) {
         this.ijc(
            arg,
            "X",
            Localization.s("yaw", "по горизонтали"),
            arg3.axisScore(0),
            arg3.axisScore(2),
            h,
            i,
            j
         );
         i += 12.0F;
         this.ijc(
            arg,
            "Y",
            Localization.s("pitch", "по вертикали"),
            arg3.axisScore(1),
            arg3.axisScore(3),
            h,
            i,
            j
         );
         i += 13.0F;
         String[] texts = new String[]{
            Localization.s("Delta (speed)", "Дельта (скорость)"),
            Localization.s("Acceleration", "Ускорение"),
            Localization.s("Jerk", "Рывок"),
            Localization.s("Aim error", "Ошибка прицела"),
            Localization.s("Smoothness", "Плавность"),
            Localization.s("Overshoots", "Перелёты")
         };

         for (int i2 = 0; i2 < 6; i2++) {
            this.statRow(
               arg,
               texts[i2],
               "X " + ijd(arg3.axisScore(4 + i2)) + "   Y " + ijd(arg3.axisScore(10 + i2)),
               h,
               i,
               j
            );
            i += 11.0F;
         }

         this.statRow(
            arg,
            Localization.s(
               "Overshoots / 100 ticks, you · model",
               "Перелёты на 100 т, ты · модель"
            ),
            fixed1(arg3.axisScore(16)) + " · " + fixed1(arg3.axisScore(17)),
            h,
            i,
            j
         );
         i += 11.0F;
         double d = arg3.axisScore(20);
         this.statRow(
            arg,
            Localization.s("Reaction, aim points, top speed", "Реакция, точки, макс. скорость"),
            (
                  Double.isNaN(d)
                     ? "—"
                     : Math.round(d * 50.0) + Localization.s(" ms", " мс")
               )
               + " · "
               + (arg3.ownAim() ? Localization.s("yours", "твои") : "—")
               + " · "
               + (
                  arg3.turnCap > 0.0F
                     ? Math.round(arg3.turnCap) + "°/" + Localization.s("t", "т")
                     : "—"
               ),
            h,
            i,
            j
         );
         i += 11.0F;
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "on fights it never saw · ceiling = you vs you",
                        "на боях, которых не видела · потолок = ты vs ты"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 4.0F),
               ThemeManager.textMuted
            );
         i += 13.0F;
      } else {
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "Old model: retrain for your reaction, aim points, overshoots",
                        "Старая модель: переобучи — будут твои реакция, точки, перелёты"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 4.0F),
               -1727155
            );
         i += 13.0F;
      }

      float f3 = 18.0F;
      float f4 = (j - 6.0F) * 0.5F;
      boolean flag = KillAura.usesStudio(arg2);
      boolean flag2 = UiKit.inside(f, g, h, i, f4, f3);
      if (flag) {
         UiKit.secondaryButton(
            arg, Localization.s("In KillAura", "В KillAura"), Icons.CHECK, h, i, f4, f3, 0.0F, 0.0F
         );
      } else {
         UiKit.primaryButton(
            arg,
            Localization.s("Use in KillAura", "В KillAura"),
            Icons.CHECK,
            h,
            i,
            f4,
            f3,
            flag2 ? 1.0F : 0.0F,
            0.0F
         );
         this.clickZones.add(new ClickZone(h, i, f4, f3, () -> KillAura.useStudio(arg2), null));
         if (flag2) {
            this.hoverHint = Localization.s(
               "KillAura turns with this model instead of Profile 1",
               "KillAura будет крутить этой моделью вместо Профиля 1"
            );
         }
      }

      float f2 = h + f4 + 6.0F;
      boolean flag3 = TrainingCoordinator.mode() == TrainingMode.TEST && TrainingCoordinator.sessionProfile() == arg2;
      boolean flag4 = UiKit.inside(f, g, f2, i, f4, f3);
      UiKit.secondaryButton(
         arg,
         flag3
            ? Localization.s("Stop test", "Стоп теста")
            : Localization.s("Test on stands", "Тест на стендах"),
         flag3 ? Icons.PAUSE : Icons.PLAY,
         f2,
         i,
         f4,
         f3,
         flag4 ? 1.0F : 0.0F,
         0.0F
      );
      this.clickZones.add(new ClickZone(f2, i, f4, f3, () -> {
         if (flag3) {
            TrainingCoordinator.stop();
         } else {
            KillAura.useStudio(arg2);
            Module module = Jldlc.getInstance().getModuleManager().getByName("KillAura");
            if (module != null && !module.isEnabled()) {
               module.setEnabled(true);
            }

            TrainingCoordinator.startTest(arg2);
            this.close();
            if (this.screen != null) {
               this.screen.onClose();
            }
         }
      }, null));
      if (flag4) {
         this.hoverHint = Localization.s(
            "Stands come out and KillAura fights them with this model",
            "Выйдут стенды, KillAura будет биться с ними этой моделью"
         );
      }
   }

   private void iiv(GuiGraphics arg, float f, float g, NeuroProfile arg2, float h, float i, float j) {
      MineModel ttb2 = arg2.mineModel();
      if (ttb2 == null) {
         boolean flag3 = "old".equals(arg2.mineIssue());
         UiKit.LABEL
            .draw(
               arg,
               flag3
                  ? Localization.s("Old model: train again", "Старая модель: обучи заново")
                  : Localization.s("Not trained yet", "Ещё не обучена"),
               h,
               UiKit.LABEL.centerTop(i + 6.0F),
               ThemeManager.textMuted
            );
         i += 16.0F;
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "Mine a mine yourself for 5–10 minutes, then train",
                        "Покопай шахту сам 5–10 минут, потом обучи"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 4.0F),
               ThemeManager.textMuted
            );
      } else {
         String text2 = new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(ttb2.created));
         UiKit.LABEL
            .draw(
               arg,
               Localization.s("Picks like you ", "Выбор как у тебя ")
                  + Math.round(ttb2.top1)
                  + "%",
               h,
               UiKit.LABEL.centerTop(i + 6.0F),
               ttb2.top1 > ttb2.base1 + 5.0 ? ThemeManager.accent() : ThemeManager.text
            );
         UiKit.SMALL
            .drawRight(
               arg,
               text2 + "  ·  " + ttb2.events + Localization.s(" picks", " реш."),
               h + j,
               UiKit.SMALL.centerTop(i + 6.0F),
               ThemeManager.textMuted
            );
         i += 15.0F;
         PlaystyleStats tvq2 = ttb2.style;
         this.statRow(
            arg,
            Localization.s("Top 3 · just the nearest", "Топ-3 · просто ближайший"),
            ijd(ttb2.top3) + " · " + ijd(ttb2.base1),
            h,
            i,
            j
         );
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s(
               "Walks like you · usual move",
               "Ходьба как у тебя · обычно"
            ),
            ttb2.legs == null
               ? Localization.s("few data", "мало данных")
               : ijd(ttb2.legsAcc) + " · " + ijd(ttb2.legsBase),
            h,
            i,
            j
         );
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s(
               "Hand · overshoots you / model",
               "Рука · перелёты ты / модель"
            ),
            Math.round(ttb2.hand.similarity)
               + "% · "
               + Math.round(ttb2.hand.overshootUser * 100.0)
               + "% / "
               + Math.round(ttb2.hand.overshootModel * 100.0)
               + "%",
            h,
            i,
            j
         );
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s("You farm while working", "Твой фарм в работе"),
            Math.round(tvq2.activeRate)
               + Localization.s(" bl/min · ", " бл/мин · ")
               + fixed1(tvq2.activeDia)
               + Localization.s(" dia", " алм"),
            h,
            i,
            j
         );
         i += 12.0F;
         NeuralMinerController toq2 = AutoMine.neuroBrain();
         double d = toq2 != null && toq2.model == ttb2 ? toq2.rate() : -1.0;
         String text3 = d < 0.0
            ? Localization.s("not mining yet", "ещё не копал")
            : Math.round(d)
               + Localization.s(" bl/min", " бл/мин")
               + (
                  tvq2.activeRate > 0.0F
                     ? " ("
                        + (d >= tvq2.activeRate ? "+" : "")
                        + Math.round((d / tvq2.activeRate - 1.0) * 100.0)
                        + "%)"
                     : ""
               );
         this.statRow(arg, Localization.s("Bot now", "Бот сейчас"), text3, h, i, j);
         i += 12.0F;
         this.statRow(
            arg,
            Localization.s(
               "Reaction · flick · sprint",
               "Реакция · флик · спринт"
            ),
            (tvq2.reactionMs > 0 ? tvq2.reactionMs + Localization.s(" ms", " мс") : "—")
               + " · "
               + Math.round(tvq2.turnRate)
               + "°/"
               + Localization.s("t", "т")
               + " · "
               + Math.round(tvq2.sprintShare * 100.0F)
               + "%",
            h,
            i,
            j
         );
         i += 12.0F;
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "checked on choices it never saw",
                        "проверено на решениях, которых не видела"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 4.0F),
               ThemeManager.textMuted
            );
         i += 13.0F;
         float f2 = 18.0F;
         boolean flag = NeuroRotation.minesWith(arg2);
         boolean flag2 = UiKit.inside(f, g, h, i, j, f2);
         if (flag) {
            UiKit.secondaryButton(
               arg,
               Localization.s("AutoMine digs with it", "AutoMine копает ей"),
               Icons.CHECK,
               h,
               i,
               j,
               f2,
               flag2 ? 1.0F : 0.0F,
               0.0F
            );
            this.clickZones
               .add(
                  new ClickZone(
                     h,
                     i,
                     j,
                     f2,
                     () -> {
                        NeuroRotation.activateMine(null);
                        this.toast(
                           Localization.s(
                              "AutoMine is back to its own digging",
                              "AutoMine снова копает сам"
                           ),
                           Icons.INFO,
                           false
                        );
                     },
                     null
                  )
               );
            if (flag2) {
               this.hoverHint = Localization.s(
                  "Click — AutoMine goes back to the built-in digging",
                  "Клик — вернуть AutoMine встроенное копание"
               );
            }
         } else {
            UiKit.primaryButton(
               arg,
               Localization.s("Use in AutoMine", "Использовать в AutoMine"),
               Icons.CHECK,
               h,
               i,
               j,
               f2,
               flag2 ? 1.0F : 0.0F,
               0.0F
            );
            this.clickZones
               .add(
                  new ClickZone(
                     h,
                     i,
                     j,
                     f2,
                     () -> {
                        NeuroRotation.useForMine(arg2);
                        this.toast(
                           Localization.s(
                              "AutoMine digs like you now (NeuroRotation on)",
                              "AutoMine копает как ты (NeuroRotation включён)"
                           ),
                           Icons.CHECK,
                           false
                        );
                     },
                     null
                  )
               );
            if (flag2) {
               this.hoverHint = Localization.s(
                  "AutoMine picks blocks, turns and walks with this model",
                  "AutoMine выбирает блоки, крутит и ходит этой моделью"
               );
            }
         }
      }
   }

   private void selectProfile(NeuroProfile arg) {
      if (this.selectedProfile != arg) {
         this.versionsView = false;
         this.versionScroll = 0.0F;
      }

      this.selectedProfile = arg;
      if (arg != null) {
         arg.prefetch();
      }
   }

   private static String cloudSuffix(NeuroProfile arg) {
      if (!CloudFiles.online()) {
         return Localization.s("  ·  cloud off", "  ·  облако выкл");
      } else if (arg.recordingsLoading()) {
         int i2 = Math.max(0, arg.recordingsTotal());
         return Localization.s("  ·  cloud ", "  ·  облако ")
            + arg.recordingsLoaded()
            + "/"
            + i2;
      } else {
         int i = arg.recordingsTotal();
         return i < 0
            ? ""
            : Localization.s("  ·  in cloud: ", "  ·  в облаке: ")
               + i
               + Localization.s(" rec.", " зап.");
      }
   }

   private List<CloudFileEntry> profileVersions(NeuroProfile arg) {
      ArrayList list = new ArrayList();
      String text = arg.kind();

      for (CloudFileEntry eyg2 : arg.versions()) {
         if (text.equals(eyg2.meta().get("kind"))) {
            list.add(eyg2);
         }
      }

      return list;
   }

   private void iiz(GuiGraphics arg, float f, float g, NeuroProfile arg2, float h, float i) {
      int i2 = this.profileVersions(arg2).size();
      CloudSaveState tik2 = arg2.cloud(arg2.kind());
      String text = this.versionsView
         ? Localization.s("back", "назад")
         : (
               tik2 == CloudSaveState.SAVING
                  ? Localization.s("saving · ", "сохраняю · ")
                  : (tik2 == CloudSaveState.FAILED ? Localization.s("not saved · ", "не сохранена · ") : "")
            )
            + Localization.s("versions ", "версии ")
            + i2;
      float f2 = Math.max(16.0F, UiKit.SMALL.width(text) + 9.0F);
      boolean flag = UiKit.inside(f, g, h - f2, i - 5.5F, f2, 11.0F);
      int i3 = tik2 == CloudSaveState.FAILED && !this.versionsView ? -1750963 : (!this.versionsView && !flag ? ThemeManager.textMuted : ThemeManager.accent());
      UiKit.drawChip(arg, text, h, i, i3, ThemeManager.stroke, flag ? 1.0F : 0.0F);
      this.clickZones.add(new ClickZone(h - f2, i - 5.5F, f2, 11.0F, () -> {
         this.versionsView = !this.versionsView;
         this.versionScroll = 0.0F;
         if (this.versionsView) {
            arg2.refreshVersions(true);
         }
      }, null));
      if (flag) {
         this.hoverHint = this.versionsView
            ? Localization.s("Back to the model", "Назад к модели")
            : Localization.s(
               "Every trained model is kept in the cloud: pick one to load, delete old ones",
               "Каждая обученная модель хранится в облаке: выбери и загрузи нужную, удали лишние"
            );
      }
   }

   private void ija(GuiGraphics arg, float f, float g, NeuroProfile arg2, float h, float i, float j) {
      float f2 = this.panelY + 360.0F - 16.0F - 12.0F;
      if (!CloudFiles.online()) {
         UiKit.SMALL
            .draw(
               arg,
               UiKit.SMALL
                  .ellipsize(
                     Localization.s(
                        "Cloud is off: start the game through the loader",
                        "Облако недоступно: запусти игру через лоадер"
                     ),
                     j
                  ),
               h,
               UiKit.SMALL.centerTop(i + 6.0F),
               ThemeManager.textMuted
            );
      } else {
         List list2 = this.profileVersions(arg2);
         if (list2.isEmpty()) {
            UiKit.SMALL
               .draw(
                  arg,
                  UiKit.SMALL
                     .ellipsize(
                        arg2.versionsLoading()
                           ? Localization.s("Loading the list…", "Загружаю список…")
                           : Localization.s(
                              "No saved versions yet: train a model",
                              "Сохранённых версий пока нет: обучи модель"
                           ),
                        j
                     ),
                  h,
                  UiKit.SMALL.centerTop(i + 6.0F),
                  ThemeManager.textMuted
               );
         } else {
            float f3 = 24.0F;
            float f4 = f2 - i;
            float f5 = Math.max(0.0F, list2.size() * f3 - 2.0F - f4);
            this.versionScroll = Math.min(this.versionScroll, f5);
            this.versionScrollShown = this.versionScrollShown + (this.versionScroll - this.versionScrollShown) * 0.35F;
            String text2 = arg2.activeKey(arg2.kind());
            Draw2D.pushScissor(arg, h - 2.0F, i, j + 4.0F, f4);
            float f6 = ThemeManager.r(5.0F);

            for (int i2 = 0; i2 < list2.size(); i2++) {
               CloudFileEntry eyg2 = (CloudFileEntry)list2.get(i2);
               float f7 = i + i2 * f3 - this.versionScrollShown;
               if (!(f7 + f3 < i) && !(f7 > f2)) {
                  boolean flag = arg2.ownVersion(eyg2);
                  boolean flag2 = flag && eyg2.key().equals(text2);
                  boolean flag3 = UiKit.inside(f, g, h, f7, j, f3 - 2.0F) && UiKit.inside(f, g, h, i, j, f4);
                  int i3 = flag2 ? Colors.lerp(ThemeManager.field, ThemeManager.accent(), 0.16F) : ThemeManager.field;
                  Draw2D.round(arg, h, f7, j, f3 - 2.0F, f6, flag3 ? Colors.lerp(i3, ThemeManager.fieldHover, 0.5F) : i3);
                  if (flag2) {
                     Draw2D.outline(arg, h, f7, j, f3 - 2.0F, f6, 1.0F, ThemeManager.accent(180));
                  }

                  long l;
                  try {
                     l = Long.parseLong(eyg2.meta().getOrDefault("created", "0"));
                  } catch (NumberFormatException numberFormatException) {
                     l = 0L;
                  }

                  if (l <= 0L) {
                     l = eyg2.uploaded() * 1000L;
                  }

                  String text3 = new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(l));
                  String text4 = flag
                     ? ""
                     : Localization.s("  ·  from ", "  ·  из ")
                        + eyg2.meta().getOrDefault("profile", "?");
                  float f8 = 52.0F;
                  float f9 = j - f8 - 30.0F;
                  UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text3 + text4, f9), h + 6.0F, UiKit.SMALL.centerTop(f7 + 7.0F), flag2 ? ThemeManager.accent() : ThemeManager.text);
                  UiKit.SMALL
                     .draw(
                        arg,
                        UiKit.SMALL
                           .ellipsize(
                              ijb(eyg2)
                                 + "  ·  "
                                 + Math.max(1, Math.round((float)eyg2.size() / 1024.0F))
                                 + Localization.s(" KB", " КБ"),
                              f9
                           ),
                        h + 6.0F,
                        UiKit.SMALL.centerTop(f7 + 16.0F),
                        ThemeManager.textMuted
                     );
                  float f10 = h + j - f8 - (flag ? 22.0F : 4.0F);
                  float f11 = f7 + 4.0F;
                  if (flag2) {
                     UiKit.drawChip(
                        arg,
                        Localization.s("in use", "используется"),
                        f10 + f8,
                        f7 + 11.0F,
                        ThemeManager.accent(),
                        ThemeManager.stroke,
                        0.0F
                     );
                  } else {
                     boolean flag4 = UiKit.inside(f, g, f10, f11, f8, 14.0F) && UiKit.inside(f, g, h, i, j, f4);
                     UiKit.secondaryButton(
                        arg,
                        Localization.s("Load", "Загрузить"),
                        null,
                        f10,
                        f11,
                        f8,
                        14.0F,
                        flag4 ? 1.0F : 0.0F,
                        0.0F
                     );
                     if (f7 >= i - 1.0F && f7 + f3 <= f2 + 1.0F) {
                        this.clickZones
                           .add(
                              new ClickZone(
                                 f10,
                                 f11,
                                 f8,
                                 14.0F,
                                 () -> {
                                    arg2.useVersion(eyg2);
                                    this.toast(
                                       Localization.s("Loading this version…", "Загружаю эту версию…"),
                                       Icons.REFRESH,
                                       false
                                    );
                                 },
                                 null
                              )
                           );
                     }

                     if (flag4) {
                        this.hoverHint = flag
                           ? Localization.s(
                              "Use this version of the model",
                              "Использовать эту версию модели"
                           )
                           : Localization.s(
                              "Copy this model into this profile and use it",
                              "Скопировать эту модель в профиль и использовать"
                           );
                     }
                  }

                  if (flag) {
                     float f12 = h + j - 18.0F;
                     boolean flag5 = eyg2.key().equals(this.pendingDeleteKey) && System.currentTimeMillis() - this.pendingDeleteAt < 3000L;
                     boolean flag6 = UiKit.inside(f, g, f12, f11, 14.0F, 14.0F) && UiKit.inside(f, g, h, i, j, f4);
                     UiKit.iconButton(arg, Icons.TRASH, f12, f11, 14.0F, flag6 ? 1.0F : 0.0F, flag5, 1.0F);
                     if (f7 >= i - 1.0F && f7 + f3 <= f2 + 1.0F) {
                        this.clickZones.add(new ClickZone(f12, f11, 14.0F, 14.0F, () -> {
                           if (eyg2.key().equals(this.pendingDeleteKey) && System.currentTimeMillis() - this.pendingDeleteAt <= 3000L) {
                              this.pendingDeleteKey = null;
                              arg2.deleteVersion(eyg2);
                              this.toast(Localization.s("Version deleted", "Версия удалена"), Icons.TRASH, false);
                           } else {
                              this.pendingDeleteKey = eyg2.key();
                              this.pendingDeleteAt = System.currentTimeMillis();
                           }
                        }, null));
                     }

                     if (flag6) {
                        this.hoverHint = flag5
                           ? Localization.s(
                              "Click again to delete it from the cloud",
                              "Ещё клик — удалить из облака"
                           )
                           : Localization.s("Delete this version", "Удалить эту версию");
                     }
                  }
               }
            }

            Draw2D.popScissor(arg);
         }
      }
   }

   private static String ijb(CloudFileEntry arg) {
      Map map = arg.meta();
      if ("walk".equals(map.get("kind"))) {
         return Localization.s("keys ", "клавиши ")
            + map.getOrDefault("keys", "?")
            + "%  ·  "
            + Localization.s("turns ", "поворот ")
            + map.getOrDefault("turn", "?")
            + "%";
      } else if ("mine".equals(map.get("kind"))) {
         String text = (String)map.getOrDefault("legs", "");
         String text2 = (String)map.getOrDefault("boost", "0");
         return Localization.s("picks ", "выбор ")
            + map.getOrDefault("top1", "?")
            + "%  ·  "
            + Localization.s("hand ", "рука ")
            + map.getOrDefault("hand", "?")
            + "%"
            + (
               text.isEmpty()
                  ? ""
                  : "  ·  "
                     + Localization.s("walk ", "ходьба ")
                     + text
                     + "%"
            )
            + ("0".equals(text2) ? "" : "  ·  +" + text2 + "%");
      } else {
         return Localization.s("similarity ", "сходство ")
            + map.getOrDefault("similarity", "?")
            + "%";
      }
   }

   private void ijc(GuiGraphics arg, String string, String string2, double d, double e, float f, float g, float h) {
      UiKit.SMALL.draw(arg, string + "  " + string2, f, UiKit.SMALL.centerTop(g + 5.0F), ThemeManager.textDim);
      String text2 = Double.isNaN(e)
         ? ""
         : Localization.s("  ceiling ", "  потолок ") + ijd(e);
      float f2 = UiKit.SMALL.width(text2);
      UiKit.SMALL.drawRight(arg, text2, f + h, UiKit.SMALL.centerTop(g + 5.0F), ThemeManager.textMuted);
      int i = d >= 90.0 ? ThemeManager.accent() : ThemeManager.text;
      UiKit.LABEL.drawRight(arg, ijd(d), f + h - f2, UiKit.LABEL.centerTop(g + 5.0F), i);
   }

   private static String ijd(double d) {
      return Double.isNaN(d) ? "—" : Math.round(d) + "%";
   }

   private void clearRecordings(NeuroProfile arg) {
      long l = System.currentTimeMillis();
      if (l - this.clearRecordingsAt > 3000L) {
         this.clearRecordingsAt = l;
      } else {
         this.clearRecordingsAt = 0L;
         if (TrainingCoordinator.sessionProfile() == arg) {
            TrainingCoordinator.stop();
         }

         try {
            arg.clearRecordings();
            this.toast(
               Localization.s("Recordings deleted", "Записи удалены"),
               Icons.TRASH,
               false
            );
         } catch (IOException iOException) {
            this.toast(
               Localization.s("Can't delete them", "Не получилось удалить"), Icons.CLOSE, true
            );
         }
      }
   }

   private static void ijf(NeuroProfile arg, int i) {
      int[] is = NeuroProfile.BOOSTS;
      int i2 = 0;

      for (int i3 = 0; i3 < is.length; i3++) {
         if (is[i3] == arg.mineBoost()) {
            i2 = i3;
         }
      }

      arg.set("mine.boost", is[(i2 + i + is.length) % is.length]);
      arg.save();
   }

   private static void ijg(NeuroProfile arg, String string, int i) {
      arg.set(string, i);
      arg.save();
   }

   private static void ijh(NeuroProfile arg, String string, double d) {
      arg.set(string, Math.round(d * 100.0) / 100.0);
      arg.save();
   }

   private static void iji(NeuroProfile arg, double d) {
      double d2 = Math.max(2.6, Math.min(6.5, arg.standFar() + d));
      arg.set("stands.far", Math.round(d2 * 10.0) / 10.0);
      arg.set("stands.near", Math.round(Math.max(2.0, d2 - 1.2) * 10.0) / 10.0);
      arg.save();
   }

   private static void ijj(NeuroProfile arg, String string, String[] strings, String string2, int i) {
      int i2 = 0;

      for (int i3 = 0; i3 < strings.length; i3++) {
         if (strings[i3].equals(string2)) {
            i2 = i3;
         }
      }

      arg.set(string, strings[(i2 + i + strings.length) % strings.length]);
      arg.save();
   }

   private static String ijk(String string) {
      return switch (string) {
         case "Duel" -> Localization.s("Duel", "Дуэль");
         case "Strafe" -> Localization.s("Strafe", "Стрейф");
         case "Jumpy" -> Localization.s("Jumps", "Прыжки");
         case "Walk" -> Localization.s("Walking", "Ходьба");
         case "Still" -> Localization.s("Standing", "Стоят");
         default -> Localization.s("Mix", "Микс");
      };
   }

   private static String ijl(String string) {
      return switch (string) {
         case "Fast" -> Localization.s("Fast", "Быстро");
         case "Max" -> Localization.s("Max", "Максимум");
         default -> Localization.s("Normal", "Норма");
      };
   }

   private static String ijm(String string) {
      return switch (string) {
         case "Small" -> Localization.s("Small", "Малая");
         case "Large" -> Localization.s("Large", "Большая");
         default -> Localization.s("Medium", "Средняя");
      };
   }

   private float section(GuiGraphics arg, String string, float f, float g) {
      UiKit.SECTION.draw(arg, string.toUpperCase(Locale.ROOT), f, UiKit.SECTION.centerTop(g + 5.0F), ThemeManager.textMuted);
      return g + 12.0F;
   }

   private void statCard(GuiGraphics arg, String string, String string2, float f, float g, float h, boolean bl) {
      float f2 = 26.0F;
      Draw2D.round(arg, f, g, h, f2, ThemeManager.r(6.0F), ThemeManager.field);
      UiKit.CARD_TITLE.draw(arg, string2, f + 7.0F, UiKit.CARD_TITLE.centerTop(g + 9.0F), bl ? ThemeManager.accent() : ThemeManager.text);
      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(string, h - 10.0F), f + 7.0F, UiKit.SMALL.centerTop(g + 19.5F), ThemeManager.textMuted);
   }

   private void statRow(GuiGraphics arg, String string, String string2, float f, float g, float h) {
      UiKit.SMALL.draw(arg, string, f, UiKit.SMALL.centerTop(g + 5.0F), ThemeManager.textDim);
      UiKit.SMALL.drawRight(arg, string2, f + h, UiKit.SMALL.centerTop(g + 5.0F), ThemeManager.text);
   }

   private void ijq(GuiGraphics arg, float f, float g, String string, boolean bl, float h, float i, float j, Runnable runnable, String string2) {
      boolean flag = UiKit.inside(f, g, h, i, j, 16.0F);
      UiKit.LABEL.draw(arg, UiKit.LABEL.ellipsize(string, j - 17.0F - 6.0F), h, UiKit.LABEL.centerTop(i + 8.0F), flag ? ThemeManager.text : ThemeManager.textDim);
      UiKit.drawSwitch(arg, h + j - 17.0F, i + 3.25F, bl ? 1.0F : 0.0F, flag ? 1.0F : 0.0F);
      this.clickZones.add(new ClickZone(h, i, j, 16.0F, runnable, null));
      if (flag) {
         this.hoverHint = string2;
      }
   }

   private void ijr(
      GuiGraphics arg, float f, float g, String string, String string2, float h, float i, float j, Runnable runnable, Runnable runnable2, String string3
   ) {
      boolean flag = UiKit.inside(f, g, h, i, j, 16.0F);
      UiKit.LABEL.draw(arg, string, h, UiKit.LABEL.centerTop(i + 8.0F), flag ? ThemeManager.text : ThemeManager.textDim);
      String text2 = string2 + "  ›";
      UiKit.drawChip(arg, text2, h + j, i + 8.0F, ThemeManager.text, ThemeManager.stroke, flag ? 1.0F : 0.0F);
      this.clickZones.add(new ClickZone(h, i, j, 16.0F, runnable, runnable2));
      if (flag) {
         this.hoverHint = string3 + Localization.s("  ·  right click — back", "  ·  ПКМ — назад");
      }
   }

   private void ijs(
      GuiGraphics arg, float f, float g, String string, String string2, float h, float i, float j, Runnable runnable, Runnable runnable2, String string3
   ) {
      UiKit.LABEL.draw(arg, string, h, UiKit.LABEL.centerTop(i + 8.0F), ThemeManager.textDim);
      float f2 = 12.0F;
      float f3 = Math.max(22.0F, UiKit.VALUE.width(string2) + 6.0F);
      float f4 = h + j - f2;
      float f5 = f4 - f3;
      float f6 = f5 - f2;
      float f7 = i + (16.0F - f2) * 0.5F;
      boolean flag = UiKit.inside(f, g, f6, f7, f2, f2);
      boolean flag2 = UiKit.inside(f, g, f4, f7, f2, f2);
      Draw2D.round(arg, f6, f7, f2, f2, ThemeManager.r(3.0F), flag ? ThemeManager.fieldHover : ThemeManager.field);
      Draw2D.round(arg, f4, f7, f2, f2, ThemeManager.r(3.0F), flag2 ? ThemeManager.fieldHover : ThemeManager.field);
      UiKit.VALUE.drawCentered(arg, "-", f6 + f2 * 0.5F, UiKit.VALUE.centerTop(f7 + f2 * 0.5F), flag ? ThemeManager.text : ThemeManager.textDim);
      IconRenderer.draw(arg, Icons.PLUS, f4 + f2 * 0.5F, f7 + f2 * 0.5F, 6.0F, flag2 ? ThemeManager.text : ThemeManager.textDim);
      UiKit.VALUE.drawCentered(arg, string2, f5 + f3 * 0.5F, UiKit.VALUE.centerTop(f7 + f2 * 0.5F), ThemeManager.text);
      this.clickZones.add(new ClickZone(f6, f7, f2, f2, runnable, null));
      this.clickZones.add(new ClickZone(f4, f7, f2, f2, runnable2, null));
      if (UiKit.inside(f, g, h, i, j, 16.0F)) {
         this.hoverHint = string3;
      }
   }

   private void lineChart(GuiGraphics arg, float[] fs, float f, float g, float h, float i) {
      Draw2D.round(arg, f, g, h, i, ThemeManager.r(4.0F), ThemeManager.field);
      if (fs.length >= 2) {
         float f2 = Float.MAX_VALUE;
         float f3 = -Float.MAX_VALUE;

         for (float f4 : fs) {
            if (Float.isFinite(f4)) {
               f2 = Math.min(f2, f4);
               f3 = Math.max(f3, f4);
            }
         }

         if (!(f3 > f2)) {
            f3 = f2 + 1.0F;
         }

         float f6 = 0.0F;
         float f7 = 0.0F;

         for (int i2 = 0; i2 < fs.length; i2++) {
            float f8 = f + 3.0F + (h - 6.0F) * i2 / (fs.length - 1.0F);
            float f5 = g + 3.0F + (i - 6.0F) * (1.0F - (fs[i2] - f2) / (f3 - f2));
            if (i2 > 0) {
               Draw2D.line(arg, f6, f7, f8, f5, 1.2F, ThemeManager.accent());
            }

            f6 = f8;
            f7 = f5;
         }
      }
   }

   private void drawFooter(GuiGraphics arg) {
      float f = this.panelY + 360.0F - 8.0F - 5.0F;
      Draw2D.rect(arg, this.panelX + 12.0F, this.panelY + 360.0F - 16.0F - 8.0F, 486.0F, 1.0F, ThemeManager.divider);
      boolean flag = this.selectedProfile != null && this.selectedProfile.aura();
      boolean flag2 = this.selectedProfile != null && this.selectedProfile.mine();
      boolean flag3 = this.selectedProfile != null && this.selectedProfile.walk();
      String text2 = this.hoverHint != null
         ? this.hoverHint
         : (
            flag3
               ? Localization.s(
                  "Record → train → AutoEnd / AutoWarden. You walk the drawn route, the model learns how you walk",
                  "Запись → обучение → AutoEnd / AutoWarden. Идёшь по нарисованному маршруту, модель учит как ты ходишь"
               )
               : (
                  flag2
                     ? Localization.s(
                        "Record → train → AutoMine. Learns what you break, how you turn and how you walk",
                        "Запись → обучение → AutoMine. Учит что ты ломаешь, как крутишь камеру и как ходишь"
                     )
                     : (
                        flag
                           ? Localization.s(
                              "Record → train → KillAura. Every tick near a target is learned; similarity per axis X / Y",
                              "Запись → обучение → KillAura. Учится каждый тик рядом с целью; сходство по осям X / Y"
                           )
                           : Localization.s(
                              "Record → train → use. Only aiming that ended in a hit is learned, misses are dropped",
                              "Запись → обучение → использовать. Учится только наведение, которое закончилось ударом, промахи отсеиваются"
                           )
                     )
               )
         );
      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, 486.0F), this.panelX + 12.0F, UiKit.SMALL.centerTop(f), this.hoverHint != null ? ThemeManager.text : ThemeManager.textMuted);
   }

   private static String minutes(long l) {
      return l / 60L + ":" + String.format(Locale.ROOT, "%02d", l % 60L);
   }

   private static String fixed1(double d) {
      return String.format(Locale.ROOT, "%.1f", d);
   }

   private static String fixed3(double d) {
      return String.format(Locale.ROOT, "%.3f", d);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (this.closeRequested) {
         return true;
      } else if (!UiKit.inside(f, g, this.panelX, this.panelY, 510.0F, 360.0F)) {
         this.close();
         return true;
      } else if (this.newProfileField.mouseClicked(clickGuiScreen, f, g, i)) {
         return true;
      } else {
         clickGuiScreen.focus(null);

         for (int i2 = this.clickZones.size() - 1; i2 >= 0; i2--) {
            ClickZone ige2 = this.clickZones.get(i2);
            if (UiKit.inside(f, g, ige2.x(), ige2.y(), ige2.w(), ige2.h())) {
               Runnable task = i == 1 ? ige2.right() : (i == 0 ? ige2.left() : null);
               if (task != null) {
                  task.run();
                  return true;
               }
            }
         }

         return true;
      }
   }

   @Override
   public void scrolled(double d) {
      if (this.versionsView && this.mouseX > this.panelX + 12.0F + 146.0F + 10.0F) {
         this.versionScroll = Math.max(0.0F, this.versionScroll - (float)d * 22.0F);
      } else {
         this.profileScroll = Math.max(0.0F, Math.min(this.iih(), this.profileScroll - (float)d * 34.0F));
      }
   }

   @Override
   public boolean keyPressed(ClickGuiScreen clickGuiScreen, int i, int j) {
      if (i != 256) {
         if (clickGuiScreen.focusedField() == this.newProfileField) {
            this.newProfileField.keyPressed(clickGuiScreen, i, j);
            return true;
         } else {
            return true;
         }
      } else {
         if (clickGuiScreen.focusedField() == this.newProfileField && !this.newProfileField.text.isEmpty()) {
            this.newProfileField.setText("");
         } else {
            this.close();
         }

         return true;
      }
   }
}
