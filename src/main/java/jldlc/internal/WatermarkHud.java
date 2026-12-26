package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;

public final class WatermarkHud extends HudElement {
   public static final BoolSetting FPS = new BoolSetting("FPS", true);
   public static final BoolSetting PING = new BoolSetting("Ping", true);
   public static final BoolSetting TPS = new BoolSetting("TPS", true);
   public static final BoolSetting BPS = new BoolSetting("BPS", true);
   public static final BoolSetting COORDS = new BoolSetting("Coordinates", true);
   public static final BoolSetting TIME = new BoolSetting("Time", false);
   public static final BoolSetting ALERTS = new BoolSetting("Toggle alerts", true);
   public static final List<Setting> ISLAND = List.of(FPS, PING, TPS, BPS, COORDS, TIME, ALERTS);
   public static final BoolSetting MUSIC = new BoolSetting("Music", true);
   public static final EnumSetting VIEW = new EnumSetting(
      "View",
      "Compact",
      "Compact",
      "Full"
   );
   public static final BoolSetting EXPAND = new BoolSetting("Expand on new track", true);
   public static final BoolSetting COVER = new BoolSetting("Cover", true);
   public static final List<Setting> MUSIC_SETTINGS = List.of(VIEW, EXPAND, COVER);
   private static final float MIN_WIDTH = 17.0F;
   private static final float COMPACT_VIEW_HEIGHT = 17.0F;
   private static final float jlz = 7.0F;
   private static final float jma = 11.0F;
   private static final float jmb = 11.0F;
   private static final float MUSIC_VIEW_WIDTH = 200.0F;
   private static final float MUSIC_VIEW_HEIGHT = 44.0F;
   private static final float MAX_COMPACT_LYRIC_WIDTH = 190.0F;
   private static final float PAUSE_DOTS_WIDTH = 14.0F;
   private static final float PAUSE_DOT_SPACING = 4.8F;
   private static final int PAUSE_DOT_COUNT = 3;
   private static final float jme = 30.0F;
   private static final float jmf = 12.0F;
   private static final long ALERT_LIFETIME_MS = 1700L;
   private static final long MUSIC_EXPAND_MS = 4500L;
   private static final long TRACK_MEMORY_MS = 15000L;
   private static final float LYRIC_WORD_PAUSE_RATIO = 0.15F;
   private static final long LYRIC_WORD_PAUSE_MIN_MS = 25L;
   private static final long LYRIC_WORD_PAUSE_MAX_MS = 80L;
   private static final long STAT_REFRESH_MS = 200L;
   private static final long LYRIC_SEEK_SNAP_MS = 1000L;
   private static final long STAT_WIDE_RECHECK_MS = 2500L;
   private static final String PREVIEW_TITLE = "Preview";
   private final SpringDamper widthAnim = new SpringDamper(190.0F, 1.0F);
   private final SpringDamper heightAnim = new SpringDamper(190.0F, 1.0F);
   private final TransitionProgress viewFade = new TransitionProgress(0.38F, 1.0F);
   private SoundChannel currentView = SoundChannel.BASE;
   private SoundChannel previousView = SoundChannel.BASE;
   private final List<WatermarkStatLine> statLines = new ArrayList<>();
   private final WatermarkStatLine[] statLinePool = new WatermarkStatLine[]{new WatermarkStatLine(), new WatermarkStatLine(), new WatermarkStatLine(), new WatermarkStatLine(), new WatermarkStatLine(), new WatermarkStatLine()};
   private long statRefreshedAt;
   private String statConfigKey = "";
   private static final int jmv = 6;
   private static final float jmw = 12.0F;
   private static final float jmx = 11.0F;
   private static final float jmy = 4.0F;
   private final List<ToggleAlert> alerts = new ArrayList<>();
   private MusicTrack track;
   private long trackStoppedAt;
   private GpuImage cover;
   private LyricParser islandLyrics;
   private String islandLyricsKey;
   private LyricLine currentLyricLine;
   private String currentLyric = "";
   private long lyricPositionMs;
   private long lyricClockNs;
   private long lyricClockRemainderNs;
   private boolean lyricClockValid;
   private float lyricEnter = 1.0F;
   private boolean islandPause;
   private long islandPauseStartMs;
   private long islandPauseEndMs;
   private final SmoothDamp coverAnim = new SmoothDamp(7.0F, 1.0F);
   private final SmoothDamp[] eqBars = new SmoothDamp[]{new SmoothDamp(14.0F), new SmoothDamp(14.0F), new SmoothDamp(14.0F), new SmoothDamp(14.0F)};
   private final SmoothDamp[] buttonHover = new SmoothDamp[]{new SmoothDamp(16.0F), new SmoothDamp(16.0F), new SmoothDamp(16.0F)};
   private final SmoothDamp[] buttonPress = new SmoothDamp[]{new SmoothDamp(9.0F), new SmoothDamp(9.0F), new SmoothDamp(9.0F)};
   private final float[] buttonX = new float[3];
   private float buttonY = -100.0F;
   private static final float jnj = 9.0F;
   private String lastTrackLabel = "";
   private String trackLabelClipped = "";
   private static final float jno = 2.3F;

   WatermarkHud() {
      super("watermark", "Watermark", true, 1, 0, 0.0F, 6.0F);
   }

   @Override
   public List<Setting> settings() {
      ArrayList list = new ArrayList<>(ISLAND);
      list.add(MUSIC);
      list.addAll(MUSIC_SETTINGS);
      return list;
   }

   void toggled(Module module) {
      this.alert(
         module.getDisplayName(),
         module.isAction()
            ? Localization.s("Activated", "Активирован")
            : Localization.s(
               module.isEnabled() ? "On" : "Off",
               module.isEnabled() ? "Включён" : "Выключен"
            ),
         ClickGuiScreen.iconFor(module.getCategory()),
         module.isEnabled()
      );
   }

   void alert(String string, String string2, Icons arg, boolean bl) {
      if (ALERTS.get()) {
         long l = System.currentTimeMillis();
         ToggleAlert jlo2 = null;

         for (ToggleAlert jlo3 : this.alerts) {
            if (jlo3.name.equals(string) && l - jlo3.at < 1700L) {
               jlo2 = jlo3;
               break;
            }
         }

         if (jlo2 == null) {
            jlo2 = new ToggleAlert();
            jlo2.name = string;
            jlo2.flip.set(bl ? 0.0F : 1.0F);
            jlo2.shown.set(this.hasRecentAlert(l) ? 0.0F : 1.0F);
            this.alerts.add(jlo2);
            if (this.alerts.size() > 6) {
               this.alerts.remove(0);
            }
         }

         jlo2.on = bl;
         jlo2.state = string2;
         jlo2.icon = arg;
         jlo2.at = l;
      }
   }

   private boolean hasRecentAlert(long l) {
      for (ToggleAlert jlo2 : this.alerts) {
         if (l - jlo2.at < 1700L) {
            return true;
         }
      }

      return false;
   }

   @Override
   void update(float f, boolean bl) {
      long l = System.currentTimeMillis();
      this.track = MUSIC.get() ? NowPlaying.track() : null;
      if (this.track == null && bl && MUSIC.get()) {
         this.track = new MusicTrack(
            "Preview",
            "Midnight City",
            "M83",
            true,
            0L,
            243000L,
            l - l % 243000L
         );
      }

      if (this.track == null || this.track.playing()) {
         this.trackStoppedAt = 0L;
      } else if (this.trackStoppedAt == 0L) {
         this.trackStoppedAt = l;
      }

      this.updateLyrics(this.track);
      this.lyricEnter = Math.min(1.0F, this.lyricEnter + Math.max(0.0F, f) * 8.0F);

      boolean flag = this.track != null && (this.track.playing() || l - this.trackStoppedAt < 15000L);
      boolean flag2 = this.track != null
         && (
            HudManager.pointer()
               || flag
                  && (
                     VIEW.is("Full")
                        || EXPAND.get() && l - NowPlaying.changedAt() < 4500L && !"Preview".equals(this.track.app())
                  )
         );
      boolean flag3 = ALERTS.get() && this.hasRecentAlert(l);
      SoundChannel jlr2;
      if (flag3) {
         jlr2 = SoundChannel.ALERT;
      } else if (flag2) {
         jlr2 = SoundChannel.MUSIC;
      } else {
         jlr2 = SoundChannel.BASE;
      }

      if (jlr2 != this.currentView) {
         this.previousView = this.currentView;
         this.currentView = jlr2;
         this.viewFade.restart();
      }

      this.viewFade.update(f);
      this.refreshStats(l);
      this.updateAlerts(l, flag3, f);
      float f3 = COMPACT_VIEW_HEIGHT;
      float f2;
      switch (this.currentView) {
         case ALERT:
            f2 = this.alertsWidth(l);
            f3 = this.alertsHeight();
            break;
         case MUSIC:
            f2 = MUSIC_VIEW_WIDTH;
            f3 = MUSIC_VIEW_HEIGHT;
            break;
         default:
            f2 = this.drawBase(null, 0.0F, 0.0F, flag);
      }

      this.widthAnim.step(f2, f);
      this.heightAnim.step(f3, f);
      boolean flag4 = this.track != null && this.track.playing();
      double d = System.nanoTime() / 1.0E9;

      for (int i = 0; i < this.eqBars.length; i++) {
         float f4 = (float)(0.5 + 0.25 * Math.sin(d * (7.1 + i * 2.3) + i * 1.7) + 0.25 * Math.sin(d * (11.3 - i * 1.9) + i * 0.6));
         this.eqBars[i].step(flag4 ? 0.25F + 0.75F * f4 : 0.18F, f);
      }

      GpuImage uok2 = COVER.get() ? NowPlaying.cover() : null;
      if (uok2 != this.cover) {
         this.cover = uok2;
         if (uok2 != null) {
            this.coverAnim.set(0.0F);
         }
      }

      this.coverAnim.step(1.0F, f);

      for (int i2 = 0; i2 < 3; i2++) {
         this.buttonPress[i2].step(0.0F, f);
      }
   }

   private void refreshStats(long l) {
      String text = (FPS.get() ? "f" : "")
         + (PING.get() ? "p" : "")
         + (TPS.get() ? "t" : "")
         + (BPS.get() ? "b" : "")
         + (COORDS.get() ? "c" : "")
         + (TIME.get() ? "h" : "");
      boolean flag = !text.equals(this.statConfigKey);
      if (flag || l - this.statRefreshedAt >= 200L) {
         this.statRefreshedAt = l;
         this.statConfigKey = text;
         Minecraft client = Minecraft.getInstance();
         this.statLines.clear();
         int i = 0;
         if (FPS.get()) {
            WatermarkStatLine jlu2 = this.statLinePool[i++];
            fillStatLine(jlu2, "", String.valueOf(client.getFps()), "fps", 0, 0);
            this.statLines.add(jlu2);
         }

         if (PING.get()) {
            int i3 = pingMs(client);
            WatermarkStatLine jlu3 = this.statLinePool[i++];
            fillStatLine(jlu3, "", String.valueOf(i3), Localization.unit("ms"), 0, i3 < 80 ? -12595334 : (i3 < 160 ? -865972 : -1092784));
            this.statLines.add(jlu3);
         }

         if (TPS.get()) {
            float f2 = ServerStatsTracker.tps();
            WatermarkStatLine jlu5 = this.statLinePool[i++];
            int i2 = !(f2 < 0.0F) && !(f2 >= 18.0F) ? (f2 >= 12.0F ? -865972 : -1092784) : 0;
            fillStatLine(jlu5, "", f2 < 0.0F ? "–" : formatStat(f2), "tps", i2, 0);
            this.statLines.add(jlu5);
         }

         if (BPS.get()) {
            WatermarkStatLine jlu4 = this.statLinePool[i++];
            fillStatLine(jlu4, "", formatStat(ServerStatsTracker.bps()), Localization.s("bps", "бл/с"), 0, 0);
            this.statLines.add(jlu4);
         }

         if (COORDS.get()) {
            LocalPlayer player = client.player;
            String text2 = player == null
               ? "0 0 0"
               : player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ();
            WatermarkStatLine jlu8 = this.statLinePool[i++];
            fillStatLine(jlu8, "XYZ", text2, "", 0, 0);
            this.statLines.add(jlu8);
         }

         if (TIME.get()) {
            LocalTime localTime = LocalTime.now();
            WatermarkStatLine jlu6 = this.statLinePool[i];
            fillStatLine(jlu6, "", TextFormat.hoursMinutes(localTime.getHour(), localTime.getMinute()), "", 0, 0);
            this.statLines.add(jlu6);
         }

         for (WatermarkStatLine jlu7 : this.statLines) {
            float f3 = jlu7.natural();
            if (flag || f3 >= jlu7.wide || l - jlu7.wideAt > 2500L) {
               jlu7.wide = f3;
               jlu7.wideAt = l;
            }
         }
      }
   }

   private void updateLyrics(MusicTrack current) {
      if (current == null || "Preview".equals(current.app())) {
         this.islandLyricsKey = null;
         this.islandLyrics = null;
         this.currentLyricLine = null;
         this.currentLyric = "";
         this.lyricPositionMs = 0L;
         this.lyricClockValid = false;
         this.lyricClockRemainderNs = 0L;
         this.lyricEnter = 1.0F;
         this.islandPause = false;
         return;
      }

      String key = current.title() + '\u0001' + current.artist() + '\u0001' + current.duration();
      if (!key.equals(this.islandLyricsKey)) {
         this.islandLyricsKey = key;
         this.islandLyrics = null;
         this.currentLyricLine = null;
         this.currentLyric = "";
         this.lyricClockValid = false;
         this.lyricClockRemainderNs = 0L;
         this.lyricEnter = 1.0F;
         this.islandPause = false;
      }

      this.updateLyricPosition(current);
      if (this.islandLyrics == null) {
         this.islandLyrics = LyricsProvider.lyricsFor(current);
      }

      if (this.islandLyrics == null || this.islandLyrics.isEmpty()) {
         this.currentLyricLine = null;
         this.currentLyric = "";
         this.islandPause = false;
         return;
      }

      List<LyricLine> lines = this.islandLyrics.lines();
      int index = this.islandLyrics.indexAt(this.lyricPositionMs);
      if (index < 0) {
         this.currentLyricLine = null;
         this.currentLyric = "";
         this.islandPause = false;
         return;
      }

      LyricLine lyricLine = lines.get(index);
      if (!lyricLine.blank()) {
         int next = nextNonBlankLine(lines, index + 1);
         if (next >= 0 && lines.get(next).pauseBefore()) {
            long lineDone = lyricLineFillDoneMs(lyricLine);
            long pauseEnd = lines.get(next).start();
            if (this.lyricPositionMs >= lineDone && pauseEnd > lineDone) {
               this.currentLyricLine = null;
               this.currentLyric = "";
               this.setIslandPause(lineDone, pauseEnd);
               return;
            }
         }

         this.islandPause = false;
         if (this.currentLyricLine != lyricLine) {
            this.lyricEnter = 0.0F;
         }
         this.currentLyricLine = lyricLine;
         this.currentLyric = lyricLine.text();
         return;
      }

      int firstBlank = index;
      while (firstBlank > 0 && lines.get(firstBlank - 1).blank()) {
         firstBlank--;
      }

      long pauseStart = lines.get(firstBlank).start();
      int next = nextNonBlankLine(lines, index + 1);
      long pauseEnd = next >= 0
         ? lines.get(next).start()
         : current.duration() > pauseStart ? current.duration() : Math.max(lyricLine.end(), pauseStart + 1L);
      if (pauseEnd <= pauseStart) {
         pauseStart = lyricLine.start();
         pauseEnd = Math.max(lyricLine.end(), pauseStart + 1L);
      }

      this.currentLyricLine = null;
      this.currentLyric = "";
      if (pauseEnd > pauseStart) {
         this.setIslandPause(pauseStart, pauseEnd);
      } else {
         this.islandPause = false;
      }
   }

   private void updateLyricPosition(MusicTrack current) {
      long target = current.position();
      long nowNs = System.nanoTime();
      if (!this.lyricClockValid) {
         this.lyricClockValid = true;
         this.lyricPositionMs = target;
         this.lyricClockNs = nowNs;
         this.lyricClockRemainderNs = 0L;
         return;
      }

      long elapsedNs = Math.max(0L, Math.min(250_000_000L, nowNs - this.lyricClockNs));
      this.lyricClockNs = nowNs;
      if (!current.playing()) {
         this.lyricPositionMs = target;
         this.lyricClockRemainderNs = 0L;
         return;
      }

      long totalNs = elapsedNs + this.lyricClockRemainderNs;
      long elapsedMs = totalNs / 1_000_000L;
      this.lyricClockRemainderNs = totalNs % 1_000_000L;

      long diff = target - this.lyricPositionMs;
      if (Math.abs(diff) >= LYRIC_SEEK_SNAP_MS) {
         this.lyricPositionMs = target;
         this.lyricClockRemainderNs = 0L;
         return;
      }

      long correction = Math.round((double)diff * Math.min(0.35F, elapsedMs / 120.0F));
      this.lyricPositionMs += Math.max(0L, elapsedMs + correction);
   }

   private void setIslandPause(long startMs, long endMs) {
      this.islandPause = true;
      this.islandPauseStartMs = startMs;
      this.islandPauseEndMs = endMs;
   }

   private static long lyricLineFillDoneMs(LyricLine line) {
      String text = line.text();
      String[] words = text.split(" ");
      if (words.length == 0) {
         return line.start();
      }

      int totalChars = 0;
      for (String word : words) {
         totalChars += word.length();
      }

      totalChars = Math.max(1, totalChars);
      long span = Math.max(1L, line.end() - line.start());
      long spread = lyricSpread(text, span);
      long[] provided = line.words();
      boolean wordSynced = provided != null && provided.length == words.length;
      long done = line.start();
      int consumed = 0;
      for (int i = 0; i < words.length; i++) {
         long wordStart;
         long wordEnd;
         if (wordSynced) {
            wordStart = provided[i];
            wordEnd = i + 1 < words.length
               ? provided[i + 1]
               : Math.min(line.end(), provided[i] + Math.max(300L, (long)words[i].length() * 80L));
            if (wordEnd <= wordStart) {
               wordEnd = wordStart + Math.max(60L, (long)words[i].length() * 45L);
            }
         } else {
            wordStart = line.start() + spread * consumed / totalChars;
            consumed += words[i].length();
            wordEnd = line.start() + spread * consumed / totalChars;
         }

         long fillDuration = lyricFillDuration(wordEnd - wordStart, wordSynced);
         done = wordStart + fillDuration;
      }

      return done;
   }

   private static long lyricFillDuration(long windowMs, boolean wordSynced) {
      long window = Math.max(1L, windowMs);
      if (!wordSynced) {
         return window;
      }
      long desired = Math.min(
         LYRIC_WORD_PAUSE_MAX_MS,
         Math.max(LYRIC_WORD_PAUSE_MIN_MS, Math.round(window * LYRIC_WORD_PAUSE_RATIO))
      );
      long pause = Math.min(desired, Math.max(0L, window - 40L));
      return Math.max(40L, window - pause);
   }

   private static int nextNonBlankLine(List<LyricLine> lines, int from) {
      for (int i = Math.max(0, from); i < lines.size(); i++) {
         if (!lines.get(i).blank()) {
            return i;
         }
      }

      return -1;
   }

   private static long lyricSpread(String text, long span) {
      int totalChars = 0;
      for (int i = 0; i < text.length(); i++) {
         if (text.charAt(i) != ' ') {
            totalChars++;
         }
      }

      totalChars = Math.max(1, totalChars);
      span = Math.max(1L, span);
      return Math.max(500L, Math.min((long)(span * 0.9F), (long)totalChars * 80L));
   }

   private boolean hasIslandLyrics() {
      return this.currentLyricLine != null;
   }

   private float lyricLineWidth(FontFace font, LyricLine line, float maxWidth) {
      if (line == null || line.text().isEmpty()) {
         return 0.0F;
      }

      String[] words = line.text().split(" ");
      float width = 0.0F;
      float space = font.width(" ");
      for (int i = 0; i < words.length; i++) {
         if (i > 0) {
            width += space;
         }
         width += font.width(words[i]);
      }

      return Math.min(maxWidth, width);
   }

   private float lyricFillWidth(FontFace font, LyricLine line, String text, long position) {
      String[] words = text.split(" ");
      if (words.length == 0) {
         return 0.0F;
      }

      int totalChars = 0;
      for (String word : words) {
         totalChars += word.length();
      }

      totalChars = Math.max(1, totalChars);
      long span = Math.max(1L, line.end() - line.start());
      long spread = lyricSpread(text, span);
      long[] starts = new long[words.length];
      long[] ends = new long[words.length];
      long[] provided = line.words();
      if (provided != null && provided.length == words.length) {
         for (int i = 0; i < words.length; i++) {
            starts[i] = provided[i];
            ends[i] = i + 1 < words.length
               ? provided[i + 1]
               : Math.min(line.end(), provided[i] + Math.max(300L, (long)words[i].length() * 80L));
            if (ends[i] <= starts[i]) {
               ends[i] = starts[i] + Math.max(60L, (long)words[i].length() * 45L);
            }
         }
      } else {
         int consumed = 0;
         for (int i = 0; i < words.length; i++) {
            starts[i] = line.start() + spread * consumed / totalChars;
            consumed += words[i].length();
            ends[i] = line.start() + spread * consumed / totalChars;
         }
      }

      boolean wordSynced = provided != null && provided.length == words.length;
      float space = font.width(" ");
      float cursor = 0.0F;
      float lastEnd = 0.0F;
      for (int i = 0; i < words.length; i++) {
         float wordWidth = font.width(words[i]);
         float x0 = cursor;
         float x1 = x0 + wordWidth;
         cursor = x1 + space;
         long wordStart = starts[i];
         long fillDuration = lyricFillDuration(ends[i] - wordStart, wordSynced);
         if (position < wordStart) {
            return lastEnd;
         }

         if (position < wordStart + fillDuration) {
            float f = (float)(position - wordStart) / (float)fillDuration;
            return x0 + wordWidth * f;
         }

         lastEnd = x1;
      }

      return font.width(text);
   }

   private void drawPauseDots(GuiGraphics arg, float x, float centerY) {
      long span = Math.max(1L, this.islandPauseEndMs - this.islandPauseStartMs);
      float t = EasingFunctions.clamp01((float)(this.lyricPositionMs - this.islandPauseStartMs) / (float)span);
      float bottomY = centerY + 2.6F;
      float topY = centerY;
      int baseColor = Colors.mulAlpha(ThemeManager.textDim, 0.55F);
      int accentStart = Colors.withAlpha(ThemeManager.accent(), 255);
      int accentEnd = Colors.withAlpha(ThemeManager.accent2(), 255);

      for (int i = 0; i < PAUSE_DOT_COUNT; i++) {
         float segmentStart = (float)i / (float)PAUSE_DOT_COUNT;
         float local = EasingFunctions.clamp01((t - segmentStart) * (float)PAUSE_DOT_COUNT);
         float eased = EasingFunctions.inOutCubic(local);
         float y = bottomY + (topY - bottomY) * eased;
         float mix = i / (float)Math.max(1, PAUSE_DOT_COUNT - 1);
         int fillColor = Colors.lerp(accentStart, accentEnd, mix);
         int color = Colors.lerp(baseColor, fillColor, eased);
         float radius = 0.85F + 0.35F * eased;
         Draw2D.circle(arg, x + 1.6F + i * PAUSE_DOT_SPACING, y, radius, color);
      }
   }

   private void drawKaraokeLine(GuiGraphics arg, FontFace font, LyricLine line, float x, float centerY, float maxWidth) {
      if (line == null || line.text().isEmpty() || maxWidth <= 1.0F) {
         return;
      }

      String text = line.text();
      float totalWidth = font.width(text);
      if (totalWidth <= 0.0F) {
         return;
      }

      float scale = totalWidth > maxWidth ? maxWidth / totalWidth : 1.0F;
      long position = this.lyricPositionMs;
      float fillWidth = this.lyricFillWidth(font, line, text, position);
      float enter = EasingFunctions.outCubic(EasingFunctions.clamp01(this.lyricEnter));
      float fade = 0.55F + 0.45F * enter;
      float rise = (1.0F - enter) * 1.4F;
      int baseColor = Colors.mulAlpha(ThemeManager.textDim, 0.72F * fade);
      int fillStart = Colors.mulAlpha(Colors.withAlpha(ThemeManager.accent(), 255), fade);
      int fillEnd = Colors.mulAlpha(Colors.withAlpha(Colors.lerp(ThemeManager.accent2(), -1, 0.25F), 255), fade);
      float baselineY = font.centerTop(0.0F);

      arg.pose().pushMatrix();
      arg.pose().translate(x, centerY + rise);
      arg.pose().scale(scale, scale);

      int count = text.codePointCount(0, text.length());
      String[] glyphs = new String[count];
      float[] glyphX = new float[count];
      float[] glyphWidth = new float[count];
      float[] glyphBob = new float[count];
      double now = System.nanoTime() / 1.0E9;
      float cursor = 0.0F;
      int index = 0;
      int offset = 0;
      while (offset < text.length()) {
         int cp = text.codePointAt(offset);
         offset += Character.charCount(cp);
         String ch = new String(Character.toChars(cp));
         float width = font.width(ch);
         glyphs[index] = Character.isWhitespace(cp) ? null : ch;
         glyphX[index] = cursor;
         glyphWidth[index] = width;
         boolean passed = fillWidth >= cursor + width - 0.01F;
         glyphBob[index] = passed ? (float)Math.sin(now * 1.75 + cursor * 0.05 + index * 0.02) * 0.2F : 0.0F;
         cursor += width;
         index++;
      }

      for (int i = 0; i < count; i++) {
         if (glyphs[i] != null) {
            arg.pose().pushMatrix();
            arg.pose().translate(0.0F, glyphBob[i]);
            font.draw(arg, glyphs[i], glyphX[i], baselineY, baseColor);
            arg.pose().popMatrix();
         }
      }

      if (fillWidth > 0.01F) {
         boolean full = fillWidth >= totalWidth - 0.01F;
         if (!full) {
            Draw2D.pushScissor(arg, 0.0F, -font.height() - 2.0F, fillWidth, font.height() * 2.0F + 4.0F);
         }

         try {
            for (int i = 0; i < count; i++) {
               if (glyphs[i] != null) {
                  float mix = EasingFunctions.clamp01((glyphX[i] + glyphWidth[i] * 0.5F) / totalWidth);
                  int fillColor = Colors.lerp(fillStart, fillEnd, mix);
                  arg.pose().pushMatrix();
                  arg.pose().translate(0.0F, glyphBob[i]);
                  font.draw(arg, glyphs[i], glyphX[i], baselineY, fillColor);
                  arg.pose().popMatrix();
               }
            }
         } finally {
            if (!full) {
               Draw2D.popScissor(arg);
            }
         }
      }

      arg.pose().popMatrix();
   }

   private static void fillStatLine(WatermarkStatLine arg, String string, String string2, String string3, int i, int j) {
      arg.label = string;
      arg.value = string2;
      arg.unit = string3;
      arg.color = i;
      arg.dot = j;
   }

   private static String formatStat(float f) {
      return f >= 100.0F ? String.valueOf(Math.round(f)) : TextFormat.fixed(f, 1);
   }

   @Override
   boolean hasContent(boolean bl) {
      return true;
   }

   @Override
   float width() {
      return Math.max(17.0F, this.widthAnim.get());
   }

   @Override
   float height() {
      return Math.max(8.0F, this.heightAnim.get());
   }

   @Override
   void draw(GuiGraphics arg, float f, boolean bl) {
      float f2 = this.width();
      float f3 = this.height();
      float f4 = Math.min(f3 * 0.5F, ThemeManager.r(11.0F));
      HudManager.panel(arg, f2, f3, f4);
      Draw2D.pushScissor(arg, 0.0F, 0.0F, f2, f3);
      float f5 = this.viewFade.linear();
      if (this.previousView != this.currentView && f5 < 1.0F) {
         float f6 = 1.0F - EasingFunctions.outCubic(Math.min(1.0F, f5 / 0.45F));
         if (f6 > 0.01F) {
            this.drawView(arg, this.previousView, f2, f3, f6, f);
         }
      }

      float f7 = this.previousView == this.currentView ? 1.0F : EasingFunctions.outCubic(Math.max(0.0F, (f5 - 0.25F) / 0.75F));
      if (f7 > 0.01F) {
         arg.pose().pushMatrix();
         arg.pose().translate(0.0F, (1.0F - f7) * 3.0F);
         this.drawView(arg, this.currentView, f2, f3, f7, f);
         arg.pose().popMatrix();
      }

      Draw2D.popScissor(arg);
   }

   private void drawView(GuiGraphics arg, SoundChannel arg2, float f, float g, float h, float i) {
      Draw2D.pushAlpha(h);
      switch (arg2) {
         case ALERT:
            this.drawAlerts(arg, f, g);
            break;
         case MUSIC:
            this.drawMusic(arg, f, g, i);
            break;
         default:
            boolean flag = this.track != null && (this.track.playing() || System.currentTimeMillis() - this.trackStoppedAt < 15000L);
            this.drawBase(arg, 0.0F, COMPACT_VIEW_HEIGHT * 0.5F, flag);
      }

      Draw2D.popAlpha();
   }

   private float drawBase(GuiGraphics arg, float f, float g, boolean bl) {
      float f2 = f + 7.0F - 1.0F;
      if (arg != null && !AnimatedLogoRenderer.draw(arg, f2 - 0.5F, g - 5.5F - 0.5F, 12.0F, ThemeManager.isLight(), -1) && !LogoTextureCache.draw(arg, f2, g - 5.5F, 11.0F, -1)) {
         IconRenderer.draw(arg, Icons.LOGO, f2 + 5.5F, g, 8.6F, ThemeManager.text);
      }

      f2 += 14.5F;
      f2 = drawText(arg, HudManager.BRAND, "Jldlc", f2, g, ThemeManager.text);

      for (WatermarkStatLine jlu2 : this.statLines) {
         f2 = drawDot(arg, f2, g);
         float f3 = f2 + jlu2.wide;
         if (arg != null) {
            float f4 = f2;
            if (!jlu2.label.isEmpty()) {
               f4 = HudManager.SMALL.draw(arg, jlu2.label, f2, HudManager.SMALL.centerTop(g), ThemeManager.textMuted) + 3.0F;
            }

            if (jlu2.dot != 0) {
               Draw2D.circle(arg, f4 + 1.6F, g, 1.6F, jlu2.dot);
               f4 += 6.2F;
            }

            f4 = HudManager.VALUE.draw(arg, jlu2.value, f4, HudManager.VALUE.centerTop(g), jlu2.color == 0 ? ThemeManager.text : jlu2.color);
            if (!jlu2.unit.isEmpty()) {
               HudManager.SMALL.draw(arg, jlu2.unit, f4 + 2.0F, HudManager.SMALL.centerTop(g), ThemeManager.textMuted);
            }
         }

         f2 = f3;
      }

      if (bl && this.track != null) {
         f2 = drawDot(arg, f2, g);
         GpuImage uok2 = this.cover;
         if (uok2 != null) {
            if (arg != null) {
               Draw2D.image(arg, uok2.view, f2, g - 5.5F, 11.0F, 11.0F, Math.min(5.5F, ThemeManager.r(3.0F)), -1);
            }

            f2 += 16.0F;
         }

         if (this.track.playing()) {
            f2 = this.drawEqBars(arg, f2, g, 3, 7.0F) + 5.0F;
         } else {
            if (arg != null) {
               IconRenderer.draw(arg, Icons.PAUSE, f2 + 3.5F, g, 7.0F, ThemeManager.textDim);
            }

            f2 += 11.0F;
         }

         if (this.islandPause) {
            if (arg != null) {
               this.drawPauseDots(arg, f2, g);
            }
            f2 += PAUSE_DOTS_WIDTH;
         } else if (this.hasIslandLyrics()) {
            float lyricWidth = this.lyricLineWidth(HudManager.TEXT, this.currentLyricLine, MAX_COMPACT_LYRIC_WIDTH);
            if (arg != null) {
               this.drawKaraokeLine(arg, HudManager.TEXT, this.currentLyricLine, f2, g, lyricWidth);
            }
            f2 += lyricWidth;
         } else {
            f2 = drawText(arg, HudManager.TEXT, this.trackLabel(this.track), f2, g, ThemeManager.text);
         }
      }

      return f2 + 7.0F - f;
   }

   private String trackLabel(MusicTrack arg) {
      String text = arg.artist().isEmpty() ? arg.title() : arg.title() + " · " + arg.artist();
      if (!text.equals(this.lastTrackLabel)) {
         this.lastTrackLabel = text;
         this.trackLabelClipped = HudManager.TEXT.ellipsize(text, 110.0F);
      }

      return this.trackLabelClipped;
   }

   private static float drawText(GuiGraphics arg, FontFace arg2, String string, float f, float g, int i) {
      return arg != null ? arg2.draw(arg, string, f, arg2.centerTop(g), i) : f + arg2.width(string);
   }

   private static float drawDot(GuiGraphics arg, float f, float g) {
      float f2 = 5.5F;
      if (arg != null) {
         Draw2D.circle(arg, f + f2, g, 0.85F, Colors.mulAlpha(ThemeManager.textMuted, 0.6F));
      }

      return f + 11.0F;
   }

   private static int pingMs(Minecraft arg) {
      if (arg.getConnection() != null && arg.player != null) {
         PlayerInfo playerListEntry = arg.getConnection().getPlayerInfo(arg.player.getUUID());
         return playerListEntry != null ? Math.max(0, playerListEntry.getLatency()) : 0;
      } else {
         return 0;
      }
   }

   private float drawEqBars(GuiGraphics arg, float f, float g, int i, float h) {
      float f2 = 1.5F;
      float f3 = 1.2F;
      if (arg != null) {
         for (int i2 = 0; i2 < i; i2++) {
            float f4 = Math.max(f2, h * this.eqBars[i2].get());
            Draw2D.round(arg, f + i2 * (f2 + f3), g - f4 * 0.5F, f2, f4, f2 * 0.5F, ThemeManager.accent());
         }
      }

      return f + i * f2 + (i - 1) * f3;
   }

   private void updateAlerts(long l, boolean bl, float f) {
      for (int i = this.alerts.size() - 1; i >= 0; i--) {
         ToggleAlert jlo2 = this.alerts.get(i);
         boolean flag = l - jlo2.at < 1700L;
         jlo2.shown.step(!flag && bl ? 0.0F : 1.0F, f);
         if (l - jlo2.at > 140L) {
            jlo2.flip.step(jlo2.on ? 1.0F : 0.0F, f);
         }

         boolean flag2 = bl ? jlo2.shown.get() <= 0.01F : this.currentView != SoundChannel.ALERT && this.viewFade.linear() >= 1.0F;
         if (!flag && flag2) {
            this.alerts.remove(i);
         }
      }
   }

   private static float alertWidth(ToggleAlert arg) {
      return 21.1F + HudManager.HEAD.width(arg.name) + 5.0F + HudManager.VALUE.width(arg.state) + 11.0F;
   }

   private float alertsWidth(long l) {
      float f = 17.0F;

      for (ToggleAlert jlo2 : this.alerts) {
         float f2 = alertWidth(jlo2);
         f = Math.max(f, l - jlo2.at < 1700L ? f2 : f2 * jlo2.shown.get());
      }

      return f;
   }

   private float alertsHeight() {
      float f = 0.0F;

      for (ToggleAlert jlo2 : this.alerts) {
         f += jlo2.shown.get();
      }

      return Math.max(17.0F, 8.0F + f * 12.0F);
   }

   private void drawAlerts(GuiGraphics arg, float f, float g) {
      long l = System.currentTimeMillis();
      float f2 = this.alertsWidth(l);
      float f3 = 11.0F;
      float f4 = 4.0F;
      float f5 = EasingFunctions.clamp01(1.0F - Math.max(0.0F, f2 - f) / 6.0F);
      float f6 = HudManager.HEAD.capHeight() * 0.5F + 1.5F;
      int i = ThemeManager.accent();
      long l2 = 0L;

      for (ToggleAlert jlo2 : this.alerts) {
         l2 = Math.max(l2, jlo2.at);
         float f7 = jlo2.shown.get();
         float f8 = f4 + 12.0F * f7 * 0.5F;
         f4 += 12.0F * f7;
         if (!(f7 <= 0.01F)) {
            float f9 = Math.max(2.5F - (f8 - f6), f8 + f6 - (g - 2.5F));
            float f10 = f5 * EasingFunctions.clamp01(1.0F - Math.max(0.0F, f9) / 3.0F);
            if (!(f10 <= 0.01F)) {
               float f11 = EasingFunctions.outCubic(f7);
               Draw2D.pushAlpha(Math.min(1.0F, f7 * 1.4F) * f10);
               arg.pose().pushMatrix();
               arg.pose().translate(0.0F, (1.0F - f11) * 3.0F);
               float f12 = EasingFunctions.clamp01(jlo2.flip.get());
               float f13 = EasingFunctions.outBack(EasingFunctions.clamp01((float)(l - jlo2.at) / 320.0F));
               float f14 = f3 + 2.3F;
               if (f12 > 0.01F) {
                  Draw2D.circle(arg, f14, f8, 2.3F * (1.6F + 0.5F * f13), Colors.withAlpha(i, Math.round(46.0F * f12)));
               }

               Draw2D.circle(arg, f14, f8, 2.3F * Math.max(0.2F, f13), Colors.lerp(ThemeManager.textMuted, i, f12));
               float f15 = f3 + 4.6F + 5.5F;
               f15 = HudManager.HEAD.draw(arg, jlo2.name, f15, HudManager.HEAD.centerTop(f8), ThemeManager.text) + 5.0F;
               HudManager.VALUE.draw(arg, jlo2.state, f15, HudManager.VALUE.centerTop(f8), Colors.lerp(ThemeManager.textMuted, i, f12));
               arg.pose().popMatrix();
               Draw2D.popAlpha();
            }
         }
      }

      float f16 = 1.0F - EasingFunctions.clamp01((float)(l - l2) / 1700.0F);
      if (l2 > 0L && f16 > 0.0F) {
         float f17 = Math.min(g * 0.5F, ThemeManager.r(11.0F));
         float f18 = (f - f17 * 2.0F) * f16;
         Draw2D.round(arg, (f - f18) * 0.5F, g - 1.6F, f18, 0.8F, 0.4F, Colors.withAlpha(i, 110));
      }
   }

   private void drawMusic(GuiGraphics arg, float f, float g, float h) {
      MusicTrack jgd2 = this.track;
      if (jgd2 != null) {
         float f2 = 0.0F;
         float f3 = 0.0F;
         float f4 = f2 + 7.0F;
         float f5 = f3 + 7.0F;
         float f6 = Math.min(15.0F, ThemeManager.r(6.0F));
         GpuImage uok2 = this.cover;
         float f7 = 0.9F + 0.1F * EasingFunctions.outCubic(this.coverAnim.get());
         arg.pose().pushMatrix();
         arg.pose().translate(f4 + 15.0F, f5 + 15.0F);
         arg.pose().scale(f7, f7);
         Draw2D.shadow(arg, -15.0F, -13.5F, 30.0F, 30.0F, f6, 5.0F, 1879048192);
         if (uok2 != null) {
            Draw2D.image(arg, uok2.view, -15.0F, -15.0F, 30.0F, 30.0F, f6, -1);
         } else {
            Draw2D.round(arg, -15.0F, -15.0F, 30.0F, 30.0F, f6, ThemeManager.field);
            IconRenderer.draw(arg, Icons.MUSIC, 0.0F, 0.0F, 13.0F, ThemeManager.textDim);
         }

         Draw2D.outlineGradientV(arg, -15.0F, -15.0F, 30.0F, 30.0F, f6, 1.0F, 822083583, 150994943);
         arg.pose().popMatrix();
         float f8 = f4 + 30.0F + 8.0F;
         float f9 = f2 + MUSIC_VIEW_WIDTH - 8.0F;
         boolean flag = HudManager.pointer();
         float f10 = flag ? 40.0F : 17.0F;
         float f11 = f9 - f10 - 6.0F;
         drawScrollingTitle(arg, HudManager.TITLE, jgd2.title(), f8, f3 + 12.0F, f11 - f8, ThemeManager.text);
         String text2 = jgd2.artist().isEmpty() ? jgd2.source() : jgd2.artist() + "  ·  " + jgd2.source();
         HudManager.SUB.draw(arg, HudManager.SUB.ellipsize(text2, f11 - f8), f8, HudManager.SUB.centerTop(f3 + 22.0F), ThemeManager.textDim);
         float f12 = f3 + 34.0F;
         float f13 = jgd2.progress();
         String text3 = clockTime(jgd2.position());
         String text4 = jgd2.duration() > 0L ? clockTime(jgd2.duration()) : "";
         float f14 = HudManager.SMALL.width(text3);
         HudManager.SMALL.draw(arg, text3, f8, HudManager.SMALL.centerTop(f12), ThemeManager.textMuted);
         if (!text4.isEmpty()) {
            HudManager.SMALL.drawRight(arg, text4, f9, HudManager.SMALL.centerTop(f12), ThemeManager.textMuted);
            float f15 = f8 + f14 + 5.0F;
            float f16 = f9 - HudManager.SMALL.width(text4) - 5.0F - f15;
            HudListPanel.bar(arg, f15, f12 - 0.75F, f16, f13, ThemeManager.accent(), ThemeManager.accent2());
            if (f13 >= 0.0F) {
               float f17 = f15 + f16 * f13;
               Draw2D.shadow(arg, f17 - 2.0F, f12 - 1.6F, 4.0F, 4.0F, 2.0F, 1.5F, Integer.MIN_VALUE);
               Draw2D.circle(arg, f17, f12, 2.0F, -1);
            }
         }

         if (flag) {
            float f22 = f3 + 17.0F;
            this.buttonY = f22 - 6.0F;
            Icons[] vhzs = new Icons[]{Icons.PREV, jgd2.playing() ? Icons.PAUSE : Icons.PLAY, Icons.NEXT};
            float f23 = HudManager.localMouseX(this);
            float f18 = HudManager.localMouseY(this);

            for (int i = 0; i < 3; i++) {
               float f19 = f9 - 12.0F * (3 - i) - 2.0F * (2 - i);
               this.buttonX[i] = f19;
               float f20 = this.buttonHover[i].step(f23 >= f19 && f23 < f19 + 12.0F && f18 >= this.buttonY && f18 < this.buttonY + 12.0F, h);
               float f21 = 1.0F - 0.12F * this.buttonPress[i].get();
               arg.pose().pushMatrix();
               arg.pose().translate(f19 + 6.0F, f22);
               arg.pose().scale(f21, f21);
               boolean flag2 = i == 1;
               if (flag2) {
                  Draw2D.shadow(arg, -6.0F, -5.2F, 12.0F, 12.0F, 6.0F, 2.0F, 1879048192);
                  Draw2D.circle(arg, 0.0F, 0.0F, 6.0F, Colors.lerp(ThemeManager.accent(), -1, 0.12F * f20));
               } else if (f20 > 0.01F) {
                  Draw2D.circle(arg, 0.0F, 0.0F, 6.0F, Colors.withAlpha(ThemeManager.hover, Math.min(255, Math.round(Colors.alpha(ThemeManager.hover) * 3.0F * f20))));
               }

               IconRenderer.draw(
                  arg,
                  vhzs[i],
                  flag2 && !jgd2.playing() ? 0.6F : 0.0F,
                  0.0F,
                  flag2 ? 6.5F : 7.0F,
                  flag2 ? ThemeManager.onAccent() : Colors.lerp(ThemeManager.textDim, ThemeManager.text, f20)
               );
               arg.pose().popMatrix();
            }
         } else {
            this.buttonY = -100.0F;
            this.drawEqBars(arg, f9 - 6.0F - 3.6000001F, f3 + 17.0F, 4, 12.0F);
         }
      }
   }

   private static void drawScrollingTitle(GuiGraphics arg, FontFace arg2, String string, float f, float g, float h, int i) {
      float f2 = arg2.width(string);
      float f3 = arg2.centerTop(g);
      if (f2 <= h) {
         arg2.draw(arg, string, f, f3, i);
      } else {
         float f4 = 24.0F;
         float f5 = 18.0F;
         float f6 = 1.6F;
         float f7 = (f2 + f4) / f5 + f6;
         float f8 = (float)(System.nanoTime() / 1.0E9 % f7);
         float f9 = Math.max(0.0F, f8 - f6) * f5;
         Draw2D.pushScissor(arg, f, f3 - 2.0F, h, arg2.height() + 4.0F);
         arg2.draw(arg, string, f - f9, f3, i);
         arg2.draw(arg, string, f - f9 + f2 + f4, f3, i);
         Draw2D.popScissor(arg);
      }
   }

   private static String clockTime(long l) {
      return TextFormat.clock(Math.max(0L, l / 1000L));
   }

   @Override
   boolean mouseClicked(float f, float g, int i) {
      if (i == 0 && this.currentView == SoundChannel.MUSIC && !(this.buttonY < -50.0F) && !(g < this.buttonY) && !(g >= this.buttonY + 12.0F)) {
         String[] texts = new String[]{"prev", "toggle", "next"};

         for (int i2 = 0; i2 < 3; i2++) {
            if (f >= this.buttonX[i2] && f < this.buttonX[i2] + 12.0F) {
               this.buttonPress[i2].set(1.0F);
               NowPlaying.command(texts[i2]);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
