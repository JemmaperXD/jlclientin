package jldlc.modules.misc;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.FriendEntry;
import jldlc.internal.FriendList;
import jldlc.internal.BossBarAccess;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.StackWalker.Option;
import java.lang.StackWalker.StackFrame;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.AllowChat;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.ModifyGame;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BeforeRender;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;

public class NameProtect extends Module {
   private static NameProtect INSTANCE;
   private final StringSetting fakeName = this.add(new StringSetting("Fake name", "Jldlc", 16));
   private final BoolSetting friendsToo = this.add(new BoolSetting("Friends too", false));
   private final StringSetting friendName = this.add(
      new StringSetting("Friends' name", "Friend", 16)
   );
   private static boolean hooksRegistered;
   private String cachedUsername = "";
   private Pattern namePattern;
   private int friendsVersion = -1;
   private final Map<UUID, Component> savedTabNames = new HashMap<>();
   private static final StackWalker STACK_WALKER = StackWalker.getInstance(Option.RETAIN_CLASS_REFERENCE);
   private static Field[] guiFields;
   private static Field[] tabListFields;
   private static Field screenTitleField;
   private static Comparator<PlayerScoreEntry> scoreComparator;
   private static final Map<Screen, Component> savedScreenTitles = new WeakHashMap<>();

   public NameProtect() {
      super(
         "NameProtect",
         "Hides your nickname everywhere on your screen: chat, tab, scoreboard, nametags, HUD",
         Category.MISC
      );
      INSTANCE = this;
      this.friendName.visibleWhen(this.friendsToo::get);
   }

   @Override
   protected void onEnable() {
      registerHooks();
   }

   @Override
   protected void onDisable() {
      this.restoreTabNames();
   }

   private static void registerHooks() {
      if (!hooksRegistered) {
         hooksRegistered = true;

         try {
            ClientReceiveMessageEvents.MODIFY_GAME.register((ModifyGame)(arg, bl) -> protect(arg));
            ClientReceiveMessageEvents.ALLOW_CHAT.register((AllowChat)(arg, arg2, gameProfile, arg3, instant) -> {
               NameProtect nameProtect = INSTANCE;
               if (nameProtect != null && nameProtect.isEnabled() && nameProtect.containsName(arg.getString())) {
                  Minecraft client = Minecraft.getInstance();
                  Component message = arg3 == null ? arg : arg3.decorate(arg);
                  client.gui.getChat().addMessage(protect(message));
                  return false;
               } else {
                  return true;
               }
            });
         } catch (Throwable throwable2) {
            JLog.out.println("[jldlc] name protect: chat hooks unavailable: " + throwable2);
         }

         try {
            ItemTooltipCallback.EVENT.register((ItemTooltipCallback)(arg, arg2, arg3, list) -> protectTooltip(arg, list));
         } catch (Throwable throwable) {
            JLog.out
               .println("[jldlc] name protect: tooltip hook unavailable: " + throwable);
         }
      }
   }

   public static Component protect(Component arg) {
      NameProtect nameProtect = INSTANCE;
      if (nameProtect != null && nameProtect.isEnabled() && arg != null && nameProtect.containsName(arg.getString())) {
         MutableComponent message = Component.empty();
         arg.visit((arg2, string) -> {
            message.append(Component.literal(nameProtect.replaceNames(string)).setStyle(arg2));
            return Optional.empty();
         }, Style.EMPTY);
         return message;
      } else {
         return arg;
      }
   }

   public static String protect(String string) {
      NameProtect nameProtect = INSTANCE;
      return nameProtect != null && nameProtect.isEnabled() && string != null ? nameProtect.replaceNames(string) : string;
   }

   public static boolean active() {
      NameProtect nameProtect = INSTANCE;
      return nameProtect != null && nameProtect.isEnabled();
   }

   private boolean containsName(String string) {
      Pattern pattern = this.getNamePattern();
      return pattern != null && string != null && pattern.matcher(string).find();
   }

   private String replaceNames(String string) {
      Pattern pattern = this.getNamePattern();
      if (pattern != null && !string.isEmpty()) {
         Minecraft client = Minecraft.getInstance();
         String text = client.getUser() == null ? "" : client.getUser().getName();
         Matcher matcher2 = pattern.matcher(string);
         StringBuilder stringBuilder = null;

         while (matcher2.find()) {
            if (stringBuilder == null) {
               stringBuilder = new StringBuilder(string.length());
            }

            String text2 = matcher2.group();
            String text3 = text2.equalsIgnoreCase(text) ? this.fakeName.get() : this.friendName.get();
            matcher2.appendReplacement(stringBuilder, Matcher.quoteReplacement(text3));
         }

         if (stringBuilder == null) {
            return string;
         } else {
            matcher2.appendTail(stringBuilder);
            return stringBuilder.toString();
         }
      } else {
         return string;
      }
   }

   private Pattern getNamePattern() {
      Minecraft client = Minecraft.getInstance();
      String text = client.getUser() == null ? "" : client.getUser().getName();
      int i = this.friendsToo.get() ? FriendList.version() : -2;
      if (!text.equals(this.cachedUsername) || i != this.friendsVersion) {
         this.cachedUsername = text;
         this.friendsVersion = i;
         StringBuilder stringBuilder = new StringBuilder(text);
         if (this.friendsToo.get()) {
            for (FriendEntry hhc2 : FriendList.all()) {
               stringBuilder.append('|').append(hhc2.name);
            }
         }

         String text3 = stringBuilder.toString();
         StringBuilder stringBuilder2 = new StringBuilder();

         for (String text2 : text3.split("\\|")) {
            if (text2.length() >= 3) {
               if (stringBuilder2.length() > 0) {
                  stringBuilder2.append('|');
               }

               stringBuilder2.append(Pattern.quote(text2));
            }
         }

         this.namePattern = stringBuilder2.length() == 0
            ? null
            : Pattern.compile(
               "(?<![A-Za-z0-9_])(?:" + stringBuilder2 + ")(?![A-Za-z0-9_])", 2
            );
      }

      return this.namePattern;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      if (PlayNetwork != null) {
         for (PlayerInfo playerListEntry : PlayNetwork.getOnlinePlayers()) {
            String text = playerListEntry.getProfile().name();
            if (this.containsName(text)) {
               Component message = playerListEntry.getTabListDisplayName();
               if (message == null || this.containsName(message.getString())) {
                  this.savedTabNames.putIfAbsent(playerListEntry.getProfile().id(), message);
                  playerListEntry.setTabListDisplayName((Component)(message == null ? Component.literal(this.replaceNames(text)) : protect(message)));
               }
            }
         }
      }
   }

   private void restoreTabNames() {
      ClientPacketListener PlayNetwork = this.mc.getConnection();
      if (PlayNetwork != null) {
         for (PlayerInfo playerListEntry : PlayNetwork.getOnlinePlayers()) {
            if (this.savedTabNames.containsKey(playerListEntry.getProfile().id())) {
               playerListEntry.setTabListDisplayName(this.savedTabNames.get(playerListEntry.getProfile().id()));
            }
         }
      }

      this.savedTabNames.clear();
   }

   private static void protectTooltip(ItemStack arg, List<Component> list) {
      NameProtect nameProtect = INSTANCE;
      if (nameProtect != null && nameProtect.isEnabled() && !list.isEmpty()) {
         boolean flag = false;

         for (Component message : list) {
            if (message != null && nameProtect.containsName(message.getString())) {
               flag = true;
               break;
            }
         }

         if (flag && requestedExternally()) {
            for (int i = 0; i < list.size(); i++) {
               list.set(i, protect((Component)list.get(i)));
            }
         }
      }
   }

   private static boolean requestedExternally() {
      try {
         CodeSource codeSource = NameProtect.class.getProtectionDomain().getCodeSource();
         return codeSource == null ? true : STACK_WALKER.walk(stream -> {
            boolean flag = false;
            Iterator iter = stream.iterator();

            while (iter.hasNext()) {
               Class class2 = ((StackFrame)iter.next()).getDeclaringClass();
               if (class2 == ItemStack.class) {
                  flag = true;
               } else if (flag) {
                  CodeSource codeSource2 = class2.getProtectionDomain().getCodeSource();
                  return codeSource2 == null || !codeSource.getLocation().equals(codeSource2.getLocation());
               }
            }

            return true;
         });
      } catch (Throwable throwable) {
         return false;
      }
   }

   public static void attach(Screen arg) {
      try {
         ScreenEvents.beforeRender(arg).register((BeforeRender)(argx, arg2, i, j, f) -> swapScreenTitle(argx, true));
         ScreenEvents.afterRender(arg).register((AfterRender)(argx, arg2, i, j, f) -> swapScreenTitle(argx, false));
      } catch (Throwable throwable) {
      }
   }

   private static void swapScreenTitle(Screen arg, boolean bl) {
      Field field = findScreenTitleField();
      if (field != null) {
         try {
            if (!bl) {
               Component message2 = savedScreenTitles.remove(arg);
               if (message2 != null) {
                  field.set(arg, message2);
               }

               return;
            }

            NameProtect nameProtect = INSTANCE;
            Component message = (Component)field.get(arg);
            if (nameProtect != null && nameProtect.isEnabled() && message != null && nameProtect.containsName(message.getString())) {
               savedScreenTitles.put(arg, message);
               field.set(arg, protect(message));
            }
         } catch (Throwable throwable) {
         }
      }
   }

   private static Field findScreenTitleField() {
      if (screenTitleField == null) {
         for (Field field : Screen.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && field.getType() == Component.class) {
               field.setAccessible(true);
               screenTitleField = field;
               break;
            }
         }
      }

      return screenTitleField;
   }

   public static void bossBars(Minecraft arg, Runnable runnable) {
      NameProtect nameProtect = INSTANCE;
      if (nameProtect != null && nameProtect.isEnabled()) {
         IdentityHashMap<LerpingBossEvent, Component> identityHashMap = new IdentityHashMap<>();

         for (LerpingBossEvent BossBar : BossBarAccess.of(arg).values()) {
            Component message = BossBar.getName();
            if (message != null && nameProtect.containsName(message.getString())) {
               identityHashMap.put(BossBar, message);
               BossBar.setName(protect(message));
            }
         }

         try {
            runnable.run();
         } finally {
            identityHashMap.forEach(BossEvent::setName);
         }
      } else {
         runnable.run();
      }
   }

   public static void titles(Minecraft arg, Runnable runnable) {
      if (guiFields == null) {
         guiFields = findComponentFields(Gui.class);
      }

      runProtected(arg.gui, guiFields, runnable);
   }

   public static void playerList(Minecraft arg, Runnable runnable) {
      if (tabListFields == null) {
         tabListFields = findComponentFields(PlayerTabOverlay.class);
      }

      runProtected(arg.gui == null ? null : arg.gui.getTabList(), tabListFields, runnable);
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static void runProtected(Object object, Field[] fields, Runnable runnable) {
      NameProtect nameProtect = INSTANCE;
      if (nameProtect != null && nameProtect.isEnabled() && object != null && fields.length != 0) {
         Object[] objs = new Object[fields.length];

         for (int i = 0; i < fields.length; i++) {
            try {
               Component message = (Component)fields[i].get(object);
               if (message != null && nameProtect.containsName(message.getString())) {
                  objs[i] = message;
                  fields[i].set(object, protect(message));
               }
            } catch (Throwable throwable3) {
            }
         }

         boolean flag = false /* VF: Semaphore variable */;

         try {
            flag = true;
            runnable.run();
            flag = false;
         } finally {
            if (flag) {
               int i2 = 0;

               while (true) {
                  if (i2 >= fields.length) {
                     ;
                  } else {
                     if (objs[i2] != null) {
                        try {
                           fields[i2].set(object, objs[i2]);
                        } catch (Throwable throwable) {
                        }
                     }

                     i2++;
                  }
               }
            }
         }

         for (int i3 = 0; i3 < fields.length; i3++) {
            if (objs[i3] != null) {
               try {
                  fields[i3].set(object, objs[i3]);
               } catch (Throwable throwable2) {
               }
            }
         }
      } else {
         runnable.run();
      }
   }

   private static Field[] findComponentFields(Class<?> class_) {
      ArrayList list = new ArrayList();

      for (Field field : class_.getDeclaredFields()) {
         if (!Modifier.isStatic(field.getModifiers()) && field.getType() == Component.class) {
            try {
               field.setAccessible(true);
               list.add(field);
            } catch (Throwable throwable) {
            }
         }
      }

      return (Field[])list.toArray(new Field[0]);
   }

   public static boolean sidebar(GuiGraphics arg, Minecraft arg2) {
      NameProtect nameProtect = INSTANCE;
      if (nameProtect != null && nameProtect.isEnabled() && arg2.level != null && arg2.player != null) {
         Scoreboard scoreboard = arg2.level.getScoreboard();
         Objective scoreboardObjective = null;
         PlayerTeam team = scoreboard.getPlayersTeam(arg2.player.getScoreboardName());
         if (team != null) {
            DisplaySlot scoreboardDisplaySlot = DisplaySlot.teamColorToSlot(team.getColor());
            if (scoreboardDisplaySlot != null) {
               scoreboardObjective = scoreboard.getDisplayObjective(scoreboardDisplaySlot);
            }
         }

         if (scoreboardObjective == null) {
            scoreboardObjective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
         }

         if (scoreboardObjective == null) {
            return false;
         } else {
            NumberFormat numberFormat = scoreboardObjective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
            List list = scoreboard.listPlayerScores(scoreboardObjective).stream().filter(argx -> !argx.isHidden()).sorted(getScoreComparator()).limit(15L).toList();
            int i = list.size();
            Component message = scoreboardObjective.getDisplayName();
            Component[] messages = new Component[i];
            Component[] messages2 = new Component[i];
            boolean flag = nameProtect.containsName(message.getString());

            for (int i2 = 0; i2 < i; i2++) {
               PlayerScoreEntry scoreboardEntry = (PlayerScoreEntry)list.get(i2);
               messages[i2] = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(scoreboardEntry.owner()), scoreboardEntry.ownerName());
               messages2[i2] = scoreboardEntry.formatValue(numberFormat);
               flag |= nameProtect.containsName(messages[i2].getString()) || nameProtect.containsName(messages2[i2].getString());
            }

            if (!flag) {
               return false;
            } else {
               Font font = arg2.font;
               message = protect(message);
               int i12 = font.width(message);
               int i3 = i12;
               int i4 = font.width(": ");
               int[] is = new int[i];

               for (int i5 = 0; i5 < i; i5++) {
                  messages[i5] = protect(messages[i5]);
                  messages2[i5] = protect(messages2[i5]);
                  is[i5] = font.width(messages2[i5]);
                  i3 = Math.max(i3, font.width(messages[i5]) + (is[i5] > 0 ? i4 + is[i5] : 0));
               }

               arg.nextStratum();
               byte b = 9;
               int i6 = arg.guiHeight() / 2 + i * b / 3;
               int i7 = arg.guiWidth() - i3 - 3;
               int i8 = arg.guiWidth() - 3 + 2;
               int i9 = i6 - i * b;
               arg.fill(i7 - 2, i9 - b - 1, i8, i9 - 1, arg2.options.getBackgroundColor(0.4F));
               arg.fill(i7 - 2, i9 - 1, i8, i6, arg2.options.getBackgroundColor(0.3F));
               arg.drawString(font, message, i7 + i3 / 2 - i12 / 2, i9 - b, -1, false);

               for (int i10 = 0; i10 < i; i10++) {
                  int i11 = i6 - (i - i10) * b;
                  arg.drawString(font, messages[i10], i7, i11, -1, false);
                  arg.drawString(font, messages2[i10], i8 - is[i10], i11, -1, false);
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static Comparator<PlayerScoreEntry> getScoreComparator() {
      if (scoreComparator == null) {
         for (Field field : Gui.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && Comparator.class.isAssignableFrom(field.getType())) {
               try {
                  field.setAccessible(true);
                  scoreComparator = (Comparator<PlayerScoreEntry>)field.get(null);
               } catch (Throwable throwable) {
               }
               break;
            }
         }

         if (scoreComparator == null) {
            scoreComparator = Comparator.comparing(PlayerScoreEntry::value, Comparator.reverseOrder()).thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
         }
      }

      return scoreComparator;
   }

   public static void afterExtraction(LevelRenderState arg) {
      NameProtect nameProtect = INSTANCE;
      if (nameProtect != null && nameProtect.isEnabled() && arg != null) {
         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            if (entityRenderState.nameTag != null && nameProtect.containsName(entityRenderState.nameTag.getString())) {
               entityRenderState.nameTag = protect(entityRenderState.nameTag);
            }

            if (entityRenderState instanceof AvatarRenderState playerEntityRenderState && playerEntityRenderState.scoreText != null && nameProtect.containsName(playerEntityRenderState.scoreText.getString())) {
               playerEntityRenderState.scoreText = protect(playerEntityRenderState.scoreText);
            }
         }
      }
   }
}
