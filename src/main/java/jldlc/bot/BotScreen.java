package jldlc.bot;

import jldlc.config.ConfigManager;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.BotConnectionState;
import jldlc.internal.BotClient;
import jldlc.internal.EntityLabel;
import jldlc.internal.BotCameraRenderer;
import jldlc.internal.CaptchaTracker;
import jldlc.internal.ChatSource;
import jldlc.internal.ChatLogEntry;
import jldlc.internal.BotManager;
import jldlc.internal.BotRadarTexture;
import jldlc.internal.BotRenderTexture;
import jldlc.internal.GlassTheme;
import jldlc.internal.ThemeManager;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.AutoEndModule;
import jldlc.internal.AutoWarden;
import jldlc.internal.LootEntry;
import jldlc.internal.LootItemCatalog;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.HiddenModuleNames;
import jldlc.internal.Localization;
import jldlc.modules.player.AutoMine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.player.LocalPlayer;

public final class BotScreen extends Screen {
   private static final float W = 600.0F;
   private static final float H = 318.0F;
   private static final float HEADER = 20.0F;
   private static final float PAD = 6.0F;
   private static final float LIST_W = 146.0F;
   private static final float MID_W = 226.0F;
   private static final float INFO_H = 18.0F;
   private static final float VIEW_H = 150.0F;
   private static final float TAB_H = 16.0F;
   private static final float SLOT = 20.0F;
   private static final float ROW = 30.0F;
   private static final float RADIUS = 8.0F;
   private static final float SIZE_TITLE = 8.5F;
   private static final float SIZE_NAME = 7.5F;
   private static final float SIZE_ROW = 7.0F;
   private static final float SIZE_SMALL = 6.5F;
   private static final float SIZE_CHAT = 6.5F;
   private static final float SIZE_TINY = 5.5F;
   private static final int GREEN = -10758549;
   private static final int AMBER = -1526966;
   private static final int RED = -2073765;
   private static final int GRAY = -7630435;
   private static final String[] F1_LABELS = new String[]{"Сейв", "Лут", "Способ ТП", "Хом", "Варп", "Макс. сундуков", "Задержка лута", "Зелья скорости"};
   private static final String[] F1_STATES = new String[]{
      "осматривается",
      "пополнение на сейве",
      "едет на анархию лута",
      "едет в город",
      "ищет сундук",
      "ждёт сундук",
      "лутает сундук",
      "убегает",
      "ждёт конца ПвП",
      "едет на сейв",
      "идёт на базу сейва"
   };
   private static final String[] F0_LABELS = new String[]{"Сейв Энд", "Лут Энд", "Способ ТП", "Варп", "Макс. ваз", "Кисть (песок)", "Зелья скорости"};
   private static final int[] LEGACY = new int[]{
      -16777216, -16777046, -16733696, -16733526, -5636096, -5635926, -22016, -5592406, -11184811, -11184641, -11141291, -11141121, -43691, -43521, -171, -1
   };
   private static float posX = Float.NaN;
   private static float posY = Float.NaN;
   private static BotClient selected;
   private static BotScreen.Tab tab = BotScreen.Tab.CHAT;
   private static boolean lootPicker;
   private static boolean cameraMode;
   private final List<BotScreen.Zone> zones = new ArrayList<>();
   private final BotScreen.Field nickField = new BotScreen.Field(16, "ник");
   private final BotScreen.Field addressField = new BotScreen.Field(80, "адрес сервера");
   private final BotScreen.Field chatField = new BotScreen.Field(256, "сообщение или /команда");
   private final BotScreen.Field botAddressField = new BotScreen.Field(80, "адрес");
   private final BotScreen.Field broadcastField = new BotScreen.Field(256, "всем: /an513, /tpa ник");
   private final BotScreen.Field captchaField = new BotScreen.Field(16, "цифры с картинки");
   private final Map<StringSetting, BotScreen.Field> settingFields = new HashMap<>();
   private final List<String> sentHistory = new ArrayList<>();
   private int pickerRow;
   private int mineScroll;
   private String allNotice;
   private long allNoticeTime;
   private boolean captchaExpand;
   private BotScreen.Field focused;
   private String formError;
   private long formErrorTime;
   private GuiGraphics ctx;
   private float scale = 1.0F;
   private float x;
   private float y;
   private boolean dragging;
   private double dragX;
   private double dragY;
   private boolean rotating;
   private boolean control;
   private boolean keyForward;
   private boolean keyBack;
   private boolean keyLeft;
   private boolean keyRight;
   private boolean keyJump;
   private boolean keySneak;
   private boolean keySprint;
   private boolean mouseAttack;
   private boolean mouseUse;
   private float listScroll;
   private float chatScroll;
   private int historyIndex = -1;
   private float viewX;
   private float viewY;
   private float viewW;
   private float viewH;
   private boolean viewShown;
   private ItemStack hoveredStack = ItemStack.EMPTY;
   private Slot hoveredSlot;
   private AbstractContainerMenu hoveredHandler;
   private BotScreen.ChatCache chatCache;

   public BotScreen() {
      super(Component.literal("Боты"));
   }

   protected void init() {
      if (this.addressField.text.isEmpty()) {
         this.addressField.setText(BotManager.get().suggestAddress());
      }

      if (selected != null && !BotManager.get().getBots().contains(selected)) {
         selected = null;
      }

      if (selected == null && !BotManager.get().getBots().isEmpty()) {
         selected = BotManager.get().getBots().get(0);
      }

      this.syncBotFields();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void removed() {
      this.setControl(false);
      this.commitSettingFields();
   }

   public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
      Draw2D.beginFrame();
      FrameClock.observe(context);
      ThemeManager.update(FrameClock.delta());
      float dim = (float)ThemeManager.DIM.get();
      if (this.minecraft != null && this.minecraft.level != null) {
         GlassTheme.capture(context, ThemeManager.BG_BLUR.getInt(), 1.0F, null);
         Draw2D.gradientV(
            context, 0.0F, 0.0F, this.width, this.height, 0.0F, Colors.withAlpha(0, (int)(255.0F * dim * 0.65F)), Colors.withAlpha(0, (int)(255.0F * dim))
         );
      } else {
         GlassTheme.skip();
         this.renderPanorama(context, delta);
         Draw2D.rect(context, 0.0F, 0.0F, this.width, this.height, Colors.withAlpha(0, (int)(255.0F * Math.max(0.3F, dim))));
      }
   }

   public void render(GuiGraphics context, int realX, int realY, float delta) {
      this.ctx = context;
      this.scale = Math.min(1.0F, Math.min((this.width - 8.0F) / 600.0F, (this.height - 8.0F) / 318.0F));
      this.scale = Math.max(0.3F, this.scale);
      int mouseX = Math.round(realX / this.scale);
      int mouseY = Math.round(realY / this.scale);
      this.zones.clear();
      this.viewShown = false;
      this.hoveredStack = ItemStack.EMPTY;
      this.hoveredSlot = null;
      this.hoveredHandler = null;
      this.captchaExpand = false;

      for (BotScreen.Field field : this.allFields()) {
         field.visible = false;
      }

      float screenW = this.width / this.scale;
      float screenH = this.height / this.scale;
      if (Float.isNaN(posX)) {
         posX = (screenW - 600.0F) / 2.0F;
         posY = (screenH - 318.0F) / 2.0F;
      }

      posX = Mth.clamp(posX, 0.0F, Math.max(0.0F, screenW - 600.0F));
      posY = Mth.clamp(posY, 0.0F, Math.max(0.0F, screenH - 318.0F));
      this.x = Math.round(posX);
      this.y = Math.round(posY);
      if (selected != null && !BotManager.get().getBots().contains(selected)) {
         selected = null;
      }

      if (this.control && (selected == null || selected.getPlayer() == null)) {
         this.setControl(false);
      }

      if (this.control && selected != null) {
         selected.getControl().setMovement(this.keyForward, this.keyBack, this.keyLeft, this.keyRight, this.keyJump, this.keySneak, this.keySprint);
      }

      FontFace.setRenderScale(this.scale);
      context.pose().pushMatrix();
      context.pose().scale(this.scale, this.scale);

      try {
         this.renderShell();
         this.renderList(mouseX, mouseY);
         if (selected == null) {
            this.renderEmpty();
         } else {
            this.renderBot(selected, mouseX, mouseY);
            if (this.captchaExpand) {
               this.renderCaptchaExpand(selected.getCaptcha());
            }
         }
      } finally {
         context.pose().popMatrix();
         FontFace.setRenderScale(1.0F);
      }

      if (selected != null) {
         LocalPlayer player = selected.getPlayer();
         if (player != null && !player.containerMenu.getCarried().isEmpty()) {
            ItemStack cursor = player.containerMenu.getCarried();
            context.renderItem(cursor, realX - 8, realY - 8);
            context.renderItemDecorations(this.font, cursor, realX - 8, realY - 8);
         } else if (!this.hoveredStack.isEmpty()) {
            context.setTooltipForNextFrame(this.font, this.hoveredStack, realX, realY);
         }
      }

      this.ctx = null;
   }

   private void renderShell() {
      float r = ThemeManager.r(12.0F);
      Draw2D.shadow(this.ctx, this.x, this.y + 3.0F, 600.0F, 318.0F, r, 14.0F, ThemeManager.shadow);
      boolean glass = GlassTheme.surface(
         this.ctx, this.x, this.y, 600.0F, 318.0F, r, GlassTheme.tint(ThemeManager.window, ThemeManager.windowTint()), Colors.withAlpha(ThemeManager.window, 255), (float)GlassTheme.EDGE.get(), GlassTheme.WINDOW
      );
      Draw2D.round(this.ctx, this.x, this.y, 600.0F, 20.0F, r, r, 0.0F, 0.0F, ThemeManager.panel);
      if (!glass || !GlassTheme.liquid()) {
         Draw2D.outline(this.ctx, this.x, this.y, 600.0F, 318.0F, r, 1.0F, glass ? Colors.withAlpha(16777215, 24) : ThemeManager.stroke);
      }

      Draw2D.round(this.ctx, this.x + 6.0F, this.y + 6.0F, 2.5F, 8.0F, 1.25F, accent(235));
      FontFace bold = semibold(8.5F);
      this.text(bold, "Боты", this.x + 14.0F, this.y + 10.0F, text());
      int online = 0;

      for (BotClient bot : BotManager.get().getBots()) {
         if (bot.getStatus() == BotConnectionState.ONLINE) {
            online++;
         }
      }

      Runtime runtime = Runtime.getRuntime();
      long used = runtime.totalMemory() - runtime.freeMemory() >> 20;
      long max = runtime.maxMemory() >> 20;
      String count = "в игре "
         + online
         + " из "
         + BotManager.get().getBots().size()
         + "   память "
         + String.format(Locale.ROOT, "%.1f / %.1f ГБ", used / 1024.0, max / 1024.0);
      this.text(medium(6.5F), count, this.x + 14.0F + bold.width("Боты") + 8.0F, this.y + 10.0F, textDim());
      float closeX = this.x + 600.0F - 18.0F;
      this.centered(medium(7.0F), "x", closeX + 6.0F, this.y + 10.0F, textDim());
      this.zone(closeX, this.y + 3.0F, 12.0F, 14.0F, b -> this.onClose());
   }

   private void renderEmpty() {
      float left = this.x + 6.0F + 146.0F + 6.0F;
      float cx = left + 218.0F;
      float cy = this.y + 159.0F;
      FontFace font = medium(7.0F);
      this.centered(font, "Добавь бота слева: ник оффлайн-аккаунта и адрес сервера.", cx, cy - 8.0F, textDim());
      this.centered(font, "Бот зайдёт сам - дальше /login в его чате и " + HiddenModuleNames.e() + ".", cx, cy + 5.0F, textDim());
   }

   private void renderList(int mouseX, int mouseY) {
      float left = this.x + 6.0F;
      float top = this.y + 20.0F + 6.0F;
      float formH = 82.0F;
      float listBottom = this.y + 318.0F - 6.0F - formH - 4.0F;
      Draw2D.round(this.ctx, left, top, 146.0F, listBottom - top, 7.0F, ThemeManager.card);
      List<BotClient> bots = BotManager.get().getBots();
      float content = bots.size() * 33.0F;
      float visible = listBottom - top - 6.0F;
      this.listScroll = Mth.clamp(this.listScroll, -Math.max(0.0F, content - visible), 0.0F);
      Draw2D.pushScissor(this.ctx, left, top + 2.0F, 146.0F, listBottom - top - 4.0F);
      float rowY = top + 3.0F + this.listScroll;

      for (BotClient bot : bots) {
         if (rowY + 30.0F >= top && rowY <= listBottom) {
            this.renderBotRow(bot, left + 3.0F, rowY, 140.0F, mouseX, mouseY, top, listBottom);
         }

         rowY += 33.0F;
      }

      Draw2D.popScissor(this.ctx);
      if (bots.isEmpty()) {
         this.centered(medium(7.0F), "ботов нет", left + 73.0F, (top + listBottom) / 2.0F, textDim());
      }

      this.renderAddForm(left, listBottom + 4.0F, 146.0F, formH, mouseX, mouseY);
   }

   private void renderBotRow(BotClient bot, float rx, float ry, float rw, int mouseX, int mouseY, float clipTop, float clipBottom) {
      boolean isSelected = bot == selected;
      boolean hover = hovered(mouseX, mouseY, rx, ry, rw, 30.0F) && mouseY >= clipTop && mouseY <= clipBottom;
      if (isSelected) {
         Draw2D.round(this.ctx, rx - 1.0F, ry - 1.0F, rw + 2.0F, 32.0F, 7.0F, accent(150));
         Draw2D.round(this.ctx, rx, ry, rw, 30.0F, 6.0F, Colors.withAlpha(ThemeManager.window, 220));
      }

      Draw2D.round(this.ctx, rx, ry, rw, 30.0F, 6.0F, hover ? ThemeManager.fieldHover : ThemeManager.field);
      this.zoneClip(rx, ry, rw, 30.0F, clipTop, clipBottom, b -> {
         selected = bot;
         this.chatScroll = 0.0F;
         this.syncBotFields();
      });
      Draw2D.round(this.ctx, rx + 6.0F, ry + 15.0F - 3.0F, 6.0F, 6.0F, 2.25F, statusColor(bot.getStatus()));
      float nameX = rx + 17.0F;
      float buttonsW = hover ? 44.0F : 0.0F;
      FontFace bold = semibold(7.5F);
      FontFace font = medium(6.5F);
      this.text(bold, trim(bold, bot.getName(), rw - 22.0F - buttonsW), nameX, ry + 9.0F, text());
      int subColor = textDim();
      String sub;
      if (bot.getStatus() == BotConnectionState.ONLINE && bot.getCaptcha().isPresent()) {
         sub = "капча - нужен код";
         subColor = -1526966;
      } else if (bot.getStatus() == BotConnectionState.ONLINE) {
         sub = bot.f0Run()
            ? bot.f0ref().getStateDescription()
            : (
               bot.f1Run()
                  ? "Варден: " + f1StateLabel(bot.f1ref().getStateIndex())
                  : (bot.f2Run() ? "Шахта: " + mineStatus(bot) : (bot.f3Run() ? "Обломки: " + bot.f3ref().status() : "в игре"))
            );
      } else if (bot.getReconnectAt() > 0L) {
         long left = Math.max(0L, (bot.getReconnectAt() - System.currentTimeMillis()) / 1000L);
         sub = "переподключение " + left + " с";
      } else {
         sub = bot.getStatusText();
      }

      this.text(font, trim(font, sub, rw - 22.0F - buttonsW), nameX, ry + 21.0F, subColor);
      LocalPlayer player = bot.getPlayer();
      if (player != null && !hover) {
         float barW = 30.0F;
         float ratio = Mth.clamp(player.getHealth() / Math.max(1.0F, player.getMaxHealth()), 0.0F, 1.0F);
         Draw2D.round(this.ctx, rx + rw - barW - 6.0F, ry + 7.5F, barW, 3.0F, 1.5F, ThemeManager.track);
         Draw2D.round(
            this.ctx,
            rx + rw - barW - 6.0F,
            ry + 7.5F,
            Math.max(3.0F, barW * ratio),
            3.0F,
            1.5F,
            ratio > 0.5F ? -10758549 : (ratio > 0.25F ? -1526966 : -2073765)
         );
      }

      if (hover) {
         boolean connected = bot.getStatus() != BotConnectionState.OFFLINE && bot.getStatus() != BotConnectionState.FAILED;
         float bx = rx + rw - 42.0F;
         this.smallButton(bx, ry + 15.0F - 7.0F, 24.0F, 14.0F, connected ? "выкл" : "вкл", mouseX, mouseY, b -> {
            if (connected) {
               bot.disconnect();
            } else {
               bot.connect();
            }
         });
         this.smallButton(bx + 26.0F, ry + 15.0F - 7.0F, 14.0F, 14.0F, "x", mouseX, mouseY, b -> {
            BotManager.get().remove(bot);
            if (selected == bot) {
               selected = BotManager.get().getBots().isEmpty() ? null : BotManager.get().getBots().get(0);
               this.syncBotFields();
            }
         });
      }
   }

   private void renderAddForm(float fx, float fy, float fw, float fh, int mouseX, int mouseY) {
      Draw2D.round(this.ctx, fx, fy, fw, fh, 7.0F, ThemeManager.card);
      FontFace font = medium(6.5F);
      float inner = fx + 5.0F;
      float innerW = fw - 10.0F;
      this.nickField.render(inner, fy + 5.0F, innerW, 16.0F, mouseX, mouseY);
      this.addressField.render(inner, fy + 24.0F, innerW, 16.0F, mouseX, mouseY);
      this.button(inner, fy + 44.0F, innerW, 16.0F, "Добавить бота", true, mouseX, mouseY, b -> this.addBot());
      boolean error = this.formError != null && System.currentTimeMillis() - this.formErrorTime < 5000L;
      String hint = error ? this.formError : "ник: латиница, цифры, _";
      this.text(font, trim(font, hint, innerW), inner, fy + 70.0F, error ? -2073765 : textDim());
   }

   private void addBot() {
      String nick = this.nickField.text.trim();
      String address = this.addressField.text.trim();
      if (!BotManager.isValidName(nick)) {
         this.formError = "ник - от 3 до 16 символов: A-Z, 0-9, _";
         this.formErrorTime = System.currentTimeMillis();
      } else if (address.isEmpty()) {
         this.formError = "укажи адрес сервера";
         this.formErrorTime = System.currentTimeMillis();
      } else {
         BotClient bot = BotManager.get().add(nick, address);
         if (bot != null) {
            selected = bot;
            this.nickField.setText("");
            this.formError = null;
            this.chatScroll = 0.0F;
            this.syncBotFields();
         }
      }
   }

   private void renderBot(BotClient bot, int mouseX, int mouseY) {
      float left = this.x + 6.0F + 146.0F + 6.0F;
      float right = this.x + 600.0F - 6.0F;
      float top = this.y + 20.0F + 6.0F;
      this.renderInfo(bot, left, top, right - left);
      float contentTop = top + 18.0F + 4.0F;
      float contentBottom = this.y + 318.0F - 6.0F;
      float rightX = left + 226.0F + 6.0F;
      LocalPlayer player = bot.getPlayer();
      boolean container = player != null && player.containerMenu != player.inventoryMenu;
      SetSetting picker = openPicker(bot);
      if (container) {
         this.renderContainer(bot, player, left, contentTop, 226.0F, contentBottom - contentTop, mouseX, mouseY);
      } else if (picker != null) {
         this.renderPicker(picker, left, contentTop, 226.0F, contentBottom - contentTop, mouseX, mouseY);
      } else if (player != null && bot.getCaptcha().isShown()) {
         this.renderCaptcha(bot, left, contentTop, 226.0F, contentBottom - contentTop, mouseX, mouseY);
      } else {
         this.renderView(bot, left, contentTop, 226.0F, 150.0F, mouseX, mouseY);
         this.renderInventory(bot, left, contentTop + 150.0F + 4.0F, 226.0F, contentBottom - contentTop - 150.0F - 4.0F, mouseX, mouseY);
      }

      this.renderTabs(bot, rightX, contentTop, right - rightX, contentBottom - contentTop, mouseX, mouseY);
   }

   private void renderInfo(BotClient bot, float ix, float iy, float iw) {
      Draw2D.round(this.ctx, ix, iy, iw, 18.0F, 6.0F, ThemeManager.card);
      FontFace bold = semibold(7.5F);
      FontFace font = medium(6.5F);
      float cy = iy + 9.0F;
      Draw2D.round(this.ctx, ix + 6.0F, cy - 3.0F, 6.0F, 6.0F, 2.25F, statusColor(bot.getStatus()));
      this.text(bold, bot.getName(), ix + 16.0F, cy, text());
      float cursor = ix + 16.0F + bold.width(bot.getName()) + 8.0F;
      LocalPlayer player = bot.getPlayer();
      String info;
      if (player == null) {
         info = bot.getStatusText();
      } else {
         BlockPos pos = player.blockPosition();
         ClientLevel level = bot.getWorld();
         String dim = level == null ? "?" : dimensionName(level.dimension().identifier().getPath());
         info = String.format(
            Locale.ROOT,
            "%.0f/%.0f hp   еда %d   %s   %d %d %d   пинг %s   %.1f мс",
            player.getHealth(),
            player.getMaxHealth(),
            player.getFoodData().getFoodLevel(),
            dim,
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            bot.getPing() < 0 ? "-" : String.valueOf(bot.getPing()),
            bot.getTickMillis()
         );
      }

      this.text(font, trim(font, info, ix + iw - 6.0F - cursor), cursor, cy, textDim());
   }

   private void renderView(BotClient bot, float vx, float vy, float vw, float vh, int mouseX, int mouseY) {
      this.viewX = vx;
      this.viewY = vy;
      this.viewW = vw;
      this.viewH = vh;
      this.viewShown = true;
      if (this.control) {
         Draw2D.round(this.ctx, vx - 1.5F, vy - 1.5F, vw + 3.0F, vh + 3.0F, 8.0F, accent(170));
      }

      Draw2D.round(this.ctx, vx, vy, vw, vh, 7.0F, this.control ? -351794932 : -687339252);
      LocalPlayer player = bot.getPlayer();
      FontFace font = medium(7.0F);
      if (player == null) {
         this.centered(font, "бот не в игре", vx + vw / 2.0F, vy + vh / 2.0F, textDim());
      } else if (cameraMode) {
         this.renderCamera(bot, vx, vy, vw, vh);
      } else {
         this.renderRadar(bot, player, vx, vy, vw, vh);
      }

      if (player != null) {
         this.renderOverlays(bot, vx, vy, vw, vh);
      }

      float by = vy + 4.0F;
      this.chip(vx + 4.0F, by, "Радар", !cameraMode, mouseX, mouseY, b -> cameraMode = false);
      this.chip(vx + 40.0F, by, "Камера", cameraMode, mouseX, mouseY, b -> cameraMode = true);
      if (player != null && bot.getCaptcha().isPresent()) {
         this.chip(vx + 82.0F, by, "Капча", false, mouseX, mouseY, b -> bot.getCaptcha().show());
      }

      this.chip(vx + vw - 70.0F, by, this.control ? "Управление вкл" : "Управление", this.control, mouseX, mouseY, b -> this.setControl(!this.control));
      if (this.control) {
         this.text(medium(5.5F), "WASD, пробел, Shift, Ctrl  -  ЛКМ/ПКМ  -  колесо: тянуть = поворот", vx + 5.0F, vy + vh - 7.0F, textDim());
      }
   }

   private void renderCamera(BotClient bot, float vx, float vy, float vw, float vh) {
      BotCameraRenderer camera = bot.getCamera();
      camera.demand();
      BotRenderTexture texture = camera.texture();
      if (texture == null) {
         this.centered(medium(7.0F), camera.getStatus(), vx + vw / 2.0F, vy + vh / 2.0F, textDim());
      } else {
         Draw2D.imageRegion(this.ctx, texture.view(), vx, vy, vw, vh, 7.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1, false);
         float cx = vx + vw / 2.0F;
         float cy = vy + vh / 2.0F;
         Draw2D.rect(this.ctx, cx - 3.5F, cy - 0.5F, 7.0F, 1.0F, -922746881);
         Draw2D.rect(this.ctx, cx - 0.5F, cy - 3.5F, 1.0F, 7.0F, -922746881);
         FontFace font = medium(5.5F);
         Draw2D.pushScissor(this.ctx, vx, vy, vw, vh);

         for (EntityLabel label : camera.labels()) {
            float lx = vx + label.x() * vw;
            float ly = vy + label.y() * vh;
            float lw = font.width(label.text()) + 6.0F;
            Draw2D.round(this.ctx, lx - lw / 2.0F, ly - 4.5F, lw, 9.0F, 3.0F, -1778384896);
            this.centered(font, label.text(), lx, ly, label.color());
         }

         Draw2D.popScissor(this.ctx);
         this.text(font, String.format(Locale.ROOT, "%.1f мс", camera.getRenderMillis()), vx + vw - 30.0F, vy + vh - 7.0F, -1761607681);
      }
   }

   private void renderRadar(BotClient bot, LocalPlayer player, float vx, float vy, float vw, float vh) {
      BotRadarTexture radar = bot.getRadar();
      radar.demand();
      BotRenderTexture texture = radar.texture();
      float scale = vw / 96.0F;
      double offsetX = (player.getX() - (radar.getCenterX() + 0.5)) * scale;
      double offsetZ = (player.getZ() - (radar.getCenterZ() + 0.5)) * scale;
      float cx = vx + vw / 2.0F;
      float cy = vy + vh / 2.0F;
      Draw2D.pushScissor(this.ctx, vx + 1.0F, vy + 1.0F, vw - 2.0F, vh - 2.0F);
      if (texture != null) {
         float size = 96.0F * scale;
         float tx = Math.round((float)(cx - size / 2.0F - offsetX));
         float ty = Math.round((float)(cy - size / 2.0F - offsetZ));
         Draw2D.imageRegion(this.ctx, texture.view(), tx, ty, size, size, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1, true);
      }

      AutoEndModule fE = bot.f0ref();
      if (fE.isEnabled()) {
         List<BlockPos> path = fE.getBotPath();
         if (path != null) {
            for (int i = Math.max(0, fE.getBotPathIndex()); i < path.size(); i++) {
               BlockPos node = path.get(i);
               float px = cx + (float)((node.getX() + 0.5 - player.getX()) * scale);
               float pz = cy + (float)((node.getZ() + 0.5 - player.getZ()) * scale);
               Draw2D.round(this.ctx, px - 1.25F, pz - 1.25F, 2.5F, 2.5F, 1.0F, accent(200));
            }
         }

         BlockPos target = fE.getBotTarget();
         if (target != null) {
            float px = cx + (float)((target.getX() + 0.5 - player.getX()) * scale);
            float pz = cy + (float)((target.getZ() + 0.5 - player.getZ()) * scale);
            Draw2D.round(this.ctx, px - 4.0F, pz - 4.0F, 8.0F, 8.0F, 3.5F, accent(230));
            Draw2D.round(this.ctx, px - 2.5F, pz - 2.5F, 5.0F, 5.0F, 2.0F, -435681012);
         }
      }

      AutoWarden fW = bot.f1ref();
      if (fW.isEnabled()) {
         List<BlockPos> pathx = fW.getBotPath();
         if (pathx != null) {
            for (int i = Math.max(0, fW.getBotPathIndex()); i < pathx.size(); i++) {
               BlockPos node = pathx.get(i);
               float px = cx + (float)((node.getX() + 0.5 - player.getX()) * scale);
               float pz = cy + (float)((node.getZ() + 0.5 - player.getZ()) * scale);
               Draw2D.round(this.ctx, px - 1.25F, pz - 1.25F, 2.5F, 2.5F, 1.0F, accent(200));
            }
         }

         BlockPos target = fW.getBotTarget();
         if (target != null) {
            float px = cx + (float)((target.getX() + 0.5 - player.getX()) * scale);
            float pz = cy + (float)((target.getZ() + 0.5 - player.getZ()) * scale);
            Draw2D.round(this.ctx, px - 4.0F, pz - 4.0F, 8.0F, 8.0F, 3.5F, -1526966);
            Draw2D.round(this.ctx, px - 2.5F, pz - 2.5F, 5.0F, 5.0F, 2.0F, -435681012);
         }
      }

      ClientLevel level = bot.getWorld();
      FontFace font = medium(5.5F);
      if (level != null) {
         for (Entity entity : level.entitiesForRendering()) {
            if (entity != player) {
               float px = cx + (float)((entity.getX() - player.getX()) * scale);
               float pz = cy + (float)((entity.getZ() - player.getZ()) * scale);
               if (!(px < vx) && !(px > vx + vw) && !(pz < vy) && !(pz > vy + vh)) {
                  if (entity instanceof RemotePlayer other) {
                     Draw2D.round(this.ctx, px - 2.5F, pz - 2.5F, 5.0F, 5.0F, 2.0F, -2073765);
                     this.text(font, other.getName().getString(), px + 4.0F, pz, -12080);
                  } else if (entity instanceof ItemEntity) {
                     Draw2D.round(this.ctx, px - 1.5F, pz - 1.5F, 3.0F, 3.0F, 1.2F, -10166);
                  } else if (entity instanceof Monster) {
                     Draw2D.round(this.ctx, px - 2.0F, pz - 2.0F, 4.0F, 4.0F, 1.5F, -30147);
                  }
               }
            }
         }
      }

      double yaw = Math.toRadians(player.getYRot());
      float dx = (float)(-Math.sin(yaw));
      float dz = (float)Math.cos(yaw);

      for (int i = 1; i <= 3; i++) {
         Draw2D.round(this.ctx, cx + dx * 3.2F * i - 1.0F, cy + dz * 3.2F * i - 1.0F, 2.0F, 2.0F, 0.9F, -1);
      }

      Draw2D.round(this.ctx, cx - 3.0F, cy - 3.0F, 6.0F, 6.0F, 2.5F, -1);
      Draw2D.round(this.ctx, cx - 1.75F, cy - 1.75F, 3.5F, 3.5F, 1.5F, accent());
      Draw2D.popScissor(this.ctx);
      BotRenderTexture map = radar.mapTexture();
      if (map != null) {
         float size = 64.0F;
         float mx = Math.round(vx + vw - size - 5.0F);
         float my = Math.round(vy + vh - size - 12.0F);
         Draw2D.round(this.ctx, mx - 2.0F, my - 2.0F, size + 4.0F, size + 4.0F, 3.0F, -939524096);
         Draw2D.imageRegion(this.ctx, map.view(), mx, my, size, size, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1, true);
      }
   }

   private void renderCaptcha(BotClient bot, float cx, float cy, float cw, float ch, int mouseX, int mouseY) {
      Draw2D.round(this.ctx, cx, cy, cw, ch, 7.0F, ThemeManager.card);
      CaptchaTracker captcha = bot.getCaptcha();
      FontFace bold = semibold(7.5F);
      FontFace font = medium(6.5F);
      this.text(bold, "Капча", cx + 7.0F, cy + 9.0F, -1526966);
      String info = captcha.getFilledTiles() < captcha.getTotalTiles()
         ? "карты грузятся " + captcha.getFilledTiles() + "/" + captcha.getTotalTiles()
         : (
            !captcha.getAutoCode().isEmpty()
               ? "сеть отправила " + captcha.getAutoCode() + " - если не приняли, введи сам"
               : (!captcha.getAutoState().isEmpty() ? captcha.getAutoState() : "введи цифры с картинки")
         );
      float infoX = cx + 7.0F + bold.width("Капча") + 6.0F;
      this.text(font, trim(font, info, cw - (infoX - cx) - 56.0F), infoX, cy + 9.0F, textDim());
      this.smallButton(cx + cw - 50.0F, cy + 3.0F, 44.0F, 12.0F, "скрыть", mouseX, mouseY, b -> captcha.dismiss());
      float fieldH = 16.0F;
      float top = cy + 18.0F;
      float bottom = cy + ch - fieldH - 9.0F;
      BotRenderTexture texture = captcha.texture();
      int imageW = Math.max(1, captcha.getWidth());
      int imageH = Math.max(1, captcha.getHeight());
      float scale = Math.min((cw - 10.0F) / imageW, (bottom - top) / imageH);
      float drawW = Math.max(1, Math.round(imageW * scale));
      float drawH = Math.max(1, Math.round(imageH * scale));
      float drawX = Math.round(cx + (cw - drawW) / 2.0F);
      float drawY = Math.round(top + (bottom - top - drawH) / 2.0F);
      Draw2D.round(this.ctx, drawX - 2.0F, drawY - 2.0F, drawW + 4.0F, drawH + 4.0F, 3.0F, -939524096);
      if (texture != null) {
         Draw2D.imageRegion(this.ctx, texture.view(), drawX, drawY, drawW, drawH, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1, false);
      }

      this.captchaExpand = texture != null && hovered(mouseX, mouseY, drawX, drawY, drawW, drawH);
      float fy = cy + ch - fieldH - 5.0F;
      this.captchaField.render(cx + 5.0F, fy, cw - 10.0F - 66.0F, fieldH, mouseX, mouseY);
      this.button(cx + cw - 5.0F - 62.0F, fy, 62.0F, fieldH, "Отправить", true, mouseX, mouseY, b -> this.submitCaptcha());
   }

   private void renderCaptchaExpand(CaptchaTracker captcha) {
      BotRenderTexture texture = captcha.texture();
      if (texture != null) {
         int imageW = Math.max(1, captcha.getWidth());
         int imageH = Math.max(1, captcha.getHeight());
         float maxW = Math.min(580.0F, this.width / this.scale - 10.0F);
         float maxH = Math.min(298.0F, this.height / this.scale - 10.0F);
         float scale = Math.min(maxW / imageW, maxH / imageH);
         float drawW = Math.round(imageW * scale);
         float drawH = Math.round(imageH * scale);
         float drawX = Math.round(this.x + (600.0F - drawW) / 2.0F);
         float drawY = Math.round(this.y + (318.0F - drawH) / 2.0F);
         Draw2D.round(this.ctx, drawX - 3.0F, drawY - 3.0F, drawW + 6.0F, drawH + 6.0F, 5.0F, -352321536);
         Draw2D.imageRegion(this.ctx, texture.view(), drawX, drawY, drawW, drawH, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1, false);
      }
   }

   private void submitCaptcha() {
      String code = this.captchaField.text.replaceAll("\\s+", "");
      if (selected != null && !code.isEmpty()) {
         selected.getCaptcha().answered(code);
         selected.sendChat(code);
         this.captchaField.setText("");
      }

      this.focused = null;
   }

   private void renderOverlays(BotClient bot, float vx, float vy, float vw, float vh) {
      float barY = vy + 22.0F;
      int shown = 0;

      for (LerpingBossEvent bar : bot.getBossBars().values()) {
         if (shown++ >= 2) {
            break;
         }

         float bw = 110.0F;
         float bx = vx + vw / 2.0F - bw / 2.0F;
         this.styledCentered(bar.getName(), vx + vw / 2.0F, barY, 6.5F, bw + 60.0F);
         Draw2D.round(this.ctx, bx, barY + 5.0F, bw, 3.0F, 1.5F, 855638015);
         Draw2D.round(this.ctx, bx, barY + 5.0F, Math.max(3.0F, bw * bar.getProgress()), 3.0F, 1.5F, -2039584);
         barY += 15.0F;
      }

      Component title = bot.getTitle();
      if (title != null) {
         this.styledCentered(title, vx + vw / 2.0F, vy + vh / 2.0F - 6.0F, 10.0F, vw - 10.0F);
      }

      Component subtitle = bot.getSubtitle();
      if (subtitle != null) {
         this.styledCentered(subtitle, vx + vw / 2.0F, vy + vh / 2.0F + 8.0F, 7.0F, vw - 10.0F);
      }

      Component actionBar = bot.getActionBar();
      if (actionBar != null) {
         this.styledCentered(actionBar, vx + vw / 2.0F, vy + vh - (this.control ? 18.0F : 9.0F), 6.5F, vw - 10.0F);
      }

      if (bot.getPlayer() != null && bot.getPlayer().isDeadOrDying()) {
         this.centered(semibold(7.0F), "бот погиб - возрождение...", vx + vw / 2.0F, vy + vh / 2.0F + 22.0F, -2073765);
      }

      if (bot.getScreen() != null && !(bot.getScreen() instanceof DeathScreen)) {
         String name = bot.getScreen().getClass().getSimpleName();
         this.text(medium(5.5F), "открыт экран: " + name, vx + 5.0F, vy + vh - 18.0F, -1526966);
      }
   }

   private void renderInventory(BotClient bot, float ix, float iy, float iw, float ih, int mouseX, int mouseY) {
      Draw2D.round(this.ctx, ix, iy, iw, ih, 7.0F, ThemeManager.card);
      LocalPlayer player = bot.getPlayer();
      if (player != null) {
         AbstractContainerMenu handler = player.inventoryMenu;
         float gridW = 180.0F;
         float gx = ix + (iw - gridW - 20.0F - 4.0F) / 2.0F + 20.0F + 4.0F;
         float gy = iy + 5.0F;

         for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
               this.slot(bot, handler, 9 + row * 9 + col, gx + col * 20.0F, gy + row * 20.0F, false, mouseX, mouseY);
            }
         }

         float hotbarY = gy + 60.0F + 4.0F;
         int selectedSlot = player.getInventory().getSelectedSlot();

         for (int col = 0; col < 9; col++) {
            this.slot(bot, handler, 36 + col, gx + col * 20.0F, hotbarY, col == selectedSlot, mouseX, mouseY);
         }

         float armorX = gx - 20.0F - 4.0F;

         for (int i = 0; i < 4; i++) {
            float sy = i < 3 ? gy + i * 20.0F : hotbarY;
            this.slot(bot, handler, 5 + i, armorX, sy, false, mouseX, mouseY);
         }
      }
   }

   private void renderContainer(BotClient bot, LocalPlayer player, float cx, float cy, float cw, float ch, int mouseX, int mouseY) {
      Draw2D.round(this.ctx, cx, cy, cw, ch, 7.0F, ThemeManager.card);
      AbstractContainerMenu handler = player.containerMenu;
      FontFace bold = semibold(7.5F);
      String title = bot.getOpenedScreenTitle() == null ? "контейнер" : bot.getOpenedScreenTitle();
      this.text(bold, trim(bold, title, cw - 60.0F), cx + 7.0F, cy + 9.0F, text());
      this.smallButton(cx + cw - 50.0F, cy + 3.0F, 44.0F, 12.0F, "закрыть", mouseX, mouseY, b -> bot.closeScreen());
      int total = handler.slots.size();
      int own = Math.min(36, total);
      int containerSlots = Math.max(0, total - own);
      int rows = (containerSlots + 8) / 9;
      float gridW = 180.0F;
      float gx = cx + (cw - gridW) / 2.0F;
      float gy = cy + 18.0F;
      int maxRows = (int)((ch - 18.0F - 80.0F - 16.0F) / 20.0F);

      for (int i = 0; i < containerSlots && i / 9 < Math.max(1, maxRows); i++) {
         this.slot(bot, handler, i, gx + i % 9 * 20.0F, gy + i / 9 * 20.0F, false, mouseX, mouseY);
      }

      float py = gy + Math.min(rows, Math.max(1, maxRows)) * 20.0F + 8.0F;

      for (int i = 0; i < own && containerSlots + i < total; i++) {
         int row = i / 9;
         float sy = row < 3 ? py + row * 20.0F : py + 60.0F + 4.0F;
         this.slot(bot, handler, containerSlots + i, gx + i % 9 * 20.0F, sy, false, mouseX, mouseY);
      }
   }

   private void slot(BotClient bot, AbstractContainerMenu handler, int index, float sx, float sy, boolean highlight, int mouseX, int mouseY) {
      if (index >= 0 && index < handler.slots.size()) {
         Slot slot = (Slot)handler.slots.get(index);
         boolean hover = hovered(mouseX, mouseY, sx, sy, 19.0F, 19.0F);
         if (highlight) {
            Draw2D.round(this.ctx, sx - 1.0F, sy - 1.0F, 21.0F, 21.0F, 5.0F, accent(200));
            Draw2D.round(this.ctx, sx, sy, 19.0F, 19.0F, 4.5F, Colors.withAlpha(ThemeManager.window, 220));
         }

         Draw2D.round(this.ctx, sx, sy, 19.0F, 19.0F, 4.5F, hover ? ThemeManager.fieldHover : ThemeManager.field);
         ItemStack stack = slot.getItem();
         if (!stack.isEmpty()) {
            int ix = Math.round(sx + 1.5F);
            int iy = Math.round(sy + 1.5F);
            this.ctx.renderItem(stack, ix, iy);
            this.ctx.renderItemDecorations(this.font, stack, ix, iy);
         }

         if (hover) {
            this.hoveredStack = stack;
            this.hoveredSlot = slot;
            this.hoveredHandler = handler;
         }

         int syncId = handler.containerId;
         this.zone(
            sx,
            sy,
            19.0F,
            19.0F,
            button -> {
               LocalPlayer owner = bot.getPlayer();
               if (owner != null) {
                  boolean shift = this.minecraft != null && this.minecraft.hasShiftDown();
                  if (handler == owner.inventoryMenu
                     && index >= 36
                     && index <= 44
                     && button == 0
                     && !shift
                     && owner.containerMenu == handler
                     && handler.getCarried().isEmpty()
                     && this.control) {
                     bot.selectSlot(index - 36);
                  } else {
                     ClickType action = shift ? ClickType.QUICK_MOVE : ClickType.PICKUP;
                     bot.clickSlot(syncId, index, button == 1 ? 1 : 0, action);
                  }
               }
            }
         );
      }
   }

   private void renderTabs(BotClient bot, float tx, float ty, float tw, float th, int mouseX, int mouseY) {
      float wide = 37.0F;
      float narrow = 33.0F;
      float gap = 2.0F;
      float tabW = (tw - wide * 3.0F - narrow - gap * 6.0F) / 3.0F;
      this.tabButton(tx, ty, tabW, "Чат", BotScreen.Tab.CHAT, mouseX, mouseY);
      float cursor = tx + (tabW + gap);
      this.tabButton(cursor, ty, wide, HiddenModuleNames.e(), BotScreen.Tab.TAB_E, mouseX, mouseY);
      cursor += wide + gap;
      this.tabButton(cursor, ty, wide, "Варден", BotScreen.Tab.TAB_W, mouseX, mouseY);
      cursor += wide + gap;
      this.tabButton(cursor, ty, narrow, "Шахта", BotScreen.Tab.TAB_M, mouseX, mouseY);
      cursor += narrow + gap;
      this.tabButton(cursor, ty, wide, "Обломки", BotScreen.Tab.TAB_D, mouseX, mouseY);
      if (bot.f3ref().isVip()) {
         this.vipBadge(cursor + wide - 1.0F, ty, 7.0F, FontRegistry.bold(4.5F));
      }

      cursor += wide + gap;
      this.tabButton(cursor, ty, tabW, "Бот", BotScreen.Tab.BOT, mouseX, mouseY);
      cursor += tabW + gap;
      this.tabButton(cursor, ty, tabW, "Все", BotScreen.Tab.ALL, mouseX, mouseY);
      float by = ty + 16.0F + 4.0F;
      float bh = th - 16.0F - 4.0F;
      Draw2D.round(this.ctx, tx, by, tw, bh, 7.0F, ThemeManager.card);
      switch (tab) {
         case CHAT:
            this.renderChat(bot, tx, by, tw, bh, mouseX, mouseY);
            break;
         case TAB_E:
            this.renderF0(bot, tx, by, tw, bh, mouseX, mouseY);
            break;
         case TAB_W:
            this.renderF1(bot, tx, by, tw, bh, mouseX, mouseY);
            break;
         case TAB_M:
            this.renderF2(bot, tx, by, tw, bh, mouseX, mouseY);
            break;
         case TAB_D:
            this.renderF3(bot, tx, by, tw, bh, mouseX, mouseY);
            break;
         case BOT:
            this.renderBotTab(bot, tx, by, tw, bh, mouseX, mouseY);
            break;
         case ALL:
            this.renderAll(tx, by, tw, bh, mouseX, mouseY);
      }
   }

   private void tabButton(float bx, float by, float bw, String label, BotScreen.Tab value, int mouseX, int mouseY) {
      boolean active = tab == value;
      boolean hover = hovered(mouseX, mouseY, bx, by, bw, 16.0F);
      Draw2D.round(this.ctx, bx, by, bw, 16.0F, 5.0F, active ? accent(215) : (hover ? ThemeManager.fieldHover : ThemeManager.field));
      this.centered(medium(7.0F), label, bx + bw / 2.0F, by + 8.0F, active ? ThemeManager.onAccent() : text());
      this.zone(bx, by, bw, 16.0F, b -> {
         this.commitSettingFields();
         tab = value;
      });
   }

   private void renderChat(BotClient bot, float cx, float cy, float cw, float ch, int mouseX, int mouseY) {
      float inputH = 16.0F;
      float logTop = cy + 4.0F;
      float logBottom = cy + ch - inputH - 8.0F;
      float logX = cx + 5.0F;
      float logW = cw - 10.0F;
      float lineH = 8.5F;
      if (this.chatCache == null || this.chatCache.bot != bot || this.chatCache.revision != bot.getChat().revision() || this.chatCache.width != logW) {
         this.chatCache = new BotScreen.ChatCache(bot, bot.getChat().revision(), logW, this.wrapChat(bot.getChat().lines(), logW));
      }

      List<List<BotScreen.Seg>> lines = this.chatCache.lines;
      float content = lines.size() * lineH;
      float visible = logBottom - logTop;
      this.chatScroll = Mth.clamp(this.chatScroll, 0.0F, Math.max(0.0F, content - visible));
      Draw2D.pushScissor(this.ctx, cx, logTop, cw, visible);
      float lineY = logBottom - lineH / 2.0F + this.chatScroll;

      for (int i = lines.size() - 1; i >= 0 && !(lineY < logTop - lineH); i--) {
         if (lineY <= logBottom + lineH) {
            this.drawSegments(lines.get(i), logX, lineY, 6.5F);
         }

         lineY -= lineH;
      }

      Draw2D.popScissor(this.ctx);
      this.chatField.render(cx + 4.0F, cy + ch - inputH - 4.0F, cw - 8.0F, inputH, mouseX, mouseY);
   }

   private void renderF0(BotClient bot, float ax, float ay, float aw, float ah, int mouseX, int mouseY) {
      AutoEndModule fE = bot.f0ref();
      FontFace font = medium(6.5F);
      float inner = ax + 6.0F;
      float innerW = aw - 12.0F;
      boolean running = bot.f0Run();
      boolean canRun = bot.getPlayer() != null;
      this.button(inner, ay + 6.0F, innerW, 18.0F, (running ? "Остановить " : "Запустить ") + HiddenModuleNames.e(), !running && canRun, mouseX, mouseY, b -> {
         this.commitSettingFields();
         bot.setF0(!running);
      });
      String state = running ? fE.getStateDescription() + "   ваз: " + fE.getBrokenVases() : (canRun ? "остановлен" : "бот не в игре");
      this.text(font, trim(font, state, innerW), inner, ay + 32.0F, running ? text() : textDim());
      String stats = "фарм "
         + duration(fE.getFarmMillis())
         + "   ваз "
         + fE.getTotalVases()
         + "   кистей "
         + fE.getTotalBrushes()
         + (fE.getTotalSand() > 0 ? "   песка " + fE.getTotalSand() : "");
      this.text(font, trim(font, stats, innerW), inner, ay + 43.0F, textDim());
      float rowY = ay + 52.0F;
      Setting[] settings = fE.botSettings();

      for (int i = 0; i < settings.length; i++) {
         Setting setting = settings[i];
         if (isVisible(setting)) {
            if (rowY + 18.0F > ay + ah - 4.0F) {
               break;
            }

            this.settingRow(fE::onBotSettingChanged, setting, i < F0_LABELS.length ? F0_LABELS[i] : setting.getName(), inner, rowY, innerW, mouseX, mouseY);
            rowY += 20.0F;
         }
      }

      this.lootButton(fE.lootList(), inner, rowY + 2.0F, innerW, mouseX, mouseY);
      FontFace tiny = medium(5.5F);
      this.text(tiny, trim(tiny, "берёт только отмеченное; список общий для всех ботов и твоего " + HiddenModuleNames.e(), innerW), inner, ay + ah - 7.0F, textDim());
   }

   private void lootButton(SetSetting list, float bx, float by, float bw, int mouseX, int mouseY) {
      this.button(bx, by, bw, 16.0F, "Список лута (" + list.size() + " из " + LootItemCatalog.entries().size() + ")", lootPicker, mouseX, mouseY, b -> {
         lootPicker = !lootPicker;
         this.pickerRow = 0;
      });
   }

   private void renderF1(BotClient bot, float ax, float ay, float aw, float ah, int mouseX, int mouseY) {
      AutoWarden fW = bot.f1ref();
      FontFace font = medium(6.5F);
      float inner = ax + 6.0F;
      float innerW = aw - 12.0F;
      boolean running = bot.f1Run();
      boolean canRun = bot.getPlayer() != null;
      this.button(inner, ay + 6.0F, innerW, 18.0F, (running ? "Остановить " : "Запустить ") + HiddenModuleNames.w(), !running && canRun, mouseX, mouseY, b -> {
         this.commitSettingFields();
         bot.setF1(!running);
      });
      String state = running
         ? (fW.queueNote().isEmpty() ? f1StateLabel(fW.getStateIndex()) : fW.queueNote()) + "   сундуков " + fW.getTripChests() + "/" + fW.getMaxChests()
         : (!canRun ? "бот не в игре" : (bot.f1Want() ? "запустится после входа" : "остановлен"));
      this.text(font, trim(font, state, innerW), inner, ay + 32.0F, running ? text() : textDim());
      String stats = "фарм "
         + duration(fW.getFarmMillis())
         + "   сундуков "
         + fW.getTotalChests()
         + "   заходов "
         + fW.getTotalTrips()
         + "   лут "
         + fW.getCurrentLootAnarchy();
      this.text(font, trim(font, stats, innerW), inner, ay + 43.0F, textDim());
      float rowY = ay + 52.0F;
      Setting[] settings = fW.botSettings();

      for (int i = 0; i < settings.length; i++) {
         Setting setting = settings[i];
         if (isVisible(setting)) {
            if (rowY + 18.0F > ay + ah - 4.0F) {
               break;
            }

            this.settingRow(fW::onBotSettingChanged, setting, i < F1_LABELS.length ? F1_LABELS[i] : setting.getName(), inner, rowY, innerW, mouseX, mouseY);
            rowY += 20.0F;
         }
      }

      if (rowY + 18.0F <= ay + ah - 10.0F) {
         this.lootButton(fW.lootList(), inner, rowY + 2.0F, innerW, mouseX, mouseY);
      }

      FontFace tiny = medium(5.5F);
      this.text(tiny, trim(tiny, "берёт только отмеченное; список общий для всех ботов и твоего " + HiddenModuleNames.w(), innerW), inner, ay + ah - 7.0F, textDim());
   }

   private void renderF2(BotClient bot, float ax, float ay, float aw, float ah, int mouseX, int mouseY) {
      AutoMine fM = bot.f2ref();
      FontFace font = medium(6.5F);
      float inner = ax + 6.0F;
      float innerW = aw - 12.0F;
      boolean running = bot.f2Run();
      boolean canRun = bot.getPlayer() != null;
      this.button(inner, ay + 6.0F, innerW, 18.0F, (running ? "Остановить " : "Запустить ") + HiddenModuleNames.m(), !running && canRun, mouseX, mouseY, b -> {
         this.commitSettingFields();
         bot.setF2(!running);
      });
      String state = running ? mineStatus(bot) : (!canRun ? "бот не в игре" : (bot.f2Want() ? "запустится после входа" : "остановлен"));
      this.text(font, trim(font, state, innerW), inner, ay + 32.0F, running ? text() : textDim());
      String note = fM.lastNote() != null && !fM.lastNote().isEmpty() ? fM.lastNote() : "";
      String stats = "накопано " + fM.mined() + (note.isEmpty() ? "" : "   " + note);
      this.text(font, trim(font, stats, innerW), inner, ay + 43.0F, textDim());
      float rowY = ay + 52.0F;
      Setting[] settings = fM.botSettings();
      int shown = 0;

      for (Setting setting : settings) {
         if (isVisible(setting) && shown++ >= this.mineScroll) {
            if (rowY + 18.0F > ay + ah - 12.0F) {
               break;
            }

            this.settingRow(() -> {}, setting, Localization.t(setting.getName()), inner, rowY, innerW, mouseX, mouseY);
            rowY += 20.0F;
         }
      }

      FontFace tiny = medium(5.5F);
      this.text(tiny, trim(tiny, "колесо - листать; руды, мусор и остальное - как у твоего " + HiddenModuleNames.m(), innerW), inner, ay + ah - 7.0F, textDim());
   }

   private void renderF3(BotClient bot, float ax, float ay, float aw, float ah, int mouseX, int mouseY) {
      AncientFarmerModule farm = bot.f3ref();
      FontFace font = medium(6.5F);
      float inner = ax + 6.0F;
      float innerW = aw - 12.0F;
      if (farm.isVip()) {
         float cx = ax + aw / 2.0F;
         float cy = ay + ah / 2.0F;
         float pulse = 0.5F + 0.5F * (float)Math.sin(System.nanoTime() / 4.5E8);
         Draw2D.shadow(this.ctx, cx - 11.0F, cy - 37.0F, 22.0F, 22.0F, 11.0F, 6.0F, accent((int)(50.0F + 60.0F * pulse)));
         Draw2D.round(this.ctx, cx - 11.0F, cy - 37.0F, 22.0F, 22.0F, 11.0F, ThemeManager.field);
         IconRenderer.draw(this.ctx, Icons.CROWN, cx, cy - 26.0F, 12.0F, accent());
         FontFace vipFont = FontRegistry.bold(6.0F);
         this.vipBadge(cx + (vipFont.width("VIP") + 11.0F) / 2.0F, cy - 6.0F, 11.0F, vipFont);
         FontFace bold = semibold(7.5F);
         this.centered(bold, trim(bold, "Фарм обломков доступен только с VIP", innerW), cx, cy + 9.0F, text());
         this.centered(font, trim(font, "запуск на ботах закрыт", innerW), cx, cy + 20.0F, textDim());
      } else {
         boolean running = bot.f3Run();
         boolean canRun = bot.getPlayer() != null;
         this.button(inner, ay + 6.0F, innerW, 18.0F, (running ? "Остановить" : "Запустить") + " фарм обломков", !running && canRun, mouseX, mouseY, b -> {
            this.commitSettingFields();
            bot.setF3(!running);
         });
         String state = running ? farm.status() : (!canRun ? "бот не в игре" : (bot.f3Want() ? "запустится после входа" : "остановлен"));
         this.text(font, trim(font, state, innerW), inner, ay + 32.0F, running ? text() : textDim());
         String note = farm.lastNote() == null ? "" : farm.lastNote();
         String stats = "добыто " + farm.mined() + "  ·  взрывов " + farm.blasts() + (note.isEmpty() ? "" : "   " + note);
         this.text(font, trim(font, stats, innerW), inner, ay + 43.0F, textDim());
         float rowY = ay + 52.0F;
         int shown = 0;

         for (Setting setting : farm.botSettings()) {
            if (isVisible(setting) && shown++ >= this.mineScroll) {
               if (rowY + 18.0F > ay + ah - 12.0F) {
                  break;
               }

               this.settingRow(() -> {}, setting, Localization.t(setting.getName()), inner, rowY, innerW, mouseX, mouseY);
               rowY += 20.0F;
            }
         }

         FontFace tiny = medium(5.5F);
         this.text(tiny, trim(tiny, "колесо - листать; сундуки на складе: таблички «Сброс» и «Ресурсы»", innerW), inner, ay + ah - 7.0F, textDim());
      }
   }

   private static String mineStatus(BotClient bot) {
      String status = bot.f2ref().status();
      return status == null ? "" : status;
   }

   static String f1StateLabel(int index) {
      return index >= 0 && index < F1_STATES.length ? F1_STATES[index] : "";
   }

   private static boolean isVisible(Setting setting) {
      BooleanSupplier condition = setting.visibleCondition();
      return condition == null || condition.getAsBoolean();
   }

   private void settingRow(Runnable changed, Setting setting, String label, float rx, float ry, float rw, int mouseX, int mouseY) {
      FontFace font = medium(7.0F);
      float cy = ry + 8.0F;
      if (setting instanceof BoolSetting bool) {
         this.text(font, trim(font, label, rw - 30.0F), rx, cy, textDim());
         this.toggle(rx + rw - 20.0F, cy - 5.5F, bool.get(), mouseX, mouseY, b -> {
            bool.set(!bool.get());
            changed.run();
         });
      } else if (setting instanceof NumberSetting number) {
         String value = number.display();
         FontFace valueFont = semibold(6.5F);
         float boxW = Math.max(44.0F, valueFont.width(value) + 30.0F);
         this.text(font, trim(font, label, rw - boxW - 6.0F), rx, cy, textDim());
         float sx = rx + rw - boxW;
         Draw2D.round(this.ctx, sx, cy - 7.0F, boxW, 14.0F, 4.5F, ThemeManager.field);
         FontFace sign = medium(8.0F);
         this.centered(sign, "-", sx + 6.5F, cy, textDim());
         this.centered(sign, "+", sx + boxW - 6.5F, cy, textDim());
         this.centered(valueFont, value, sx + boxW / 2.0F, cy, text());
         this.zone(sx, cy - 7.0F, 13.0F, 14.0F, b -> {
            number.set(number.get() - number.getStep());
            changed.run();
         });
         this.zone(sx + boxW - 13.0F, cy - 7.0F, 13.0F, 14.0F, b -> {
            number.set(number.get() + number.getStep());
            changed.run();
         });
      } else if (setting instanceof StringSetting textSetting) {
         float labelW = Math.min(62.0F, font.width(label) + 4.0F);
         this.text(font, trim(font, label, labelW), rx, cy, textDim());
         BotScreen.Field field = this.settingFields.computeIfAbsent(textSetting, s -> {
            BotScreen.Field created = new BotScreen.Field(64, "");
            created.setText(s.get());
            created.onCommit = valuex -> {
               s.set(valuex.trim());
               changed.run();
            };
            return created;
         });
         if (field != this.focused && !field.text.equals(textSetting.get())) {
            field.setText(textSetting.get());
         }

         field.render(rx + labelW + 4.0F, ry, rw - labelW - 4.0F, 16.0F, mouseX, mouseY);
      } else if (setting instanceof EnumSetting mode) {
         this.text(font, trim(font, label, rw - 70.0F), rx, cy, textDim());
         String value = mode.get() == null ? "-" : Localization.value(mode.get());
         float bw = Math.max(40.0F, medium(6.5F).width(value) + 14.0F);
         this.smallButton(rx + rw - bw, cy - 7.0F, bw, 14.0F, value, mouseX, mouseY, b -> {
            if (!mode.getModes().isEmpty()) {
               mode.cycle();
               changed.run();
            }
         });
      }
   }

   private static SetSetting openPicker(BotClient bot) {
      if (lootPicker && bot != null) {
         return tab == BotScreen.Tab.TAB_E ? bot.f0ref().lootList() : (tab == BotScreen.Tab.TAB_W ? bot.f1ref().lootList() : null);
      } else {
         return null;
      }
   }

   private void renderPicker(SetSetting pick, float px, float py, float pw, float ph, int mouseX, int mouseY) {
      Draw2D.round(this.ctx, px, py, pw, ph, 7.0F, ThemeManager.card);
      FontFace bold = semibold(7.5F);
      FontFace font = medium(6.5F);
      this.text(bold, tab == BotScreen.Tab.TAB_W ? "Что лутать: " + HiddenModuleNames.w() : "Что лутать: " + HiddenModuleNames.e(), px + 7.0F, py + 9.0F, text());
      this.smallButton(px + pw - 50.0F, py + 3.0F, 44.0F, 12.0F, "готово", mouseX, mouseY, b -> {
         lootPicker = false;
         ConfigManager.autoSaveLater();
      });
      List<LootEntry> entries = LootItemCatalog.entries();
      int cols = 10;
      float gx = px + (pw - cols * 20.0F) / 2.0F;
      float gy = py + 19.0F;
      float footer = 34.0F;
      int visibleRows = Math.max(1, (int)((ph - 19.0F - footer) / 20.0F));
      int rows = (entries.size() + cols - 1) / cols;
      this.pickerRow = Mth.clamp(this.pickerRow, 0, Math.max(0, rows - visibleRows));
      int first = this.pickerRow * cols;
      int last = Math.min(entries.size(), (this.pickerRow + visibleRows) * cols);

      for (int i = first; i < last; i++) {
         LootEntry entry = entries.get(i);
         int local = i - first;
         float sx = gx + local % cols * 20.0F;
         float sy = gy + local / cols * 20.0F;
         boolean chosen = pick.contains(entry.id);
         boolean hover = hovered(mouseX, mouseY, sx, sy, 19.0F, 19.0F);
         if (chosen) {
            Draw2D.round(this.ctx, sx - 1.0F, sy - 1.0F, 21.0F, 21.0F, 5.0F, accent(230));
            Draw2D.round(this.ctx, sx, sy, 19.0F, 19.0F, 4.5F, Colors.withAlpha(ThemeManager.window, 220));
         }

         int fill = hover ? ThemeManager.fieldHover : (chosen ? Colors.lerp(ThemeManager.field, ThemeManager.accent(), 0.28F) : Colors.shade(ThemeManager.field, 0.6F));
         Draw2D.round(this.ctx, sx, sy, 19.0F, 19.0F, 4.5F, fill);
         ItemStack icon = entry.icon();
         this.ctx.renderItem(icon, Math.round(sx + 1.5F), Math.round(sy + 1.5F));
         if (chosen) {
            Draw2D.round(this.ctx, sx + 20.0F - 8.0F, sy + 1.5F, 5.5F, 5.5F, 2.75F, accent());
         }

         if (hover) {
            this.hoveredStack = icon;
         }

         this.zone(sx, sy, 19.0F, 19.0F, b -> pick.toggle(entry.id));
      }

      FontFace tiny = medium(5.5F);
      if (rows > visibleRows) {
         String pages = this.pickerRow + 1 + "-" + Math.min(rows, this.pickerRow + visibleRows) + " из " + rows + " рядов, колесо";
         this.text(tiny, pages, px + 7.0F, py + ph - footer + 2.0F, textDim());
      }

      float fy = py + ph - 20.0F;
      this.text(font, "отмечено " + pick.size() + " из " + entries.size(), px + 7.0F, fy + 8.0F, textDim());
      float bw = 38.0F;
      float bx = px + pw - 6.0F - bw * 3.0F - 4.0F;
      this.smallButton(bx, fy + 1.0F, bw, 14.0F, "все", mouseX, mouseY, b -> {
         List<String> all = new ArrayList<>();

         for (LootEntry e : entries) {
            all.add(e.id);
         }

         pick.set(all);
      });
      this.smallButton(bx + bw + 2.0F, fy + 1.0F, bw, 14.0F, "снять", mouseX, mouseY, b -> pick.clear());
      this.smallButton(bx + bw * 2.0F + 4.0F, fy + 1.0F, bw, 14.0F, "сброс", mouseX, mouseY, b -> pick.reset());
   }

   private void renderBotTab(BotClient bot, float bx, float by, float bw, float bh, int mouseX, int mouseY) {
      FontFace font = medium(7.0F);
      float inner = bx + 6.0F;
      float innerW = bw - 12.0F;
      float rowY = by + 6.0F;
      this.text(font, "Автопереподключение", inner, rowY + 8.0F, textDim());
      this.toggle(inner + innerW - 20.0F, rowY + 2.5F, bot.isAutoReconnect(), mouseX, mouseY, b -> bot.setAutoReconnect(!bot.isAutoReconnect()));
      rowY += 20.0F;
      this.text(font, bot.hasLoginCommand() ? "/login запомнен, сохранён" : "/login не запомнен", inner, rowY + 8.0F, textDim());
      if (bot.hasLoginCommand()) {
         this.smallButton(inner + innerW - 44.0F, rowY + 1.0F, 44.0F, 14.0F, "забыть", mouseX, mouseY, b -> bot.forgetLogin());
      }

      rowY += 20.0F;
      this.text(font, "Прогрузка чанков", inner, rowY + 8.0F, textDim());
      float sx = inner + innerW - 44.0F;
      Draw2D.round(this.ctx, sx, rowY + 1.0F, 44.0F, 14.0F, 4.5F, ThemeManager.field);
      FontFace sign = medium(8.0F);
      this.centered(sign, "-", sx + 6.5F, rowY + 8.0F, textDim());
      this.centered(sign, "+", sx + 37.5F, rowY + 8.0F, textDim());
      this.centered(semibold(6.5F), String.valueOf(BotManager.get().getViewDistance()), sx + 22.0F, rowY + 8.0F, text());
      this.zone(sx, rowY + 1.0F, 13.0F, 14.0F, b -> this.changeViewDistance(-1));
      this.zone(sx + 31.0F, rowY + 1.0F, 13.0F, 14.0F, b -> this.changeViewDistance(1));
      rowY += 20.0F;
      this.text(font, "Адрес", inner, rowY + 8.0F, textDim());
      this.botAddressField.render(inner + 32.0F, rowY, innerW - 32.0F, 16.0F, mouseX, mouseY);
      rowY += 24.0F;
      boolean connected = bot.getStatus() != BotConnectionState.OFFLINE && bot.getStatus() != BotConnectionState.FAILED;
      float half = (innerW - 4.0F) / 2.0F;
      this.button(inner, rowY, half, 16.0F, connected ? "Отключить" : "Подключить", false, mouseX, mouseY, b -> {
         this.commitSettingFields();
         if (connected) {
            bot.disconnect();
         } else {
            bot.connect();
         }
      });
      this.button(inner + half + 4.0F, rowY, half, 16.0F, "Переподключить", false, mouseX, mouseY, b -> {
         this.commitSettingFields();
         bot.disconnect();
         bot.connect();
      });
      rowY += 20.0F;
      this.button(inner, rowY, half, 16.0F, "Возродить", false, mouseX, mouseY, b -> bot.respawn());
      this.button(inner + half + 4.0F, rowY, half, 16.0F, "Закрыть экран", false, mouseX, mouseY, b -> bot.closeScreen());
      rowY += 20.0F;
      this.button(inner, rowY, innerW, 16.0F, "Удалить бота", false, mouseX, mouseY, b -> {
         BotManager.get().remove(bot);
         selected = BotManager.get().getBots().isEmpty() ? null : BotManager.get().getBots().get(0);
         this.syncBotFields();
      });
      rowY += 26.0F;
      FontFace small = medium(6.5F);
      String stats = String.format(
         Locale.ROOT, "тик %.2f мс   очередь %d   пинг %s", bot.getTickMillis(), bot.getPendingPackets(), bot.getPing() < 0 ? "-" : bot.getPing() + " мс"
      );
      this.text(small, trim(small, stats, innerW), inner, rowY, textDim());
      this.text(small, trim(small, "статус: " + bot.getStatusText(), innerW), inner, rowY + 10.0F, textDim());
   }

   private void renderAll(float ax, float ay, float aw, float ah, int mouseX, int mouseY) {
      FontFace font = medium(6.5F);
      FontFace bold = semibold(6.5F);
      FontFace title = semibold(7.5F);
      float inner = ax + 6.0F;
      float innerW = aw - 12.0F;
      List<BotClient> bots = BotManager.get().getBots();
      long farm = 0L;
      int vases = 0;
      int brushes = 0;
      int chests = 0;
      int online = 0;
      int running = 0;

      for (BotClient bot : bots) {
         AutoEndModule fE = bot.f0ref();
         AutoWarden fW = bot.f1ref();
         farm += fE.getFarmMillis() + fW.getFarmMillis();
         vases += fE.getTotalVases();
         brushes += fE.getTotalBrushes();
         chests += fW.getTotalChests();
         if (bot.getStatus() == BotConnectionState.ONLINE) {
            online++;
         }

         if (bot.isActive()) {
            running++;
         }
      }

      float rowY = ay + 6.0F;
      this.text(title, "Все боты", inner, rowY + 5.0F, text());
      this.text(font, "фармят " + running + " из " + online, inner + title.width("Все боты") + 6.0F, rowY + 5.0F, textDim());
      this.smallButton(inner + innerW - 34.0F, rowY - 1.0F, 34.0F, 12.0F, "сброс", mouseX, mouseY, b -> BotManager.get().resetFarmStats());
      if (online < bots.size()) {
         this.smallButton(inner + innerW - 34.0F - 4.0F - 52.0F, rowY - 1.0F, 52.0F, 12.0F, "войти всем", mouseX, mouseY, b -> {
            int count = BotManager.get().connectAll();
            this.notice(count == 0 ? "все уже в игре или заходят" : "по очереди заходят: " + count);
         });
      }

      rowY += 16.0F;
      float half = (innerW - 4.0F) / 2.0F;
      this.statRow("Время фарма", duration(farm), inner, rowY, half);
      this.statRow("Сундуков", String.valueOf(chests), inner + half + 4.0F, rowY, half);
      rowY += 11.0F;
      this.statRow("Ваз", String.valueOf(vases), inner, rowY, half);
      this.statRow("Кистей", String.valueOf(brushes), inner + half + 4.0F, rowY, half);
      rowY += 13.0F;
      float third = (innerW - 8.0F) / 3.0F;
      this.button(inner, rowY, third, 16.0F, HiddenModuleNames.e() + " всем", true, mouseX, mouseY, b -> {
         this.commitSettingFields();
         this.notice("запуск у " + BotManager.get().setF0All(true) + " ботов, по очереди");
      });
      this.button(inner + third + 4.0F, rowY, third, 16.0F, "Варден всем", true, mouseX, mouseY, b -> {
         this.commitSettingFields();
         this.notice(HiddenModuleNames.w() + " у " + BotManager.get().setF1All(true) + " ботов, анархии лута вразнобой");
      });
      this.button(inner + third * 2.0F + 8.0F, rowY, third, 16.0F, "Шахта всем", true, mouseX, mouseY, b -> {
         this.commitSettingFields();
         this.notice(HiddenModuleNames.m() + " у " + BotManager.get().setF2All(true) + " ботов, по очереди");
      });
      rowY += 19.0F;
      float half2 = (innerW - 4.0F) / 2.0F;
      AncientFarmerModule farmer = AncientFarmerModule.get();
      boolean farmerVip = farmer == null || farmer.isVip();
      this.button(inner, rowY, half2, 16.0F, "Обломки всем", !farmerVip, mouseX, mouseY, b -> {
         this.commitSettingFields();
         this.notice(farmerVip ? "фарм обломков доступен только с VIP" : "фарм обломков у " + BotManager.get().setF3All(true) + " ботов, по очереди");
      });
      if (farmerVip) {
         this.vipBadge(inner + half2 - 1.0F, rowY, 7.0F, FontRegistry.bold(4.5F));
      }

      this.button(
         inner + half2 + 4.0F, rowY, half2, 16.0F, "Стоп всем", false, mouseX, mouseY, b -> this.notice("остановка у " + BotManager.get().stopAll() + " ботов")
      );
      rowY += 22.0F;
      float fieldY = ay + ah - 20.0F;
      float listBottom = fieldY - 12.0F;
      long since = BotManager.get().getLastBroadcast();
      boolean replies = since > 0L && System.currentTimeMillis() - since < 30000L;
      int shown = 0;

      for (BotClient bot : bots) {
         if (rowY + 10.0F > listBottom) {
            this.text(font, "и ещё " + (bots.size() - shown), inner, rowY + 4.0F, textDim());
            break;
         }

         float cy = rowY + 5.0F;
         Draw2D.round(this.ctx, inner, cy - 2.5F, 5.0F, 5.0F, 2.0F, statusColor(bot.getStatus()));
         String name = trim(bold, bot.getName(), innerW * 0.45F);
         this.text(bold, name, inner + 8.0F, cy, text());
         float restX = inner + 8.0F + bold.width(name) + 6.0F;
         float restW = inner + innerW - restX;
         boolean target = replies && BotManager.get().wasBroadcastTarget(bot);
         if (bot.getStatus() == BotConnectionState.ONLINE && bot.getCaptcha().isPresent()) {
            this.text(font, "капча", restX, cy, -1526966);
         } else if (target && bot.getLastSent() < since) {
            this.text(font, "в очереди", restX, cy, textDim());
         } else if (target) {
            Component reply = bot.replyToLastSent();
            if (reply != null) {
               this.styled(reply, restX, cy, 6.0F, restW);
            } else {
               this.text(font, "отправлено", restX, cy, textDim());
            }
         } else if (bot.f2Run()) {
            String line = "шахта  ·  " + bot.f2ref().mined() + "  ·  " + mineStatus(bot);
            this.text(font, trim(font, line, restW), restX, cy, textDim());
         } else if (bot.f3Run()) {
            String line = "обломки  ·  " + bot.f3ref().mined() + "  ·  " + bot.f3ref().status();
            this.text(font, trim(font, line, restW), restX, cy, textDim());
         } else if (!bot.f1Run() && bot.f1ref().getTotalChests() <= 0) {
            AutoEndModule fEx = bot.f0ref();
            String line = duration(fEx.getFarmMillis())
               + "  ·  "
               + fEx.getTotalVases()
               + " ваз"
               + (fEx.getTotalBrushes() > 0 ? "  ·  " + fEx.getTotalBrushes() + " кист." : "");
            this.text(font, trim(font, line, restW), restX, cy, textDim());
         } else {
            AutoWarden fWx = bot.f1ref();
            String line = fWx.getCurrentLootAnarchy()
               + "  ·  "
               + duration(fWx.getFarmMillis())
               + "  ·  "
               + fWx.getTotalChests()
               + " сунд."
               + (fWx.isEnabled() ? "  ·  " + f1StateLabel(fWx.getStateIndex()) : "");
            this.text(font, trim(font, line, restW), restX, cy, textDim());
         }

         this.zone(inner, rowY, innerW, 10.0F, b -> {
            selected = bot;
            this.chatScroll = 0.0F;
            this.syncBotFields();
         });
         rowY += 11.0F;
         shown++;
      }

      boolean fresh = this.allNotice != null && System.currentTimeMillis() - this.allNoticeTime < 5000L;
      String hint = fresh ? this.allNotice : "Enter - всем в игре, по очереди";
      FontFace tiny = medium(5.5F);
      this.text(tiny, trim(tiny, hint, innerW), inner, fieldY - 6.0F, fresh ? text() : textDim());
      this.broadcastField.render(ax + 4.0F, fieldY, aw - 8.0F, 16.0F, mouseX, mouseY);
   }

   private void statRow(String label, String value, float rx, float ry, float rw) {
      FontFace font = medium(6.5F);
      FontFace bold = semibold(6.5F);
      float cy = ry + 5.0F;
      this.text(font, label, rx, cy, textDim());
      this.text(bold, value, rx + rw - bold.width(value), cy, text());
   }

   private void notice(String message) {
      this.allNotice = message;
      this.allNoticeTime = System.currentTimeMillis();
   }

   private void broadcast() {
      String message = this.broadcastField.text.trim();
      if (!message.isEmpty()) {
         int count = BotManager.get().broadcast(message);
         this.notice(count == 0 ? "никого нет в игре" : "\"" + message + "\" - " + count + " " + bots(count) + ", по очереди");
         this.remember(message);
         this.broadcastField.setText("");
         this.historyIndex = -1;
      }
   }

   private static String bots(int count) {
      int mod10 = count % 10;
      int mod100 = count % 100;
      return mod10 == 1 && mod100 != 11 ? "боту" : "ботам";
   }

   private static String duration(long millis) {
      long seconds = Math.max(0L, millis / 1000L);
      long hours = seconds / 3600L;
      long minutes = seconds / 60L % 60L;
      if (hours > 0L) {
         return hours + " ч " + minutes + " мин";
      } else {
         return minutes > 0L ? minutes + " мин " + seconds % 60L + " с" : seconds + " с";
      }
   }

   private void changeViewDistance(int delta) {
      BotManager.get().setViewDistance(BotManager.get().getViewDistance() + delta);

      for (BotClient bot : BotManager.get().getBots()) {
         bot.syncOptionsLive();
      }
   }

   private void button(float bx, float by, float bw, float bh, String label, boolean primary, int mouseX, int mouseY, IntConsumer action) {
      boolean hover = hovered(mouseX, mouseY, bx, by, bw, bh);
      FontFace font = medium(7.0F);
      if (primary) {
         Draw2D.round(this.ctx, bx, by, bw, bh, 5.0F, accent(hover ? 255 : 220));
         this.centered(font, label, bx + bw / 2.0F, by + bh / 2.0F, ThemeManager.onAccent());
      } else {
         Draw2D.round(this.ctx, bx, by, bw, bh, 5.0F, hover ? ThemeManager.cardHover : ThemeManager.field);
         this.centered(font, label, bx + bw / 2.0F, by + bh / 2.0F, text());
      }

      this.zone(bx, by, bw, bh, action);
   }

   private void vipBadge(float right, float top, float height, FontFace font) {
      float bw = font.width("VIP") + height;
      float bx = right - bw;
      float by = top - height / 2.0F;
      float r = height / 2.0F;
      Draw2D.shadow(this.ctx, bx, by, bw, height, r, 2.5F, accent(110));
      Draw2D.gradientH(this.ctx, bx, by, bw, height, r, ThemeManager.accent(), ThemeManager.accent2());
      this.centered(font, "VIP", bx + bw / 2.0F, by + height / 2.0F, ThemeManager.onAccent());
   }

   private void smallButton(float bx, float by, float bw, float bh, String label, int mouseX, int mouseY, IntConsumer action) {
      boolean hover = hovered(mouseX, mouseY, bx, by, bw, bh);
      Draw2D.round(this.ctx, bx, by, bw, bh, 4.0F, hover ? ThemeManager.fieldHover : ThemeManager.field);
      this.centered(medium(6.5F), label, bx + bw / 2.0F, by + bh / 2.0F, text());
      this.zone(bx, by, bw, bh, action);
   }

   private void chip(float bx, float by, String label, boolean active, int mouseX, int mouseY, IntConsumer action) {
      FontFace font = medium(6.0F);
      float bw = font.width(label) + 10.0F;
      boolean hover = hovered(mouseX, mouseY, bx, by, bw, 12.0F);
      Draw2D.round(this.ctx, bx, by, bw, 12.0F, 4.0F, active ? accent(220) : (hover ? 687865855 : 385875967));
      this.centered(font, label, bx + bw / 2.0F, by + 6.0F, active ? ThemeManager.onAccent() : -1644306);
      this.zone(bx, by, bw, 12.0F, action);
   }

   private void toggle(float tx, float ty, boolean value, int mouseX, int mouseY, IntConsumer action) {
      boolean hover = hovered(mouseX, mouseY, tx - 4.0F, ty - 3.0F, 28.0F, 17.0F);
      int track = value ? accent(245) : (hover ? ThemeManager.fieldHover : ThemeManager.track);
      int knob = value ? ThemeManager.onAccent() : ThemeManager.knob;
      Draw2D.round(this.ctx, tx, ty, 20.0F, 11.0F, 4.625F, track);
      Draw2D.round(this.ctx, tx + 1.5F + (value ? 9.0F : 0.0F), ty + 1.5F, 8.0F, 8.0F, 3.125F, knob);
      this.zone(tx - 4.0F, ty - 3.0F, 28.0F, 17.0F, action);
   }

   private void zone(float zx, float zy, float zw, float zh, IntConsumer action) {
      this.zones.add(new BotScreen.Zone(zx, zy, zw, zh, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, action));
   }

   private void zoneClip(float zx, float zy, float zw, float zh, float clipTop, float clipBottom, IntConsumer action) {
      this.zones.add(new BotScreen.Zone(zx, zy, zw, zh, clipTop, clipBottom, action));
   }

   private void setControl(boolean on) {
      this.control = on;
      this.keyForward = this.keyBack = this.keyLeft = this.keyRight = this.keyJump = this.keySneak = this.keySprint = false;
      this.mouseAttack = this.mouseUse = false;
      this.rotating = false;

      for (BotClient bot : BotManager.get().getBots()) {
         bot.getControl().setActive(on && bot == selected);
      }
   }

   private void syncBotFields() {
      this.settingFields.clear();
      this.botAddressField.setText(selected == null ? "" : selected.getAddress());
      this.botAddressField.onCommit = value -> {
         if (selected != null && !value.isBlank()) {
            selected.setAddress(value.trim());
         }
      };
      this.chatField.onCommit = null;
      this.chatCache = null;
      if (this.control) {
         this.setControl(true);
      }
   }

   private void commitSettingFields() {
      if (this.focused != null) {
         this.focused.commit();
      }
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mouseX = click.x() / this.scale;
      double mouseY = click.y() / this.scale;
      int button = click.button();
      BotScreen.Field previous = this.focused;
      this.focused = null;

      for (BotScreen.Field field : this.allFields()) {
         if (field.visible && hovered(mouseX, mouseY, field.x, field.y, field.w, field.h)) {
            this.focused = field;
            field.cursor = field.text.length();
            break;
         }
      }

      if (previous != null && previous != this.focused) {
         previous.commit();
      }

      if (this.focused != null) {
         return true;
      } else if (this.control && this.viewShown && selected != null && hovered(mouseX, mouseY, this.viewX, this.viewY + 16.0F, this.viewW, this.viewH - 16.0F)) {
         if (button == 0) {
            this.mouseAttack = true;
         } else if (button == 1) {
            this.mouseUse = true;
         } else if (button == 2) {
            this.rotating = true;
         }

         selected.getControl().setMouse(this.mouseAttack, this.mouseUse);
         return true;
      } else {
         for (int i = this.zones.size() - 1; i >= 0; i--) {
            BotScreen.Zone zone = this.zones.get(i);
            if (zone.contains(mouseX, mouseY)) {
               zone.action.accept(button);
               return true;
            }
         }

         if (hovered(mouseX, mouseY, this.x, this.y, 600.0F, 20.0F)) {
            this.dragging = true;
            this.dragX = mouseX - posX;
            this.dragY = mouseY - posY;
            return true;
         } else {
            return hovered(mouseX, mouseY, this.x, this.y, 600.0F, 318.0F) || super.mouseClicked(click, doubled);
         }
      }
   }

   public boolean mouseReleased(MouseButtonEvent click) {
      int button = click.button();
      this.dragging = false;
      if (button == 2) {
         this.rotating = false;
      }

      if (this.control && selected != null && (button == 0 || button == 1)) {
         if (button == 0) {
            this.mouseAttack = false;
         } else {
            this.mouseUse = false;
         }

         selected.getControl().setMouse(this.mouseAttack, this.mouseUse);
      }

      return super.mouseReleased(click);
   }

   public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
      if (this.dragging) {
         posX = (float)(click.x() / this.scale - this.dragX);
         posY = (float)(click.y() / this.scale - this.dragY);
         return true;
      } else if (this.rotating && this.control && selected != null && this.minecraft != null) {
         double scale = this.minecraft.getWindow().getGuiScale();
         selected.getControl().addLook(deltaX * scale, deltaY * scale);
         return true;
      } else {
         return super.mouseDragged(click, deltaX, deltaY);
      }
   }

   public boolean mouseScrolled(double realX, double realY, double horizontalAmount, double verticalAmount) {
      double mouseX = realX / this.scale;
      double mouseY = realY / this.scale;
      float listRight = this.x + 6.0F + 146.0F;
      if (mouseX < listRight && hovered(mouseX, mouseY, this.x, this.y, 600.0F, 318.0F)) {
         this.listScroll += (float)verticalAmount * 20.0F;
         return true;
      } else {
         float middle = this.x + 6.0F + 146.0F + 6.0F;
         if (openPicker(selected) != null && mouseX >= middle && mouseX <= middle + 226.0F && hovered(mouseX, mouseY, this.x, this.y, 600.0F, 318.0F)) {
            this.pickerRow = this.pickerRow - (int)Math.signum(verticalAmount);
            return true;
         } else if ((tab == BotScreen.Tab.TAB_M || tab == BotScreen.Tab.TAB_D) && mouseX > this.x + 6.0F + 146.0F + 6.0F + 226.0F && selected != null) {
            int count = 0;

            for (Setting setting : tab == BotScreen.Tab.TAB_D ? selected.f3ref().botSettings() : selected.f2ref().botSettings()) {
               if (isVisible(setting)) {
                  count++;
               }
            }

            this.mineScroll = Mth.clamp(this.mineScroll - (int)Math.signum(verticalAmount), 0, Math.max(0, count - 5));
            return true;
         } else if (tab == BotScreen.Tab.CHAT && mouseX > this.x + 6.0F + 146.0F + 6.0F + 226.0F) {
            this.chatScroll += (float)verticalAmount * 17.0F;
            return true;
         } else if (this.control
            && this.viewShown
            && selected != null
            && selected.getPlayer() != null
            && hovered(mouseX, mouseY, this.viewX, this.viewY, this.viewW, this.viewH)) {
            int slot = selected.getPlayer().getInventory().getSelectedSlot();
            slot = Math.floorMod(slot - (int)Math.signum(verticalAmount), 9);
            selected.selectSlot(slot);
            return true;
         } else {
            return super.mouseScrolled(realX, realY, horizontalAmount, verticalAmount);
         }
      }
   }

   public boolean keyPressed(KeyEvent input) {
      int keyCode = input.key();
      int modifiers = input.modifiers();
      if (this.focused != null) {
         if (keyCode == 256) {
            this.focused.commit();
            this.focused = null;
            return true;
         } else if (keyCode != 257 && keyCode != 335) {
            if ((this.focused == this.chatField || this.focused == this.broadcastField) && (keyCode == 265 || keyCode == 264)) {
               this.browseHistory(this.focused, keyCode == 265 ? 1 : -1);
               return true;
            } else {
               this.focused.key(keyCode, modifiers);
               return true;
            }
         } else {
            this.submit(this.focused);
            return true;
         }
      } else if (keyCode == 256) {
         this.onClose();
         return true;
      } else {
         boolean ctrl = (modifiers & 2) != 0;
         if (selected != null && selected.getPlayer() != null) {
            if (keyCode >= 49 && keyCode <= 57) {
               int index = keyCode - 49;
               if (this.hoveredSlot != null && this.hoveredHandler != null) {
                  selected.clickSlot(this.hoveredHandler.containerId, this.hoveredHandler.slots.indexOf(this.hoveredSlot), index, ClickType.SWAP);
               } else if (this.control) {
                  selected.selectSlot(index);
               }

               return true;
            }

            if (keyCode == 81) {
               if (this.hoveredSlot != null && this.hoveredHandler != null) {
                  selected.clickSlot(
                     this.hoveredHandler.containerId, this.hoveredHandler.slots.indexOf(this.hoveredSlot), ctrl ? 1 : 0, ClickType.THROW
                  );
                  return true;
               }

               if (this.control) {
                  selected.dropSelected(ctrl);
                  return true;
               }
            }

            if (this.control && keyCode == 70) {
               selected.swapHands();
               return true;
            }

            if (this.control && this.movementKey(input, true)) {
               return true;
            }
         }

         if ((keyCode == 84 || keyCode == 47) && selected != null) {
            BotScreen.Field target;
            if (tab == BotScreen.Tab.ALL) {
               target = this.broadcastField;
            } else if (keyCode == 84 && selected.getCaptcha().isShown()) {
               target = this.captchaField;
            } else {
               tab = BotScreen.Tab.CHAT;
               target = this.chatField;
            }

            this.focused = target;
            if (keyCode == 47 && target.text.isEmpty()) {
               target.setText("/");
            }

            return true;
         } else {
            return super.keyPressed(input);
         }
      }
   }

   public boolean keyReleased(KeyEvent input) {
      return this.control && this.movementKey(input, false) ? true : super.keyReleased(input);
   }

   public boolean charTyped(CharacterEvent input) {
      if (this.focused == null) {
         return super.charTyped(input);
      } else {
         if (input.isAllowedChatCharacter()) {
            for (char c : input.codepointAsString().toCharArray()) {
               this.focused.type(c);
            }
         }

         return true;
      }
   }

   private boolean movementKey(KeyEvent input, boolean down) {
      if (this.minecraft == null) {
         return false;
      } else {
         Options options = this.minecraft.options;
         if (options.keyUp.matches(input)) {
            this.keyForward = down;
         } else if (options.keyDown.matches(input)) {
            this.keyBack = down;
         } else if (options.keyLeft.matches(input)) {
            this.keyLeft = down;
         } else if (options.keyRight.matches(input)) {
            this.keyRight = down;
         } else if (options.keyJump.matches(input)) {
            this.keyJump = down;
         } else if (options.keyShift.matches(input)) {
            this.keySneak = down;
         } else {
            if (!options.keySprint.matches(input)) {
               return false;
            }

            this.keySprint = down;
         }

         return true;
      }
   }

   private void submit(BotScreen.Field field) {
      if (field == this.chatField) {
         String message = this.chatField.text.trim();
         if (!message.isEmpty() && selected != null) {
            selected.sendChat(message);
            this.remember(message);
            this.chatScroll = 0.0F;
         }

         this.chatField.setText("");
         this.historyIndex = -1;
      } else if (field == this.broadcastField) {
         this.broadcast();
      } else if (field == this.captchaField) {
         this.submitCaptcha();
      } else if (field != this.nickField && field != this.addressField) {
         field.commit();
         this.focused = null;
      } else {
         this.addBot();
      }
   }

   private void remember(String message) {
      this.sentHistory.remove(message);
      this.sentHistory.add(0, message);
      if (this.sentHistory.size() > 50) {
         this.sentHistory.remove(this.sentHistory.size() - 1);
      }
   }

   private void browseHistory(BotScreen.Field field, int direction) {
      if (!this.sentHistory.isEmpty()) {
         this.historyIndex = Mth.clamp(this.historyIndex + direction, -1, this.sentHistory.size() - 1);
         field.setText(this.historyIndex < 0 ? "" : this.sentHistory.get(this.historyIndex));
      }
   }

   private List<BotScreen.Field> allFields() {
      List<BotScreen.Field> fields = new ArrayList<>();
      fields.add(this.nickField);
      fields.add(this.addressField);
      fields.add(this.chatField);
      fields.add(this.botAddressField);
      fields.add(this.broadcastField);
      fields.add(this.captchaField);
      fields.addAll(this.settingFields.values());
      return fields;
   }

   private List<List<BotScreen.Seg>> wrapChat(List<ChatLogEntry> source, float maxWidth) {
      FontFace font = medium(6.5F);
      List<List<BotScreen.Seg>> out = new ArrayList<>();

      for (ChatLogEntry line : source) {
         int base = line.kind == ChatSource.SYSTEM ? -6643542 : (line.kind == ChatSource.OWN ? -4663041 : -1644306);
         List<BotScreen.Seg> segments = segments(line.text, base);
         List<BotScreen.Seg> current = new ArrayList<>();
         float used = 0.0F;

         for (BotScreen.Seg seg : segments) {
            StringBuilder builder = new StringBuilder();

            for (int i = 0; i < seg.text.length(); i++) {
               char c = seg.text.charAt(i);
               float cw = font.width(String.valueOf(c));
               if (used + cw > maxWidth && used > 0.0F) {
                  if (builder.length() > 0) {
                     current.add(new BotScreen.Seg(builder.toString(), seg.color));
                     builder.setLength(0);
                  }

                  out.add(current);
                  current = new ArrayList<>();
                  used = 0.0F;
               }

               builder.append(c);
               used += cw;
            }

            if (builder.length() > 0) {
               current.add(new BotScreen.Seg(builder.toString(), seg.color));
            }
         }

         out.add(current);
      }

      return out;
   }

   private static List<BotScreen.Seg> segments(Component text, int base) {
      List<BotScreen.Seg> out = new ArrayList<>();
      text.visit((style, string) -> {
         TextColor color = style.getColor();
         int styleColor = color == null ? base : 0xFF000000 | color.getValue();
         legacy(string, styleColor, out);
         return Optional.empty();
      }, Style.EMPTY);
      return out;
   }

   private static void legacy(String string, int start, List<BotScreen.Seg> out) {
      int color = start;
      StringBuilder builder = new StringBuilder();

      for (int i = 0; i < string.length(); i++) {
         char c = string.charAt(i);
         if (c == 167 && i + 1 < string.length()) {
            char code = Character.toLowerCase(string.charAt(i + 1));
            int next = color;
            int skip = 1;
            if (code == 'x' && i + 13 < string.length()) {
               StringBuilder hex = new StringBuilder();

               for (int k = 0; k < 6; k++) {
                  hex.append(string.charAt(i + 3 + k * 2));
               }

               try {
                  next = 0xFF000000 | Integer.parseInt(hex.toString(), 16);
                  skip = 13;
               } catch (NumberFormatException numberFormatException) {
               }
            } else if (code >= '0' && code <= '9') {
               next = LEGACY[code - '0'];
            } else if (code >= 'a' && code <= 'f') {
               next = LEGACY['\n' + code - 97];
            } else if (code == 'r') {
               next = start;
            }

            if (builder.length() > 0) {
               out.add(new BotScreen.Seg(builder.toString(), color));
               builder.setLength(0);
            }

            color = next;
            i += skip;
         } else {
            builder.append(c);
         }
      }

      if (builder.length() > 0) {
         out.add(new BotScreen.Seg(builder.toString(), color));
      }
   }

   private void drawSegments(List<BotScreen.Seg> segments, float sx, float centerY, float size) {
      FontFace font = medium(size);
      float cursor = sx;

      for (BotScreen.Seg seg : segments) {
         this.text(font, seg.text, cursor, centerY, seg.color);
         cursor += font.width(seg.text);
      }
   }

   private void styled(Component value, float left, float centerY, float size, float maxWidth) {
      FontFace font = medium(size);
      float cursor = left;
      float end = left + maxWidth;

      for (BotScreen.Seg seg : segments(value, -1644306)) {
         String part = trim(font, seg.text, end - cursor);
         this.text(font, part, cursor, centerY, seg.color);
         cursor += font.width(part);
         if (cursor >= end || part.endsWith("..")) {
            break;
         }
      }
   }

   private void styledCentered(Component value, float centerX, float centerY, float size, float maxWidth) {
      FontFace font = medium(size);
      List<BotScreen.Seg> segments = segments(value, -1);
      float total = 0.0F;

      for (BotScreen.Seg seg : segments) {
         total += font.width(seg.text);
      }

      float cursor = centerX - Math.min(total, maxWidth) / 2.0F;
      float end = cursor + maxWidth;

      for (BotScreen.Seg seg : segments) {
         String part = trim(font, seg.text, end - cursor);
         this.text(font, part, cursor, centerY, seg.color);
         cursor += font.width(part);
         if (cursor >= end) {
            break;
         }
      }
   }

   private static int statusColor(BotConnectionState status) {
      return switch (status) {
         case ONLINE -> -10758549;
         case QUEUED, CONNECTING, LOGIN, JOINING -> -1526966;
         case FAILED -> -2073765;
         default -> -7630435;
      };
   }

   private static String dimensionName(String path) {
      if (path.contains("end")) {
         return "Энд";
      } else if (path.contains("nether")) {
         return "Ад";
      } else {
         return path.contains("overworld") ? "Обычный мир" : path;
      }
   }

   private static int text() {
      return ThemeManager.text;
   }

   private static int textDim() {
      return ThemeManager.textDim;
   }

   private static int accent() {
      return ThemeManager.accent();
   }

   private static int accent(int alpha) {
      return ThemeManager.accent(alpha);
   }

   private static FontFace medium(float size) {
      return FontRegistry.medium(size);
   }

   private static FontFace semibold(float size) {
      return FontRegistry.semibold(size);
   }

   private static boolean hovered(double mouseX, double mouseY, float hx, float hy, float hw, float hh) {
      return mouseX >= hx && mouseX <= hx + hw && mouseY >= hy && mouseY <= hy + hh;
   }

   private void text(FontFace font, String string, float tx, float centerY, int color) {
      if (string != null && !string.isEmpty()) {
         font.draw(this.ctx, string, Math.round(tx), font.centerTop(centerY), color);
      }
   }

   private void centered(FontFace font, String string, float centerX, float centerY, int color) {
      this.text(font, string, centerX - font.width(string) / 2.0F, centerY, color);
   }

   private static String trim(FontFace font, String string, float maxWidth) {
      if (string == null) {
         return "";
      } else if (!(maxWidth <= 0.0F) && !(font.width(string) <= maxWidth)) {
         StringBuilder builder = new StringBuilder();

         for (char c : string.toCharArray()) {
            if (font.width(builder.toString() + c + "..") > maxWidth) {
               break;
            }

            builder.append(c);
         }

         return builder + "..";
      } else {
         return string;
      }
   }

   private record ChatCache(BotClient bot, int revision, float width, List<List<BotScreen.Seg>> lines) {
   }

   private final class Field {
      private final int max;
      private final String placeholder;
      private String text = "";
      private int cursor;
      private float x;
      private float y;
      private float w;
      private float h;
      private boolean visible;
      private Consumer<String> onCommit;

      Field(int max, String placeholder) {
         this.max = max;
         this.placeholder = placeholder;
      }

      void setText(String value) {
         this.text = value == null ? "" : (value.length() > this.max ? value.substring(0, this.max) : value);
         this.cursor = this.text.length();
      }

      void commit() {
         if (this.onCommit != null) {
            this.onCommit.accept(this.text);
         }
      }

      void render(float fx, float fy, float fw, float fh, int mouseX, int mouseY) {
         this.x = fx;
         this.y = fy;
         this.w = fw;
         this.h = fh;
         this.visible = true;
         boolean isFocused = BotScreen.this.focused == this;
         boolean hover = BotScreen.hovered((double)mouseX, (double)mouseY, fx, fy, fw, fh);
         if (isFocused) {
            Draw2D.round(BotScreen.this.ctx, fx - 1.0F, fy - 1.0F, fw + 2.0F, fh + 2.0F, 5.5F, BotScreen.accent(170));
         }

         Draw2D.round(BotScreen.this.ctx, fx, fy, fw, fh, 5.0F, isFocused ? Colors.withAlpha(ThemeManager.window, 240) : (hover ? ThemeManager.fieldHover : ThemeManager.field));
         FontFace font = BotScreen.medium(7.0F);
         float inner = fw - 10.0F;
         float cy = fy + fh / 2.0F;
         if (this.text.isEmpty() && !isFocused) {
            BotScreen.this.text(font, BotScreen.trim(font, this.placeholder, inner), fx + 5.0F, cy, BotScreen.textDim());
         } else {
            String before = this.text.substring(0, Math.min(this.cursor, this.text.length()));
            float caret = font.width(before);
            float shift = Math.max(0.0F, caret - inner + 2.0F);
            Draw2D.pushScissor(BotScreen.this.ctx, fx + 3.0F, fy, fw - 6.0F, fh);
            BotScreen.this.text(font, this.text, fx + 5.0F - shift, cy, BotScreen.text());
            if (isFocused && System.currentTimeMillis() / 500L % 2L == 0L) {
               Draw2D.rect(BotScreen.this.ctx, fx + 5.0F - shift + caret, cy - 4.5F, 1.0F, 9.0F, BotScreen.text());
            }

            Draw2D.popScissor(BotScreen.this.ctx);
         }
      }

      void key(int keyCode, int modifiers) {
         boolean ctrl = (modifiers & 2) != 0;
         if (keyCode == 259 && this.cursor > 0) {
            this.text = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
            this.cursor--;
         } else if (keyCode == 261 && this.cursor < this.text.length()) {
            this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
         } else if (keyCode == 263) {
            this.cursor = Math.max(0, this.cursor - 1);
         } else if (keyCode == 262) {
            this.cursor = Math.min(this.text.length(), this.cursor + 1);
         } else if (keyCode == 268) {
            this.cursor = 0;
         } else if (keyCode == 269) {
            this.cursor = this.text.length();
         } else if (ctrl && keyCode == 86 && BotScreen.this.minecraft != null) {
            String clip = BotScreen.this.minecraft.keyboardHandler.getClipboard();
            if (clip != null) {
               for (char c : clip.toCharArray()) {
                  this.type(c);
               }
            }
         } else if (ctrl && keyCode == 65) {
            this.cursor = this.text.length();
         }
      }

      void type(char chr) {
         if (chr >= ' ' && chr != 127 && chr != 167 && this.text.length() < this.max) {
            this.text = this.text.substring(0, this.cursor) + chr + this.text.substring(this.cursor);
            this.cursor++;
         }
      }
   }

   private record Seg(String text, int color) {
   }

   private static enum Tab {
      CHAT,
      TAB_E,
      TAB_W,
      TAB_M,
      TAB_D,
      BOT,
      ALL;
   }

   private record Zone(float x, float y, float w, float h, float clipTop, float clipBottom, IntConsumer action) {
      boolean contains(double mouseX, double mouseY) {
         return !(mouseY < this.clipTop) && !(mouseY > this.clipBottom) ? BotScreen.hovered(mouseX, mouseY, this.x, this.y, this.w, this.h) : false;
      }
   }
}
