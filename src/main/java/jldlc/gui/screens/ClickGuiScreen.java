package jldlc.gui.screens;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.Jldlc;
import jldlc.config.ConfigManager;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.ThemeSetting;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.widgets.ActionButtonsWidget;
import jldlc.gui.widgets.KeybindSettingWidget;
import jldlc.gui.widgets.SettingWidget;
import jldlc.internal.EmergencyShutdown;
import jldlc.internal.Lifecycle;
import jldlc.internal.FriendList;
import jldlc.internal.AccentPickerWidget;
import jldlc.internal.MenuAvatars;
import jldlc.internal.ActionButtonEntry;
import jldlc.internal.ModuleCard;
import jldlc.internal.ClickGuiPage;
import jldlc.internal.GuiTab;
import jldlc.internal.PaintListWidget;
import jldlc.internal.ConfigSaveWidget;
import jldlc.internal.ConfigImportWidget;
import jldlc.internal.ConfigListWidget;
import jldlc.internal.CosmeticSlotPicker;
import jldlc.internal.EnumModePopup;
import jldlc.internal.FriendAddWidget;
import jldlc.internal.FriendListWidget;
import jldlc.internal.GlassTheme;
import jldlc.internal.MenuSettingsStore;
import jldlc.internal.CommandBinding;
import jldlc.internal.GlobalHotkeys;
import jldlc.internal.InfoRowWidget;
import jldlc.internal.TextFieldWidget;
import jldlc.internal.SetSettingPickerWindow;
import jldlc.internal.NearbyPlayersWidget;
import jldlc.internal.ClickGuiPanel;
import jldlc.internal.PartyCodeWidget;
import jldlc.internal.PartyInviteWidget;
import jldlc.internal.PartyListWidget;
import jldlc.internal.ColorPickerWidget;
import jldlc.internal.ThemeManager;
import jldlc.internal.ThemePresetPicker;
import jldlc.internal.KeybindTarget;
import jldlc.internal.UiKit;
import jldlc.internal.WallpaperGridWidget;
import jldlc.internal.WallpaperManager;
import jldlc.internal.WaypointEditorWidget;
import jldlc.internal.WaypointListWidget;
import jldlc.internal.ArmorHud;
import jldlc.internal.HudManager;
import jldlc.internal.NowPlaying;
import jldlc.internal.TargetHud;
import jldlc.internal.WatermarkHud;
import jldlc.internal.NametagRenderer;
import jldlc.internal.Colors;
import jldlc.internal.WallCompositePass;
import jldlc.internal.PanelEffects;
import jldlc.internal.FrameClock;
import jldlc.internal.LogoTextureCache;
import jldlc.internal.AnimatedLogoRenderer;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.TransitionProgress;
import jldlc.internal.FontFace;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.HiddenBrand;
import jldlc.internal.KeyCodes;
import jldlc.internal.AppLanguage;
import jldlc.internal.Localization;
import jldlc.internal.WaypointStore;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.misc.ClientSounds;
import jldlc.net.AvatarCache;
import jldlc.net.CloudStore;
import jldlc.net.PartyManager;
import jldlc.util.LoaderInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class ClickGuiScreen extends Screen {
   static final float W = 540.0F;
   static final float H = 409.0F;
   private static final float SIDEBAR_WIDTH = 136.0F;
   private static final float CONTENT_TOP = 46.0F;
   private static final float hlf = 14.0F;
   private static final float CARD_GAP = 10.0F;
   private static final float TAB_HEIGHT = 23.0F;
   private static final float TAB_SPACING = 25.0F;
   private static final float TABS_TOP = 62.0F;
   private static final float hlk = 136.0F;
   private static final float TAB_GROUP_GAP = 20.0F;
   private static final float hlm = 20.0F;
   private static int selectedTab;
   private static String selectedTabTitle;
   private static float posX = Float.NaN;
   private static float posY = Float.NaN;
   private static final Map<String, Float> tabScrolls = new HashMap<>();
   private static final Map<Module, ModuleCard> moduleCards = new IdentityHashMap<>();
   private static List<ModuleCard> themeCards;
   private static List<ModuleCard> hudCards;
   private static List<ModuleCard> configCards;
   private static List<ModuleCard> waypointCards;
   private static List<ModuleCard> friendCards;
   private static List<ModuleCard> cosmeticCards;
   private final List<GuiTab> tabs = new ArrayList<>();
   private int moduleTabCount;
   private List<ModuleCard> visibleCards = new ArrayList<>();
   private final TransitionProgress openTransition = new TransitionProgress(0.3F, 0.0F);
   private final TransitionProgress contentTransition = new TransitionProgress(0.42F, 0.0F);
   private final TransitionProgress titleTransition = new TransitionProgress(0.32F, 1.0F);
   private final TransitionProgress subtitleTransition = new TransitionProgress(0.18F, 1.0F);
   private final SmoothDamp tabSelectorDamp = new SmoothDamp(16.0F);
   private final List<SmoothDamp> tabHoverDamps = new ArrayList<>();
   private final List<SmoothDamp> tabIconDamps = new ArrayList<>();
   private final List<SmoothDamp> tabBadgeDamps = new ArrayList<>();
   private int[] tabCounts = new int[0];
   private final SmoothDamp scrollDamp = new SmoothDamp(16.0F);
   private final SmoothDamp scrollbarDamp = new SmoothDamp(8.0F);
   private final SmoothDamp toastDamp = new SmoothDamp(14.0F);
   private final SmoothDamp toastPulseDamp = new SmoothDamp(8.0F);
   private float scroll;
   private float contentHeight;
   private long lastScrollAt;
   private int tabSwitchDir;
   private String headerTitle = "";
   private String prevHeaderTitle = "";
   private String headerSubtitle = "";
   private String prevHeaderSubtitle = "";
   private boolean closing;
   private boolean closeScheduled;
   private boolean draggingWindow;
   private float dragOffsetX;
   private float dragOffsetY;
   private SettingWidget draggedWidget;
   private EnumModePopup dropdown;
   private ClickGuiPanel overlay;
   private KeybindTarget bindingTarget;
   private String bindPrompt = "";
   private int pendingModifier = -1;
   private String toastText = "";
   private Icons toastIcon = Icons.INFO;
   private boolean toastGood;
   private long toastUntil;
   private String shownHint;
   private String pendingHint;
   private static final long TOOLTIP_DELAY_MS = 350L;
   private static final float TOOLTIP_WRAP_WIDTH = 220.0F;
   private static final float hnq = 7.0F;
   private final SmoothDamp tooltipDamp = new SmoothDamp(14.0F);
   private ModuleCard hoveredCard;
   private long hoverSince;
   private ModuleCard tooltipCard;
   private ModuleCard clickedCard;
   private List<String> tooltipLines = List.of();
   private ModuleCard tooltipBuiltFor;
   private AppLanguage tooltipLanguage;
   private float tooltipMaxWidth;
   private static String lastSearch = "";
   private static final Set<ModuleCard> expandedInSearch = new HashSet<>();
   private static final int MAX_AUTO_EXPANDED = 4;
   private String search = "";
   private final TextFieldWidget searchField = new TextFieldWidget("Search", Icons.SEARCH, 24, TextFieldWidget.ANY);
   private TextFieldWidget activeField;
   private final SmoothDamp languageHoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp avatarStripDamp = new SmoothDamp(14.0F);
   private final SmoothDamp[] avatarSlotDamps = new SmoothDamp[]{new SmoothDamp(16.0F), new SmoothDamp(16.0F), new SmoothDamp(16.0F), new SmoothDamp(16.0F)};
   private long avatarStripUntil;
   private final SmoothDamp panicHoverDamp = new SmoothDamp(14.0F);
   private final SmoothDamp panicPressDamp = new SmoothDamp(9.0F);
   private final SmoothDamp panicTooltipDamp = new SmoothDamp(13.0F);
   private boolean panicHovered;
   private long lastFrame = -1L;
   private float deltaTime = 0.016666668F;
   private float scaleX = 1.0F;
   private float scaleY = 1.0F;
   private float renderX;
   private float renderY;
   private float mouseX;
   private float mouseY;
   private GpuTextureView wallpaperView;
   private static final float AVATAR_SIZE = 18.0F;
   private static final float AVATAR_SLOT_SIZE = 24.0F;
   private static final float AVATAR_SLOT_GAP = 7.0F;
   private static final float hpa = 18.0F;
   private static final int ALERT_RED = -1750963;
   private static final float hpc = 46.0F;

   public ClickGuiScreen() {
      super(Component.literal("jldlc"));
      AvatarCache.refresh();
      this.search = lastSearch;
      this.searchField.text = lastSearch;
      this.searchField.onChange = this::onSearchChange;
      this.searchField.onSubmit = () -> this.focus(null);
   }

   public static String tabKey() {
      return selectedTabTitle;
   }

   public static void setTabKey(String string) {
      selectedTabTitle = string;
   }

   public static Map<String, Float> scrolls() {
      return tabScrolls;
   }

   public static float windowX() {
      return posX;
   }

   public static float windowY() {
      return posY;
   }

   public static void setWindowPos(float f, float g) {
      posX = f;
      posY = g;
   }

   public static float contentCenterX() {
      return 0.6259259F;
   }

   public static float contentCenterY() {
      return 0.5562347F;
   }

   protected void init() {
      if (!this.tabs.isEmpty()) {
         this.clampWindowPos();
      } else {
         this.tabs.clear();
         this.tabHoverDamps.clear();
         this.tabIconDamps.clear();
         this.tabBadgeDamps.clear();

         for (Category category : Category.values()) {
            this.tabs.add(new GuiTab(category.title(), iconFor(category), category, ClickGuiPage.MODULES));
         }

         this.moduleTabCount = this.tabs.size();
         this.tabs.add(new GuiTab("Theme", Icons.THEME, null, ClickGuiPage.THEME));
         this.tabs.add(new GuiTab("HUD", Icons.LAYOUT, null, ClickGuiPage.HUD));
         this.tabs.add(new GuiTab("Configs", Icons.LAYERS, null, ClickGuiPage.CONFIGS));
         this.tabs.add(new GuiTab("Waypoints", Icons.PIN, null, ClickGuiPage.WAYPOINTS));
         this.tabs.add(new GuiTab("Friends", Icons.FRIENDS, null, ClickGuiPage.FRIENDS));
         this.tabs.add(new GuiTab("Cosmetics", Icons.CROWN, null, ClickGuiPage.COSMETICS));

         for (int i = 0; i < this.tabs.size(); i++) {
            this.tabHoverDamps.add(new SmoothDamp(16.0F));
            this.tabIconDamps.add(new SmoothDamp(7.0F));
            this.tabBadgeDamps.add(new SmoothDamp(7.0F));
         }

         this.tabCounts = new int[this.tabs.size()];
         if (selectedTabTitle != null) {
            for (int i2 = 0; i2 < this.tabs.size(); i2++) {
               if (this.tabs.get(i2).tabTitle.equals(selectedTabTitle)) {
                  selectedTab = i2;
               }
            }
         }

         selectedTab = Math.max(0, Math.min(selectedTab, this.tabs.size() - 1));
         selectedTabTitle = this.tabs.get(selectedTab).tabTitle;

         for (Module module : Jldlc.getInstance().getModuleManager().getModules()) {
            moduleCards.computeIfAbsent(module, ModuleCard::new);
         }

         if (themeCards == null) {
            initPages();
         }

         WallpaperManager.rescan();
         this.refreshCards(false);
         this.restoreScroll();
         this.tabSelectorDamp.set(this.tabY(selectedTab));
         this.clampWindowPos();
      }
   }

   private static void initPages() {
      ModuleCard hjg2 = new ModuleCard("Theme", "Presets. Glass ones let the picture through").row(new ThemePresetPicker());
      hjg2.wide = true;
      ModuleCard hjg3 = new ModuleCard("Accent", "Auto takes the theme's own. Or pick your colour")
         .row(new AccentPickerWidget())
         .settings(List.of(ThemeManager.GRADIENT))
         .row(new ColorPickerWidget().visibleWhen(() -> ThemeManager.ACCENT.is("Custom")));
      hjg3.home = 0;
      ModuleCard hjg4 = new ModuleCard(
            "Custom theme",
            "Every colour of the menu and the HUD. Editing switches to it"
         )
         .settings(List.of(ThemeManager.PAINT))
         .row(new PaintListWidget())
         .settings(ThemeManager.CUSTOM_SLIDERS)
         .row(
            new ActionButtonsWidget(
               new ActionButtonEntry("From current", Icons.LAYERS, ThemeManager::customFromCurrent),
               new ActionButtonEntry("Reset", Icons.RESET, ThemeManager::resetCustom)
            )
         );

      for (Setting setting : ThemeManager.CUSTOM_SLIDERS) {
         SettingWidget settingWidget = hjg4.rowFor(setting);
         if (settingWidget != null) {
            settingWidget.visibleWhen(() -> ThemeManager.PAINT.is("Menu"));
         }
      }

      hjg4.home = 1;
      ModuleCard hjg29 = new ModuleCard(
            "Wallpaper", "Menu background: live skies, moving photos"
         )
         .row(new WallpaperGridWidget())
         .settings(List.of(WallpaperManager.FIT, WallpaperManager.DARKEN, WallpaperManager.MOTION, WallpaperManager.PARTICLES));
      hjg29.wide = true;

      for (Setting setting2 : List.of(WallpaperManager.FIT, WallpaperManager.DARKEN, WallpaperManager.MOTION, WallpaperManager.PARTICLES)) {
         SettingWidget settingWidget2 = hjg29.rowFor(setting2);
         if (settingWidget2 != null) {
            if (setting2 == WallpaperManager.DARKEN) {
               settingWidget2.activeWhen(() -> !WallpaperManager.selected().equals("world"));
            } else if (setting2 == WallpaperManager.PARTICLES) {
               settingWidget2.activeWhen(() -> WallpaperManager.photoSelected() && WallpaperManager.MOTION.get() > 0.001);
            } else {
               settingWidget2.activeWhen(WallpaperManager::photoSelected);
            }
         }
      }

      ModuleCard hjg30 = new ModuleCard(
            "Liquid Glass",
            "Refraction over the picture and the world"
         )
         .toggle(GlassTheme.ENABLED)
         .settings(GlassTheme.OPTICS)
         .row(new ActionButtonsWidget("Reset glass", Icons.RESET, GlassTheme::resetAll));

      for (Setting setting3 : GlassTheme.LIQUID_ONLY) {
         SettingWidget settingWidget3 = hjg30.rowFor(setting3);
         if (settingWidget3 != null) {
            settingWidget3.activeWhen(GlassTheme::liquid);
         }
      }

      hjg30.home = 1;
      ModuleCard hjg31 = new ModuleCard("Glass parts", "Which parts are glass").settings(GlassTheme.TARGETS);
      hjg31.home = 1;
      ModuleCard hjg32 = new ModuleCard(
            "Interface", "Size, corners, motion, the game behind"
         )
         .settings(ThemeManager.INTERFACE);
      hjg32.home = 0;
      themeCards = List.of(hjg2, hjg3, hjg4, hjg29, hjg32, hjg30, hjg31);
      ModuleCard hjg33 = new ModuleCard(
            "HUD", "In the chat: drag parts to move, right drag to size"
         )
         .toggle(HudManager.ENABLED)
         .settings(HudManager.LOOK)
         .row(
            new ActionButtonsWidget(
               new ActionButtonEntry("Edit layout", Icons.MOVE, HudManager::openEditor),
               new ActionButtonEntry("Reset", Icons.RESET, HudManager::resetLayout)
            )
         );
      hjg33.home = 0;
      ModuleCard hjg5 = new ModuleCard(
            "Watermark", "FPS, ping, TPS, speed and position, top centre"
         )
         .toggle(HudManager.WATERMARK.enabled)
         .settings(WatermarkHud.ISLAND);
      hjg5.home = 0;
      ModuleCard hjg6 = new ModuleCard("Target", "Who you hit or look at: health, armour, hands")
         .toggle(HudManager.TARGET.enabled)
         .settings(TargetHud.OPTIONS);
      hjg6.home = 0;
      ModuleCard hjg7 = new ModuleCard(
            "Music",
            "Spotify, Yandex Music, a browser. Controls in the chat"
         )
         .toggle(WatermarkHud.MUSIC)
         .settings(WatermarkHud.MUSIC_SETTINGS)
         .row(new InfoRowWidget("Now", NowPlaying::summary))
         .row(
            new ActionButtonsWidget(
               new ActionButtonEntry("", Icons.PREV, () -> NowPlaying.command("prev")),
               new ActionButtonEntry("Play / Pause", Icons.PLAY, () -> NowPlaying.command("toggle")),
               new ActionButtonEntry("", Icons.NEXT, () -> NowPlaying.command("next"))
            )
         );
      hjg7.home = 1;
      ModuleCard hjg8 = new ModuleCard("Potions", "Active effects and time left")
         .toggle(HudManager.POTIONS.enabled)
         .settings(HudManager.POTIONS.settings());
      hjg8.home = 1;
      ModuleCard hjg9 = new ModuleCard(
            "Keybinds", "Modules with a key. Middle click a module to bind"
         )
         .toggle(HudManager.KEYBINDS.enabled)
         .settings(HudManager.KEYBINDS.settings());
      hjg9.home = 1;
      ModuleCard hjg10 = new ModuleCard("Cooldowns", "Pearls, chorus, wind charges")
         .toggle(HudManager.COOLDOWNS.enabled);
      hjg10.home = 1;
      ModuleCard hjg11 = new ModuleCard(
            "Items", "ServerHelper item keys: item, count, cooldown, key"
         )
         .toggle(HudManager.ITEMS.enabled);
      hjg11.home = 1;
      ModuleCard hjg12 = new ModuleCard("Armor", "Your armour and how much of it is left")
         .toggle(HudManager.ARMOR.enabled)
         .settings(ArmorHud.OPTIONS);
      hjg12.home = 0;
      hudCards = List.of(hjg33, hjg5, hjg6, hjg7, hjg8, hjg9, hjg10, hjg11, hjg12);
      ConfigSaveWidget hur2 = new ConfigSaveWidget();
      ModuleCard hjg13 = new ModuleCard(
            "Configs",
            "Modules, settings and binds. Share one with a code"
         )
         .row(hur2)
         .row(new ConfigImportWidget())
         .row(new ConfigListWidget(hur2));
      hjg13.wide = true;
      KeybindTarget irk2 = new KeybindTarget("Menu", () -> Jldlc.getInstance().getOpenGuiKey(), i -> Jldlc.getInstance().setOpenGuiKey(i), false);
      ModuleCard hjg14 = new ModuleCard(
            "Options",
            "Auto-save writes the active config when the menu closes"
         )
         .settings(List.of(ConfigManager.AUTO_SAVE, ConfigManager.LOAD_ON_START))
         .row(new KeybindSettingWidget("Menu key", irk2));
      hjg14.home = 0;
      ModuleCard hjg15 = new ModuleCard("Cloud", "Saved to your account, nothing stored on this PC")
         .row(
            new InfoRowWidget(
               "Active",
               () -> ConfigManager.active() != null ? ConfigManager.active() : Localization.t("none")
            )
         )
         .row(new InfoRowWidget("Saved", () -> String.valueOf(ConfigManager.list().size())))
         .row(
            new InfoRowWidget(
               "Status",
               () -> CloudStore.online()
                  ? Localization.s("synced", "в облаке")
                  : Localization.s("offline", "оффлайн")
            )
         )
         .row(new ActionButtonsWidget(new ActionButtonEntry("Sync now", Icons.FOLDER, ClickGuiScreen::syncCloud)));
      hjg15.home = 1;
      ModuleCard hjg16 = new ModuleCard(
         "Hotkeys",
         "Client functions on keys. One key can run many things"
      );

      for (CommandBinding hzq2 : GlobalHotkeys.ALL) {
         hjg16.row(new KeybindSettingWidget(hzq2.name, hzq2.bind));
      }

      hjg16.home = 0;
      configCards = List.of(hjg13, hjg14, hjg15, hjg16);
      WaypointEditorWidget iui2 = new WaypointEditorWidget();
      ModuleCard hjg34 = new ModuleCard(
            "New waypoint",
            "Coordinates or Here. Tab moves, Enter adds"
         )
         .row(iui2);
      hjg34.home = 0;
      ModuleCard hjg17 = new ModuleCard("Display", "Markers in the world").toggle(WaypointStore.ENABLED).settings(WaypointStore.DISPLAY);
      hjg17.home = 0;
      ModuleCard hjg18 = new ModuleCard("Waypoints", "This world. Click one to edit").row(new WaypointListWidget(iui2));
      hjg18.home = 1;
      waypointCards = List.of(hjg34, hjg17, hjg18);
      ModuleCard hjg19 = new ModuleCard(
            "Add friend",
            "By name. Or middle click a player in the world"
         )
         .row(new FriendAddWidget());
      hjg19.home = 0;
      ModuleCard hjg20 = new ModuleCard(
            "Nearby", "Players around you. Click one to add or remove"
         )
         .row(new NearbyPlayersWidget());
      hjg20.home = 0;
      ModuleCard hjg21 = new ModuleCard(
            "Click friend",
            "The friend key adds or removes the player you aim at. Off: it does nothing"
         )
         .toggle(FriendList.CLICK)
         .settings(FriendList.CLICK_OPTIONS)
         .row(new KeybindSettingWidget("Friend key", GlobalHotkeys.friendKey().bind))
         .unfolded();
      hjg21.home = 0;
      ModuleCard hjg22 = new ModuleCard("Options", "Combat modules never go for friends")
         .settings(FriendList.OPTIONS);
      hjg22.home = 0;
      ModuleCard hjg23 = new ModuleCard("Friends", "Everywhere, by name. Hover one to remove it")
         .row(new FriendListWidget());
      hjg23.home = 1;
      ModuleCard hjg24 = new ModuleCard(
            "Party", "Your code: send it to a friend. Or invite theirs"
         )
         .toggle(PartyManager.ENABLED)
         .row(new PartyCodeWidget())
         .row(new PartyInviteWidget());
      hjg24.home = 0;
      ModuleCard hjg25 = new ModuleCard(
            "Party members", "Invites and who is in. Marks: the mark key"
         )
         .row(new PartyListWidget());
      hjg25.home = 1;
      ModuleCard hjg26 = new ModuleCard(
            "Party settings",
            "Marks. Double press: danger. Everything is end-to-end encrypted"
         )
         .settings(PartyManager.OPTIONS)
         .row(new KeybindSettingWidget("Mark key", GlobalHotkeys.partyMarkKey().bind));
      hjg26.home = 1;
      friendCards = List.of(hjg24, hjg19, hjg21, hjg20, hjg22, hjg25, hjg23, hjg26);
      ModuleCard hjg27 = new ModuleCard(
            "Cosmetics",
            "Wings, pets, hats, backpacks and capes. Seen in F5, in the inventory and by your party"
         )
         .toggle(Cosmetics.ENABLED)
         .settings(Cosmetics.OPTIONS)
         .row(new ActionButtonsWidget("Take everything off", Icons.RESET, Cosmetics::clearAll))
         .unfolded();
      hjg27.wide = true;
      ArrayList list2 = new ArrayList();
      list2.add(hjg27);
      String[][] texts = new String[][]{
         {
               "avatar",
               "Avatars",
               "Replaces your whole player model: animations, physics and particles"
         },
         {
               "wings",
               "Wings",
               "Click to put on, click again to take off"
         },
         {
               "pet",
               "Pets",
               "By your shoulder, or running after you on the ground: Pet mode above"
         },
         {"hat", "Hats", "On your head, turns with it"},
         {
               "face",
               "Glasses",
               "On your face, worn together with any hat"
         },
         {
               "back",
               "Backpacks",
               "On your back, with wings or without"
         },
         {
               "cape",
               "Capes",
               "Animated and live video capes, replace your own cape while worn"
         }
      };

      for (String[] texts2 : texts) {
         ModuleCard hjg28 = new ModuleCard(texts2[1], texts2[2]).row(new CosmeticSlotPicker(texts2[0])).unfolded();
         hjg28.wide = true;
         list2.add(hjg28);
      }

      cosmeticCards = List.copyOf(list2);
   }

   private static void syncCloud() {
      if (!Lifecycle.isStopping()) {
         Lifecycle.startThread("jldlc cloud sync", CloudStore::flushNow);
      }
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static Icons iconFor(Category category) {
      return switch (category) {
         case COMBAT -> Icons.COMBAT;
         case MOVEMENT -> Icons.MOVEMENT;
         case PLAYER -> Icons.PLAYER;
         case RENDER -> Icons.RENDER;
         case MISC -> Icons.MISC;
      };
   }

   private static int enabledCount(Category category) {
      int i = 0;

      for (Module module : Jldlc.getInstance().getModuleManager().getModules()) {
         if (module.isEnabled() && !module.isHidden() && (category == null || module.getCategory() == category)) {
            i++;
         }
      }

      return i;
   }

   private float fitScale() {
      float f = Math.min((this.width - 16.0F) / 540.0F, (this.height - 16.0F) / 409.0F);
      return Math.max(0.3F, Math.min((float)ThemeManager.SCALE.get(), f));
   }

   private void clampWindowPos() {
      if (this.width >= 64 && this.height >= 64) {
         float f = this.fitScale();
         float f2 = 540.0F * f;
         float f3 = 409.0F * f;
         if (Float.isNaN(posX) || Float.isNaN(posY)) {
            posX = (this.width - f2) * 0.5F;
            posY = (this.height - f3) * 0.5F;
         }

         posX = Math.max(60.0F - f2, Math.min(this.width - 60.0F, posX));
         posY = Math.max(0.0F, Math.min(this.height - 30.0F, posY));
      }
   }

   private static List<Module> sortedModules(List<Module> list) {
      ArrayList<Module> list2 = new ArrayList<>(list);
      list2.removeIf(Module::isHidden);
      list2.sort(Comparator.comparing(module -> module.getName().toLowerCase(Locale.ROOT)));
      return list2;
   }

   private List<ModuleCard> cardsForTab(GuiTab arg) {
      return (List<ModuleCard>)(switch (arg.tabPage) {
         case MODULES -> {
            ArrayList list = new ArrayList();

            for (Module module : sortedModules(Jldlc.getInstance().getModuleManager().getByCategory(arg.tabCategory))) {
               list.add(moduleCards.get(module));
            }

            yield list;
         }
         case THEME -> themeCards;
         case HUD -> hudCards;
         case CONFIGS -> configCards;
         case WAYPOINTS -> waypointCards;
         case FRIENDS -> friendCards;
         case COSMETICS -> cosmeticCards;
      });
   }

   private void refreshCards(boolean bl) {
      ArrayList list = new ArrayList();
      HashSet set2 = new HashSet();
      if (!this.search.isEmpty()) {
         String text = this.search.trim();
         ArrayList list2 = new ArrayList();

         for (Module module : sortedModules(Jldlc.getInstance().getModuleManager().getModules())) {
            list2.add(moduleCards.get(module));
         }

         for (List list3 : List.of(themeCards, hudCards, configCards, waypointCards, friendCards, cosmeticCards)) {
            list2.addAll(list3);
         }

         HashMap map = new HashMap();

         for (ModuleCard hjg2 : (Iterable<ModuleCard>)(list2)) {
            int i = searchScore(hjg2, text);
            if (i > 0) {
               list.add(hjg2);
               map.put(hjg2, i);
               if (i <= 60 && i > 40 && (hjg2.isCollapsed() || expandedInSearch.contains(hjg2))) {
                  set2.add(hjg2);
               }
            }
         }

         if (set2.size() > 4) {
            set2.clear();
         }

         list.sort(Comparator.comparingInt(arg -> -(Integer)map.get(arg)));
      } else {
         list.addAll(this.cardsForTab(this.tabs.get(selectedTab)));
      }

      for (ModuleCard hjg3 : expandedInSearch) {
         if (!set2.contains(hjg3)) {
            hjg3.setCollapsed(true);
         }
      }

      for (ModuleCard hjg4 : (Iterable<ModuleCard>)(set2)) {
         hjg4.setCollapsed(false);
      }

      expandedInSearch.clear();
      expandedInSearch.addAll(set2);
      boolean flag = !list.equals(this.visibleCards);
      this.visibleCards = list;
      this.layoutColumns();
      if (flag && bl) {
         this.contentTransition.restart();
         this.scroll = 0.0F;
         this.scrollDamp.set(0.0F);
      }
   }

   private static int searchScore(ModuleCard arg, String string) {
      StringBuilder stringBuilder = new StringBuilder();
      if (arg.module != null) {
         stringBuilder.append(Localization.both(arg.module.getCategory().title()));
      }

      for (SettingWidget settingWidget : arg.rows) {
         if (settingWidget.setting != null && !(settingWidget.targetHeight() <= 0.0F)) {
            stringBuilder.append(' ').append(Localization.both(settingWidget.setting.getName()));
            if (settingWidget.setting instanceof EnumSetting enumSetting && !(settingWidget.setting instanceof ThemeSetting)) {
               for (String text : enumSetting.getModes()) {
                  stringBuilder.append(' ').append(Localization.both(text));
               }
            }
         }
      }

      String text2 = arg.module != null ? arg.module.getName() : arg.title;
      String text3 = arg.module != null ? Localization.aliases(text2) : null;
      return Localization.score(string, Localization.names(text2), text3, stringBuilder.toString(), arg.searchDescription());
   }

   private void layoutColumns() {
      boolean flag = this.search.isEmpty() && this.tabs.get(selectedTab).tabPage != ClickGuiPage.MODULES;
      if (flag) {
         for (ModuleCard hjg3 : this.visibleCards) {
            hjg3.column = Math.max(0, hjg3.home);
         }
      } else {
         int i = this.visibleCards.size();
         float f = 0.0F;

         for (ModuleCard hjg2 : this.visibleCards) {
            f += hjg2.targetHeight() + 10.0F;
         }

         int i3 = i;
         float f4 = 0.0F;
         float f2 = Float.MAX_VALUE;

         for (int i2 = 0; i2 <= i; i2++) {
            float f3 = Math.max(f4, f - f4);
            if (f3 <= f2 + 0.01F) {
               f2 = f3;
               i3 = i2;
            }

            if (i2 < i) {
               f4 += this.visibleCards.get(i2).targetHeight() + 10.0F;
            }
         }

         for (int i4 = 0; i4 < i; i4++) {
            this.visibleCards.get(i4).column = i4 < i3 ? 0 : 1;
         }
      }
   }

   private void saveScroll() {
      if (this.search.isEmpty() && !this.tabs.isEmpty()) {
         tabScrolls.put(this.tabs.get(selectedTab).tabTitle, this.scroll);
      }
   }

   private void restoreScroll() {
      float f = tabScrolls.getOrDefault(this.tabs.get(selectedTab).tabTitle, 0.0F);
      this.scroll = f;
      this.scrollDamp.set(f);
   }

   public boolean canHover() {
      return !this.closing && !this.dropdownOpen() && !this.draggingWindow && this.draggedWidget == null && this.bindingTarget == null;
   }

   private boolean dropdownOpen() {
      return this.dropdown != null && !this.dropdown.closing();
   }

   public boolean isDragging(SettingWidget settingWidget) {
      return this.draggedWidget == settingWidget;
   }

   public void startDrag(SettingWidget settingWidget) {
      this.draggedWidget = settingWidget;
   }

   public boolean isDropdownFor(EnumSetting enumSetting) {
      return this.dropdown != null && !this.dropdown.closing() && this.dropdown.mode == enumSetting;
   }

   public void openDropdown(EnumSetting enumSetting, float f, float g, float h, float i) {
      this.dropdown = new EnumModePopup(enumSetting, f, g, h, i, 403.0F);
   }

   public void openPicker(SetSetting setSetting) {
      this.dropdown = null;
      SetSettingPickerWindow ibf2 = new SetSettingPickerWindow(setSetting, 540.0F, 409.0F);
      this.overlay = ibf2;
      this.focus(ibf2.search);
   }

   public void openOverlay(ClickGuiPanel arg) {
      this.dropdown = null;
      this.overlay = arg;
      this.focus(arg.field());
   }

   private boolean overlayOpen() {
      return this.overlay != null && !this.overlay.closing();
   }

   public KeybindTarget binding() {
      return this.bindingTarget;
   }

   public void startBinding(KeybindTarget arg) {
      this.bindingTarget = arg;
      this.pendingModifier = -1;
      this.focus(null);
      this.bindPrompt = (
            arg.clearable()
               ? Localization.s(
                  "Press a key (Ctrl / Shift / Alt + key works) or mouse button for ",
                  "Нажмите кнопку (можно Ctrl / Shift / Alt + кнопка) или кнопку мыши для "
               )
               : Localization.s("Press a key for ", "Нажмите кнопку для ")
         )
         + Localization.t(arg.name())
         + (
            arg.clearable()
               ? Localization.s("  ·  Esc clears", "  ·  Esc — сбросить")
               : Localization.s("  ·  Esc cancels", "  ·  Esc — отмена")
         );
   }

   private void finishBinding(int i) {
      this.bindingTarget.set(i);
      List list = this.bindingTarget.clearable() ? GlobalHotkeys.boundTo(i, this.bindingTarget.name()) : List.of();
      if (!list.isEmpty()) {
         this.toast(
            UiKit.keyName(i)
               + Localization.s(" also runs ", " также запускает ")
               + String.join(", ", list),
            Icons.KEYBOARD,
            false
         );
      }

      this.bindingTarget = null;
   }

   public TextFieldWidget focusedField() {
      return this.activeField;
   }

   public boolean typing() {
      return this.activeField != null || this.bindingTarget != null;
   }

   public void focus(TextFieldWidget arg) {
      this.activeField = arg;
      if (arg != null) {
         arg.focusGained();
      }
   }

   public void toast(String string, Icons arg, boolean bl) {
      this.toastText = string;
      this.toastIcon = arg;
      this.toastGood = bl;
      this.toastUntil = System.currentTimeMillis() + (bl ? 3200L : 2200L);
      this.toastPulseDamp.set(1.0F);
   }

   public void hint(String string) {
      this.pendingHint = string;
   }

   private void updateFrame(GuiGraphics arg) {
      FrameClock.observe(arg);
      if (FrameClock.frame() != this.lastFrame) {
         this.lastFrame = FrameClock.frame();
         this.deltaTime = FrameClock.delta() * (float)ThemeManager.ANIMATION.get();
         this.shownHint = this.pendingHint;
         this.pendingHint = null;
         ThemeManager.update(this.deltaTime);
         this.openTransition.update(this.deltaTime);
         this.contentTransition.update(this.deltaTime);
         this.titleTransition.update(this.deltaTime);
         this.subtitleTransition.update(this.deltaTime);
         if (this.dropdown != null && this.dropdown.gone()) {
            this.dropdown = null;
         }

         if (this.overlay != null && this.overlay.gone()) {
            if (this.activeField == this.overlay.field()) {
               this.activeField = null;
            }

            this.overlay = null;
         }

         if (this.closing && this.openTransition.finished() && !this.closeScheduled && this.minecraft != null) {
            this.closeScheduled = true;
            this.minecraft.schedule(() -> this.onClose());
         }
      }
   }

   private float openProgress() {
      float f = this.openTransition.linear();
      return this.closing ? EasingFunctions.outCubic(f) : EasingFunctions.outQuint(f);
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      this.updateFrame(arg);
      float f2 = this.openProgress();
      float f3 = (float)ThemeManager.DIM.get();
      if (this.minecraft != null && this.minecraft.level != null) {
         this.updateWindowTransform();
         float f4 = Math.max(1, this.minecraft.getWindow().getGuiScale());
         float f5 = this.fitScale();
         this.wallpaperView = WallpaperManager.frame(Math.round(540.0F * f5 * f4), Math.round(409.0F * f5 * f4));
         GpuTextureView gpuTextureView = null;
         if (this.wallpaperView != null) {
            gpuTextureView = WallCompositePass.worldWith(
               this.wallpaperView, this.renderX * f4, this.renderY * f4, (this.renderX + 540.0F * this.scaleX) * f4, (this.renderY + 409.0F * this.scaleY) * f4, f2, ThemeManager.photoTone()
            );
         }

         GlassTheme.capture(arg, ThemeManager.BG_BLUR.getInt(), f2, gpuTextureView);
         Draw2D.gradientV(
            arg,
            0.0F,
            0.0F,
            this.width,
            this.height,
            0.0F,
            Colors.withAlpha(0, (int)(255.0F * f3 * 0.65F * f2)),
            Colors.withAlpha(0, (int)(255.0F * f3 * f2))
         );
         NametagRenderer.renderInMenu(arg);
         HudManager.renderInMenu(arg, this.search.isEmpty() && this.tabs.get(selectedTab).tabPage == ClickGuiPage.HUD);
      } else {
         this.wallpaperView = null;
         GlassTheme.skip();
         this.renderPanorama(arg, f);
         if (ThemeManager.BG_BLUR.getInt() > 0) {
            arg.blurBeforeThisStratum();
         }

         Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, Colors.withAlpha(0, (int)(255.0F * Math.max(0.3F, f3) * f2)));
      }
   }

   private void updateWindowTransform() {
      float f = this.openProgress();
      float f2 = this.fitScale();
      this.scaleX = f2 * (0.95F + 0.05F * f);
      this.scaleY = this.scaleX * (0.93F + 0.07F * f);
      float f3 = posX + 540.0F * f2 * 0.5F;
      float f4 = posY + 409.0F * f2 * 0.5F + (1.0F - f) * 10.0F;
      this.renderX = f3 - 270.0F * this.scaleX;
      this.renderY = f4 - 204.5F * this.scaleY;
      if (f >= 0.999F && f2 == 1.0F && this.minecraft != null) {
         float f5 = Math.max(1, this.minecraft.getWindow().getGuiScale());
         this.renderX = Math.round(this.renderX * f5) / f5;
         this.renderY = Math.round(this.renderY * f5) / f5;
      }
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      this.updateFrame(arg);
      float f2 = this.openProgress();
      float f3 = this.fitScale();
      this.updateWindowTransform();
      this.mouseX = this.localX(i);
      this.mouseY = this.localY(j);
      FontFace.setRenderScale(f3);
      arg.pose().pushMatrix();
      arg.pose().translate(this.renderX, this.renderY);
      arg.pose().scale(this.scaleX, this.scaleY);
      Draw2D.pushAlpha(f2);

      try {
         this.renderWindow(arg);
      } finally {
         Draw2D.popAlpha();
         arg.pose().popMatrix();
         FontFace.setRenderScale(1.0F);
      }
   }

   private float localX(double d) {
      return (float)((d - this.renderX) / this.scaleX);
   }

   private float localY(double d) {
      return (float)((d - this.renderY) / this.scaleY);
   }

   private void renderWindow(GuiGraphics arg) {
      float f = this.overlay != null ? -10000.0F : this.mouseX;
      float f2 = this.overlay != null ? -10000.0F : this.mouseY;
      float f3 = ThemeManager.r(12.0F);
      float f4 = ThemeManager.lightness();
      float f5 = 2.5F + 1.5F * this.openProgress();
      Draw2D.shadow(arg, 0.0F, 2.0F, 540.0F, 409.0F, f3, 4.0F, Colors.withAlpha(0, Math.round(90.0F - 50.0F * f4)));
      Draw2D.shadow(arg, 0.0F, 4.0F + 3.0F * f5, 540.0F, 409.0F, f3, 12.0F + 6.0F * f5, ThemeManager.shadow);
      boolean flag;
      if (this.wallpaperView != null) {
         Draw2D.image(arg, this.wallpaperView, 0.0F, 0.0F, 540.0F, 409.0F, f3, ThemeManager.photoTone());
         Draw2D.round(arg, 0.0F, 0.0F, 540.0F, 409.0F, f3, GlassTheme.tint(ThemeManager.window, ThemeManager.photoDarken()));
         Draw2D.round(arg, 0.0F, 0.0F, 136.0F, 409.0F, f3, 0.0F, 0.0F, f3, GlassTheme.tint(ThemeManager.window, 0.4F));
         flag = false;
      } else {
         flag = GlassTheme.surface(
            arg, 0.0F, 0.0F, 540.0F, 409.0F, f3, GlassTheme.tint(ThemeManager.window, ThemeManager.windowTint()), Colors.withAlpha(ThemeManager.window, 255), (float)GlassTheme.EDGE.get(), GlassTheme.WINDOW
         );
      }

      Draw2D.round(arg, 0.0F, 0.0F, 136.0F, 409.0F, f3, 0.0F, 0.0F, f3, ThemeManager.panel);
      Draw2D.rect(arg, 136.0F, 0.0F, 1.0F, 409.0F, ThemeManager.divider);
      PanelEffects.sheen(arg, 0.0F, 0.0F, 540.0F, 90.0F, f3, 0.8F * (1.0F - 0.7F * f4));
      if (!flag || !GlassTheme.liquid()) {
         Draw2D.outline(arg, 0.0F, 0.0F, 540.0F, 409.0F, f3, 1.0F, !flag && this.wallpaperView == null ? ThemeManager.stroke : Colors.withAlpha(16777215, 24));
      }

      PanelEffects.rim(arg, 0.0F, 0.0F, 540.0F, 409.0F, f3, f4, 1.1F);
      this.renderSidebar(arg, f, f2);
      this.renderHeader(arg, f, f2);
      this.renderCards(arg, f, f2);
      this.renderTooltip(arg, f, f2);
      if (this.dropdown != null) {
         this.dropdown.render(arg, f, f2, this.deltaTime);
      }

      this.renderAvatarStrip(arg, f, f2);
      this.renderPanicTooltip(arg);
      if (this.overlay != null) {
         this.overlay.render(arg, this, this.mouseX, this.mouseY, this.deltaTime, 540.0F, 409.0F);
      }

      this.renderToast(arg);
   }

   private float tabY(int i) {
      return i < this.moduleTabCount ? 62.0F + i * 25.0F : this.extraTabsTop() + (i - this.moduleTabCount) * 25.0F;
   }

   private float extraTabsTop() {
      return 62.0F + this.moduleTabCount * 25.0F + 20.0F;
   }

   private void renderSidebar(GuiGraphics arg, float f, float g) {
      float f2 = 24.0F;
      float f3 = 19.0F;
      if (!AnimatedLogoRenderer.draw(arg, 13.0F, f2 - f3 * 0.5F, f3, ThemeManager.isLight(), -1) && !LogoTextureCache.draw(arg, 15.0F, f2 - 8.5F, 17.0F, -1)) {
         IconRenderer.draw(arg, Icons.LOGO, 23.0F, f2, 13.0F, ThemeManager.accent());
      }

      UiKit.LOGO.draw(arg, UiKit.LOGO.ellipsize(HiddenBrand.get(), 94.0F), 35.0F, UiKit.LOGO.centerTop(f2), ThemeManager.text);
      Draw2D.rect(arg, 16.0F, this.extraTabsTop() - 11.0F, 104.0F, 1.0F, ThemeManager.divider);
      boolean flag = !this.search.isEmpty();
      float f4 = this.tabSelectorDamp.step(this.tabY(selectedTab), this.deltaTime);
      float f5 = 120.0F;
      float f6 = ThemeManager.r(6.0F);
      Draw2D.pushAlpha(flag ? 0.35F : 1.0F);
      float f7 = ThemeManager.lightness();
      PanelEffects.shadow(arg, 8.0F, f4, f5, 23.0F, f6, 0.9F, f7);
      boolean flag2 = GlassTheme.surface(
         arg,
         8.0F,
         f4,
         f5,
         23.0F,
         f6,
         GlassTheme.tint(ThemeManager.window, Math.min(0.92F, ThemeManager.windowTint() * 0.85F)),
         Colors.lerp(ThemeManager.fieldHover, -1, 0.9F * f7),
         11.5F,
         GlassTheme.TABS
      );
      if (flag2) {
         int i = Colors.withAlpha(Colors.lerp(-1, ThemeManager.accent(), 0.5F), 24);
         Draw2D.round(arg, 8.0F, f4, f5, 23.0F, f6, Colors.lerp(i, -2130706433, f7));
      }

      PanelEffects.sheen(arg, 8.0F, f4, f5, 23.0F, f6, 1.4F * (1.0F - 0.7F * f7));
      PanelEffects.rim(arg, 8.0F, f4, f5, 23.0F, f6, f7, 1.2F);
      Draw2D.round(arg, 8.0F, f4 + 11.5F - 4.0F, 2.0F, 8.0F, 1.0F, ThemeManager.accent());
      Draw2D.popAlpha();
      float f16 = this.openTransition.linear();

      for (int i2 = 0; i2 < this.tabs.size(); i2++) {
         GuiTab hkv2 = this.tabs.get(i2);
         float f8 = this.tabY(i2);
         float f9 = EasingFunctions.outCubic((f16 * 1.5F - i2 * 0.045F) / 0.55F);
         boolean flag3 = this.canHover() && UiKit.inside(f, g, 8.0F, f8, f5, 23.0F);
         float f10 = this.tabHoverDamps.get(i2).step(flag3, this.deltaTime);
         float f11 = i2 == selectedTab && !flag ? 1.0F : 0.0F;
         Draw2D.pushAlpha(f9);
         arg.pose().pushMatrix();
         arg.pose().translate(-(1.0F - f9) * 10.0F, 0.0F);
         if (f10 > 0.01F && f11 < 1.0F) {
            Draw2D.round(arg, 8.0F, f8, f5, 23.0F, f6, Colors.withAlpha(ThemeManager.hover, Math.round(Colors.alpha(ThemeManager.hover) * f10)));
         }

         float f12 = f8 + 11.5F;
         float f13 = this.tabIconDamps.get(i2).step(0.0F, this.deltaTime);
         int i3 = Colors.lerp(Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, f10), ThemeManager.text, f11);
         IconRenderer.draw(arg, hkv2.tabIcon, 25.0F + f10 * 0.5F, f12, 9.5F * (1.0F + 0.2F * f13), i3);
         UiKit.TAB.draw(arg, Localization.t(hkv2.tabTitle), 37.0F + f10 * 1.5F, UiKit.TAB.centerTop(f12), Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f11, f10)));
         int i4 = hkv2.tabCategory != null
            ? enabledCount(hkv2.tabCategory)
            : (
               hkv2.tabPage == ClickGuiPage.WAYPOINTS
                  ? WaypointStore.inWorld().size()
                  : (
                     hkv2.tabPage == ClickGuiPage.FRIENDS
                        ? FriendList.all().size()
                        : (hkv2.tabPage == ClickGuiPage.HUD ? HudManager.enabledCount() : (hkv2.tabPage == ClickGuiPage.COSMETICS ? Cosmetics.wornCount() : 0))
                  )
            );
         if (i4 != this.tabCounts[i2]) {
            this.tabCounts[i2] = i4;
            this.tabBadgeDamps.get(i2).set(1.0F);
         }

         float f14 = this.tabBadgeDamps.get(i2).step(0.0F, this.deltaTime);
         if (i4 > 0) {
            String text2 = String.valueOf(i4);
            float f15 = 1.0F + 0.25F * f14;
            arg.pose().pushMatrix();
            arg.pose().translate(116.0F, f12);
            arg.pose().scale(f15, f15);
            UiKit.SMALL.drawCentered(arg, text2, 0.0F, UiKit.SMALL.centerTop(0.0F), Colors.lerp(ThemeManager.textMuted, ThemeManager.text, Math.max(f14, f11 * 0.6F)));
            arg.pose().popMatrix();
         }

         arg.pose().popMatrix();
         Draw2D.popAlpha();
      }

      this.renderUserBlock(arg, f, g);
   }

   private float userBlockTop() {
      return 365.0F;
   }

   private float avatarX() {
      return 26.0F;
   }

   private float avatarY() {
      return this.userBlockTop() + 22.0F;
   }

   private float avatarStripX() {
      return 12.0F;
   }

   private float avatarStripWidth() {
      return MenuAvatars.SLOTS.length * 24.0F + (MenuAvatars.SLOTS.length - 1) * 7.0F + 16.0F;
   }

   private float avatarStripY() {
      return this.userBlockTop() - 24.0F - 20.0F;
   }

   private float avatarSlotX(int i) {
      return this.avatarStripX() + 8.0F + i * 31.0F;
   }

   private boolean overAvatar(float f, float g) {
      return UiKit.inside(f, g, this.avatarX() - 9.0F - 3.0F, this.avatarY() - 9.0F - 3.0F, 24.0F, 24.0F);
   }

   private boolean overAvatarStrip(float f, float g) {
      return UiKit.inside(f, g, this.avatarStripX(), this.avatarStripY(), this.avatarStripWidth(), 40.0F);
   }

   private void renderUserBlock(GuiGraphics arg, float f, float g) {
      float f2 = this.userBlockTop();
      Draw2D.rect(arg, 14.0F, f2, 108.0F, 1.0F, ThemeManager.divider);
      long l = LoaderInfo.uid();
      String text4 = l > 0L ? "UID " + l : "JldlcUser";
      float f3 = this.avatarX();
      float f4 = this.avatarY();
      float f5 = this.avatarStripDamp.get();
      float f6 = 18.0F + 1.5F * f5;
      float f7 = f6 * 0.5F;
      PanelEffects.shadow(arg, f3 - f6 * 0.5F, f4 - f6 * 0.5F, f6, f6, f7, 0.6F + 0.4F * f5, ThemeManager.lightness());
      if (!MenuAvatars.draw(arg, MenuAvatars.selected(), f3 - f6 * 0.5F, f4 - f6 * 0.5F, f6, 19.5F)) {
         Draw2D.round(arg, f3 - f6 * 0.5F, f4 - f6 * 0.5F, f6, f6, f7, ThemeManager.field);
      }

      Draw2D.circleOutline(arg, f3, f4, f6 * 0.5F, 1.0F, Colors.lerp(889192447, ThemeManager.accent(200), f5));
      float f8 = this.panicX() - 9.0F - 5.0F - 41.0F;
      UiKit.SUBTITLE.draw(arg, UiKit.SUBTITLE.ellipsize(text4, f8), 41.0F, UiKit.SUBTITLE.centerTop(f4 + 5.0F), ThemeManager.textMuted);
      this.renderPanicButton(arg, f, g);
   }

   private float panicX() {
      return 113.0F;
   }

   private boolean overPanic(float f, float g) {
      return UiKit.inside(f, g, this.panicX() - 9.0F - 2.0F, this.avatarY() - 9.0F - 2.0F, 22.0F, 22.0F);
   }

   private void renderPanicButton(GuiGraphics arg, float f, float g) {
      this.panicHovered = this.canHover() && this.overPanic(f, g);
      float f2 = EasingFunctions.outCubic(this.panicHoverDamp.step(this.panicHovered, this.deltaTime));
      float f3 = this.panicPressDamp.step(0.0F, this.deltaTime);
      float f4 = ThemeManager.lightness();
      float f5 = 18.0F * (1.0F - 0.06F * f3);
      float f6 = this.panicX() - f5 * 0.5F;
      float f7 = this.avatarY() - f5 * 0.5F - 0.5F * f2;
      float f8 = ThemeManager.r(6.0F);
      PanelEffects.shadow(arg, f6, f7, f5, f5, f8, 0.2F + 0.7F * f2, f4);
      Draw2D.round(arg, f6, f7, f5, f5, f8, Colors.lerp(ThemeManager.field, -1750963, 0.14F * f2));
      Draw2D.outline(arg, f6, f7, f5, f5, f8, 1.0F, Colors.lerp(ThemeManager.stroke, Colors.withAlpha(-1750963, 150), f2));
      PanelEffects.rim(arg, f6, f7, f5, f5, f8, f4, 0.8F + 0.4F * f2);
      IconRenderer.draw(arg, Icons.POWER, f6 + f5 * 0.5F, f7 + f5 * 0.5F, 9.0F, Colors.lerp(ThemeManager.textDim, -1750963, f2));
   }

   private void renderPanicTooltip(GuiGraphics arg) {
      float f = EasingFunctions.outCubic(this.panicTooltipDamp.step(this.panicHovered, this.deltaTime));
      if (!(f <= 0.01F)) {
         String text2 = Localization.s("Panic", "Паник");
         String text3 = Localization.s(
            "  ·  off until restart",
            "  ·  выключить до перезапуска"
         );
         float f2 = UiKit.SUBTITLE.width(text2);
         float f3 = f2 + UiKit.SUBTITLE.width(text3) + 14.0F + 9.0F;
         float f4 = UiKit.SUBTITLE.height() + 10.0F;
         float f5 = Math.max(6.0F, Math.min(534.0F - f3, this.panicX() - f3 * 0.5F));
         float f6 = this.avatarY() - 9.0F - 6.0F - f4;
         float f7 = ThemeManager.r(6.0F);
         float f8 = f6 + f4 * 0.5F;
         Draw2D.pushAlpha(f);
         arg.pose().pushMatrix();
         arg.pose().translate(0.0F, (1.0F - f) * 3.0F);
         Draw2D.shadow(arg, f5, f6 + 2.0F, f3, f4, f7, 12.0F, ThemeManager.shadow);
         GlassTheme.surface(
            arg,
            f5,
            f6,
            f3,
            f4,
            f7,
            GlassTheme.tint(ThemeManager.window, Math.min(1.0F, ThemeManager.windowTint() + 0.08F)),
            Colors.withAlpha(ThemeManager.cardHover, 250),
            6.0F,
            GlassTheme.POPUPS
         );
         Draw2D.outline(arg, f5, f6, f3, f4, f7, 1.0F, ThemeManager.stroke);
         Draw2D.circle(arg, f5 + 7.0F + 2.0F, f8, 2.0F, -1750963);
         UiKit.SUBTITLE.draw(arg, text2, f5 + 7.0F + 9.0F, UiKit.SUBTITLE.centerTop(f8), ThemeManager.text);
         UiKit.SUBTITLE.draw(arg, text3, f5 + 7.0F + 9.0F + f2, UiKit.SUBTITLE.centerTop(f8), ThemeManager.textMuted);
         arg.pose().popMatrix();
         Draw2D.popAlpha();
      }
   }

   private void renderAvatarStrip(GuiGraphics arg, float f, float g) {
      boolean flag = this.canHover() && (this.overAvatar(f, g) || this.avatarStripDamp.get() > 0.3F && this.overAvatarStrip(f, g));
      long l = System.currentTimeMillis();
      if (flag) {
         this.avatarStripUntil = l + 250L;
      }

      float f2 = EasingFunctions.outCubic(this.avatarStripDamp.step(flag || l < this.avatarStripUntil, this.deltaTime));
      if (!(f2 <= 0.01F)) {
         float f3 = this.avatarStripX();
         float f4 = this.avatarStripY() + (1.0F - f2) * 6.0F;
         float f5 = this.avatarStripWidth();
         float f6 = 40.0F;
         float f7 = ThemeManager.r(8.0F);
         Draw2D.pushAlpha(f2);
         Draw2D.shadow(arg, f3, f4 + 2.0F, f5, f6, f7, 12.0F, ThemeManager.shadow);
         Draw2D.round(arg, f3, f4, f5, f6, f7, Colors.withAlpha(ThemeManager.cardHover, 250));
         Draw2D.outline(arg, f3, f4, f5, f6, f7, 1.0F, ThemeManager.stroke);
         String text = null;

         for (int i = 0; i < MenuAvatars.SLOTS.length; i++) {
            String text2 = MenuAvatars.SLOTS[i];
            float f8 = this.avatarSlotX(i);
            float f9 = f4 + 8.0F;
            boolean flag2 = UiKit.inside(f, g, f8 - 2.0F, f9 - 2.0F, 28.0F, 28.0F);
            float f10 = this.avatarSlotDamps[i].step(flag2, this.deltaTime);
            float f11 = 24.0F * (1.0F + 0.08F * f10);
            float f12 = f8 + 12.0F;
            float f13 = f9 + 12.0F - f10;
            boolean flag3 = text2.equals(MenuAvatars.selected());
            if (flag3) {
               Draw2D.circleOutline(arg, f12, f13, f11 * 0.5F + 2.2F, 1.4F, ThemeManager.accent());
            }

            if ("own".equals(text2) && !MenuAvatars.ownReady()) {
               Draw2D.circle(arg, f12, f13, f11 * 0.5F, Colors.lerp(ThemeManager.field, ThemeManager.accent(60), f10));
               Draw2D.circleOutline(arg, f12, f13, f11 * 0.5F, 1.0F, Colors.lerp(ThemeManager.stroke, ThemeManager.accent(160), f10));
               IconRenderer.draw(arg, Icons.PLUS, f12, f13, 9.0F, Colors.lerp(ThemeManager.textDim, ThemeManager.accent(), f10));
            } else if (!MenuAvatars.draw(arg, text2, f12 - f11 * 0.5F, f13 - f11 * 0.5F, f11, 25.920002F)) {
               Draw2D.circle(arg, f12, f13, f11 * 0.5F, ThemeManager.field);
            }

            if (flag2) {
               text = MenuAvatars.label(text2);
            }
         }

         Draw2D.popAlpha();
         if (text != null) {
            this.hint(text);
         }
      }
   }

   private float languageX() {
      return 480.0F;
   }

   private float searchX() {
      return this.languageX() - 8.0F - 136.0F;
   }

   private float searchY() {
      return 13.0F;
   }

   private float languageY() {
      return 13.0F;
   }

   private String tabSubtitle(GuiTab arg, float f, float g) {
      if (this.shownHint != null) {
         return this.shownHint;
      } else if (!this.search.isEmpty()) {
         int i5 = this.visibleCards.size();
         return i5
            + Localization.s(
               i5 == 1 ? " result" : " results",
               " "
                  + plural(
                     i5, "результат", "результата", "результатов"
                  )
            );
      } else {
         return switch (arg.tabPage) {
            case MODULES -> {
               int i4 = 0;

               for (ModuleCard hjg2 : this.visibleCards) {
                  if (hjg2.module != null && hjg2.module.isEnabled()) {
                     i4++;
                  }
               }

               yield i4
                  + Localization.s(" of ", " из ")
                  + this.visibleCards.size()
                  + Localization.s(" on", " вкл");
            }
            case THEME -> ThemeManager.shownName(ThemeManager.presetName());
            case HUD -> HudManager.enabledCount() + Localization.s(" on", " вкл");
            case CONFIGS -> ConfigManager.active() != null
               ? ConfigManager.active()
               : Localization.s("No config yet", "Конфига пока нет");
            case WAYPOINTS -> {
               int i3 = WaypointStore.inWorld().size();
               yield i3
                  + Localization.s(
                     i3 == 1 ? " waypoint here" : " waypoints here",
                     " "
                        + plural(i3, "метка", "метки", "меток")
                        + " здесь"
                  );
            }
            case FRIENDS -> {
               int i2 = FriendList.all().size();
               yield i2 == 0
                  ? Localization.s("None yet  ·  ", "Пока нет  ·  ")
                     + UiKit.keyName(GlobalHotkeys.friendKey().key())
                     + Localization.s(" on a player", " по игроку")
                  : i2
                     + Localization.s(
                        i2 == 1 ? " friend" : " friends",
                        " " + plural(i2, "друг", "друга", "друзей")
                     );
            }
            case COSMETICS -> {
               int i = Cosmetics.wornCount();
               yield i == 0
                  ? Localization.s("Nothing on yet", "Пока ничего не надето")
                  : i
                     + Localization.s(
                        " worn",
                        " "
                           + plural(
                              i, "вещь надета", "вещи надеты", "вещей надето"
                           )
                     );
            }
         };
      }
   }

   static String plural(int i, String string, String string2, String string3) {
      int i2 = i % 10;
      int i3 = i % 100;
      if (i2 == 1 && i3 != 11) {
         return string;
      } else {
         return i2 < 2 || i2 > 4 || i3 >= 12 && i3 <= 14 ? string3 : string2;
      }
   }

   private void renderHeader(GuiGraphics arg, float f, float g) {
      float f2 = 152.0F;
      GuiTab hkv2 = this.tabs.get(selectedTab);
      String text2 = Localization.t(this.search.isEmpty() ? hkv2.tabTitle : "Search");
      if (!text2.equals(this.headerTitle)) {
         this.prevHeaderTitle = this.headerTitle;
         this.headerTitle = text2;
         this.titleTransition.restart();
      }

      float f3 = EasingFunctions.outCubic(this.titleTransition.linear());
      if (f3 < 1.0F && !this.prevHeaderTitle.isEmpty()) {
         Draw2D.pushAlpha(1.0F - f3);
         UiKit.TITLE.draw(arg, this.prevHeaderTitle, f2, UiKit.TITLE.centerTop(18.0F) - 6.0F * f3, ThemeManager.text);
         Draw2D.popAlpha();
      }

      Draw2D.pushAlpha(f3);
      UiKit.TITLE.draw(arg, this.headerTitle, f2, UiKit.TITLE.centerTop(18.0F) + 6.0F * (1.0F - f3), ThemeManager.text);
      Draw2D.popAlpha();
      float f4 = this.searchX() - f2 - 12.0F;
      String text3 = UiKit.SUBTITLE.ellipsize(this.tabSubtitle(hkv2, f, g), f4);
      if (!text3.equals(this.headerSubtitle)) {
         this.prevHeaderSubtitle = this.headerSubtitle;
         this.headerSubtitle = text3;
         this.subtitleTransition.restart();
      }

      float f5 = EasingFunctions.outCubic(this.subtitleTransition.linear());
      if (f5 < 1.0F && !this.prevHeaderSubtitle.isEmpty()) {
         Draw2D.pushAlpha(1.0F - f5);
         UiKit.SUBTITLE.draw(arg, this.prevHeaderSubtitle, f2, UiKit.SUBTITLE.centerTop(31.0F), ThemeManager.textMuted);
         Draw2D.popAlpha();
      }

      Draw2D.pushAlpha(f5);
      UiKit.SUBTITLE.draw(arg, this.headerSubtitle, f2 + 3.0F * (1.0F - f5), UiKit.SUBTITLE.centerTop(31.0F), ThemeManager.textMuted);
      Draw2D.popAlpha();
      this.searchField.x = this.searchX();
      this.searchField.y = this.searchY();
      this.searchField.w = 136.0F;
      this.searchField.h = 20.0F;
      this.searchField.render(arg, this, f, g, this.deltaTime);
      if (this.searchField.text.isEmpty() && this.activeField != this.searchField) {
         UiKit.SMALL
            .drawRight(
               arg, "Ctrl F", this.searchX() + 136.0F - 8.0F, UiKit.SMALL.centerTop(this.searchY() + 10.0F), Colors.mulAlpha(ThemeManager.textMuted, 0.8F)
            );
      }

      float f6 = this.languageY();
      float f7 = ThemeManager.lightness();
      float f8 = this.languageHoverDamp.step(this.canHover() && UiKit.inside(f, g, this.languageX(), f6, 46.0F, 20.0F), this.deltaTime);
      float f9 = ThemeManager.r(6.0F);
      float f10 = this.languageX();
      float f11 = f6 - 0.5F * f8;
      PanelEffects.shadow(arg, f10, f11, 46.0F, 20.0F, f9, 0.2F + 0.7F * f8, f7);
      Draw2D.round(arg, f10, f11, 46.0F, 20.0F, f9, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, f8));
      Draw2D.outline(arg, f10, f11, 46.0F, 20.0F, f9, 1.0F, Colors.lerp(ThemeManager.stroke, ThemeManager.accent(150), f8));
      PanelEffects.rim(arg, f10, f11, 46.0F, 20.0F, f9, f7, 0.8F + 0.4F * f8);
      int i = Colors.lerp(ThemeManager.textDim, ThemeManager.text, f8);
      arg.pose().pushMatrix();
      arg.pose().translate(f10 + 11.0F, f11 + 10.0F);
      arg.pose().rotate(0.50265485F * f8);
      IconRenderer.draw(arg, Icons.GLOBE, 0.0F, 0.0F, 9.0F, i);
      arg.pose().popMatrix();
      UiKit.VALUE.draw(arg, Localization.ru() ? "RU" : "EN", f10 + 20.0F, UiKit.VALUE.centerTop(f11 + 10.0F), i);
      IconRenderer.draw(arg, Icons.CHEVRON_DOWN, f10 + 46.0F - 8.0F, f11 + 10.0F + 0.5F, 6.0F, Colors.lerp(ThemeManager.textMuted, ThemeManager.accent(), f8));
      if (f8 > 0.5F) {
         this.hint(Localization.s("Language  ·  English", "Язык  ·  Русский"));
      }

      Draw2D.rect(arg, 137.0F, 46.0F, 403.0F, 1.0F, ThemeManager.divider);
   }

   private float cardsX() {
      return 150.0F;
   }

   private float cardsTop() {
      return 56.0F;
   }

   private float cardsBottom() {
      return 399.0F;
   }

   private float cardColumnWidth() {
      return 183.0F;
   }

   private ModuleCard cardAt(float f, float g) {
      if (this.canHover() && UiKit.inside(f, g, 136.0F, 46.0F, 404.0F, 363.0F)) {
         for (ModuleCard hjg2 : this.visibleCards) {
            if (hjg2.hovered(f, g)) {
               return hjg2;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private void renderCards(GuiGraphics arg, float f, float g) {
      float f2 = this.cardsTop();
      float f3 = this.cardsBottom() - f2;
      float f4 = this.cardColumnWidth();
      int i = this.visibleCards.size();
      float[] fs = new float[i];
      float[] fs2 = new float[i];
      float[] fs3 = new float[]{0.0F, 0.0F};

      for (int i2 = 0; i2 < i; i2++) {
         ModuleCard hjg2 = this.visibleCards.get(i2);
         float f5 = hjg2.height();
         if (hjg2.wide && this.search.isEmpty()) {
            float f6 = Math.max(fs3[0], fs3[1]);
            fs[i2] = this.cardsX();
            fs2[i2] = f6;
            hjg2.w = f4 * 2.0F + 10.0F;
            fs3[0] = fs3[1] = f6 + f5 + 10.0F;
         } else {
            fs[i2] = this.cardsX() + hjg2.column * (f4 + 10.0F);
            fs2[i2] = fs3[hjg2.column];
            hjg2.w = f4;
            fs3[hjg2.column] = fs3[hjg2.column] + (f5 + 10.0F);
         }
      }

      this.contentHeight = Math.max(fs3[0], fs3[1]) - 10.0F;
      float f12 = Math.max(0.0F, this.contentHeight - f3);
      this.scroll = Math.max(0.0F, Math.min(f12, this.scroll));
      float f13 = this.scrollDamp.step(this.scroll, this.deltaTime);
      Draw2D.pushScissor(arg, 137.0F, 47.0F, 402.0F, 361.0F);
      if (this.visibleCards.isEmpty()) {
         this.renderEmpty(arg);
      }

      float f14 = this.contentTransition.linear();
      boolean flag = UiKit.inside(f, g, 136.0F, 46.0F, 404.0F, 363.0F);
      float f7 = flag ? f : -1000.0F;
      float f8 = flag ? g : -1000.0F;
      int i3 = 0;

      for (int i4 = 0; i4 < i; i4++) {
         ModuleCard hjg3 = this.visibleCards.get(i4);
         hjg3.x = fs[i4];
         hjg3.y = f2 + fs2[i4] - f13;
         float f9 = hjg3.height();
         if (!(hjg3.y > 409.0F) && !(hjg3.y + f9 < 46.0F)) {
            float f10 = EasingFunctions.outCubic((f14 * 1.9F - Math.min(i3++, 9) * 0.12F) / 0.8F);
            if (!(f10 <= 0.01F)) {
               Draw2D.pushAlpha(f10);
               arg.pose().pushMatrix();
               arg.pose().translate((1.0F - f10) * 16.0F * this.tabSwitchDir, (1.0F - f10) * 10.0F);
               hjg3.render(arg, this, f7, f8, this.deltaTime);
               arg.pose().popMatrix();
               Draw2D.popAlpha();
            }
         }
      }

      boolean flag2 = System.nanoTime() - this.lastScrollAt < 900000000L;
      float f15 = this.scrollbarDamp.step(f12 > 0.0F && (flag2 || UiKit.inside(f, g, 528.0F, f2, 12.0F, f3)), this.deltaTime);
      if (f12 > 0.0F) {
         float f16 = Math.max(18.0F, f3 * f3 / this.contentHeight);
         float f17 = f2 + (f3 - f16) * (f13 / f12);
         float f11 = 2.5F + 1.5F * f15;
         Draw2D.round(arg, 536.0F - f11, f17, f11, f16, f11 * 0.5F, Colors.mulAlpha(ThemeManager.textMuted, 0.35F + 0.5F * f15));
      }

      Draw2D.popScissor(arg);
   }

   private void renderEmpty(GuiGraphics arg) {
      float f = 338.0F;
      float f2 = 217.5F;
      float f3 = EasingFunctions.outCubic(this.contentTransition.linear() * 1.5F);
      float f4 = (float)Math.sin(System.nanoTime() / 5.0E8) * 1.5F;
      Draw2D.pushAlpha(f3);
      Draw2D.circle(arg, f, f2 - 6.0F + f4, 22.0F * (0.8F + 0.2F * f3), ThemeManager.hover);
      Icons vhz2 = this.search.isEmpty() ? this.tabs.get(selectedTab).tabIcon : Icons.SEARCH;
      IconRenderer.draw(arg, vhz2, f, f2 - 6.0F + f4, 20.0F, ThemeManager.textMuted);
      String text = this.search.isEmpty()
         ? Localization.s("Nothing here yet", "Пока пусто")
         : Localization.s("Nothing found", "Ничего не найдено");
      String text2 = this.search.isEmpty()
         ? Localization.s(
            "Modules for this category are on the way",
            "Модули этой категории скоро появятся"
         )
         : Localization.s(
            "Try another name or setting",
            "Попробуйте другое название или настройку"
         );
      UiKit.CARD_TITLE.drawCentered(arg, text, f, UiKit.CARD_TITLE.centerTop(f2 + 28.0F), ThemeManager.textDim);
      UiKit.SUBTITLE.drawCentered(arg, text2, f, UiKit.SUBTITLE.centerTop(f2 + 40.0F), ThemeManager.textMuted);
      Draw2D.popAlpha();
   }

   private void renderTooltip(GuiGraphics arg, float f, float g) {
      ModuleCard hjg2 = null;
      if (this.canHover() && this.overlay == null && UiKit.inside(f, g, 136.0F, 46.0F, 404.0F, 363.0F)) {
         for (ModuleCard hjg3 : this.visibleCards) {
            if (hjg3.headerHovered(f, g)) {
               hjg2 = hjg3;
               break;
            }
         }
      }

      long l = System.currentTimeMillis();
      if (hjg2 != this.hoveredCard) {
         this.hoveredCard = hjg2;
         this.hoverSince = l;
      }

      if (hjg2 != this.clickedCard) {
         this.clickedCard = null;
      }

      boolean flag = hjg2 != null && hjg2 != this.clickedCard && l - this.hoverSince >= 350L;
      if (flag && hjg2 != this.tooltipCard) {
         this.tooltipCard = hjg2;
         this.tooltipDamp.set(0.0F);
      }

      float f2 = EasingFunctions.outCubic(this.tooltipDamp.step(flag && hjg2 == this.tooltipCard, this.deltaTime));
      if (this.tooltipCard != null && !(f2 <= 0.01F) && this.visibleCards.contains(this.tooltipCard)) {
         if (this.tooltipCard != this.tooltipBuiltFor || Localization.get() != this.tooltipLanguage) {
            this.tooltipBuiltFor = this.tooltipCard;
            this.tooltipLanguage = Localization.get();
            this.tooltipLines = wrapText(this.tooltipCard.description(), 220.0F);
            this.tooltipMaxWidth = 0.0F;

            for (String text2 : this.tooltipLines) {
               this.tooltipMaxWidth = Math.max(this.tooltipMaxWidth, UiKit.SUBTITLE.width(text2));
            }
         }

         if (!this.tooltipLines.isEmpty()) {
            float f9 = UiKit.SUBTITLE.height() + 1.5F;
            float f10 = 5.0F;
            float f3 = this.tooltipMaxWidth + 14.0F;
            float f4 = this.tooltipLines.size() * f9 + f10 * 2.0F;
            float f5 = Math.max(142.0F, Math.min(534.0F - f3, this.tooltipCard.x + 8.0F));
            float f6 = this.tooltipCard.headBottom() - 2.0F;
            if (f6 + f4 > 403.0F) {
               f6 = this.tooltipCard.y - f4 - 3.0F;
            }

            f6 = Math.max(50.0F, Math.min(403.0F - f4, f6));
            float f7 = ThemeManager.r(6.0F);
            Draw2D.pushAlpha(f2);
            arg.pose().pushMatrix();
            arg.pose().translate(0.0F, (1.0F - f2) * -3.0F);
            Draw2D.shadow(arg, f5, f6 + 2.0F, f3, f4, f7, 12.0F, ThemeManager.shadow);
            GlassTheme.surface(
               arg,
               f5,
               f6,
               f3,
               f4,
               f7,
               GlassTheme.tint(ThemeManager.window, Math.min(1.0F, ThemeManager.windowTint() + 0.08F)),
               Colors.withAlpha(ThemeManager.cardHover, 250),
               6.0F,
               GlassTheme.POPUPS
            );
            Draw2D.outline(arg, f5, f6, f3, f4, f7, 1.0F, ThemeManager.stroke);
            int i = Colors.lerp(ThemeManager.textDim, ThemeManager.text, 0.6F);

            for (int i2 = 0; i2 < this.tooltipLines.size(); i2++) {
               float f8 = f6 + f10 + f9 * (i2 + 0.5F);
               UiKit.SUBTITLE.draw(arg, this.tooltipLines.get(i2), f5 + 7.0F, UiKit.SUBTITLE.centerTop(f8), i);
            }

            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }
      }
   }

   private static List<String> wrapText(String string, float f) {
      ArrayList list = new ArrayList();
      if (string != null && !string.isBlank()) {
         for (String text : string.split("\n")) {
            StringBuilder stringBuilder = new StringBuilder();

            for (String text2 : text.trim().split("\\s+")) {
               if (!text2.isEmpty()) {
                  if (!stringBuilder.isEmpty() && UiKit.SUBTITLE.width(stringBuilder + " " + text2) > f) {
                     list.add(UiKit.SUBTITLE.ellipsize(stringBuilder.toString(), f));
                     stringBuilder.setLength(0);
                  }

                  if (!stringBuilder.isEmpty()) {
                     stringBuilder.append(' ');
                  }

                  stringBuilder.append(text2);
               }
            }

            if (!stringBuilder.isEmpty()) {
               list.add(UiKit.SUBTITLE.ellipsize(stringBuilder.toString(), f));
            }
         }

         return list;
      } else {
         return list;
      }
   }

   private void renderToast(GuiGraphics arg) {
      boolean flag = this.bindingTarget != null || System.currentTimeMillis() < this.toastUntil;
      float f = EasingFunctions.outCubic(this.toastDamp.step(flag, this.deltaTime));
      if (!(f <= 0.01F)) {
         String text2 = this.bindingTarget != null ? this.bindPrompt : this.toastText;
         Icons vhz2 = this.bindingTarget != null ? Icons.KEYBOARD : this.toastIcon;
         boolean flag2 = this.bindingTarget == null && this.toastGood;
         int i = flag2 ? -1750963 : ThemeManager.accent();
         float f2 = Math.min(374.0F, UiKit.LABEL.width(text2) + 34.0F);
         float f3 = 21.0F;
         float f4 = 136.0F + (404.0F - f2) * 0.5F;
         float f5 = 393.0F - f3 + (1.0F - f) * 10.0F;
         float f6 = ThemeManager.r(7.0F);
         float f7 = 1.0F + 0.05F * this.toastPulseDamp.step(0.0F, this.deltaTime);
         Draw2D.pushAlpha(f);
         arg.pose().pushMatrix();
         arg.pose().translate(f4 + f2 * 0.5F, f5 + f3 * 0.5F);
         arg.pose().scale(f7, f7);
         arg.pose().translate(-f2 * 0.5F, -f3 * 0.5F);
         Draw2D.shadow(arg, 0.0F, 0.0F, f2, f3, f6, 12.0F, ThemeManager.shadow);
         GlassTheme.surface(
            arg,
            0.0F,
            0.0F,
            f2,
            f3,
            f6,
            GlassTheme.tint(ThemeManager.window, Math.min(1.0F, ThemeManager.windowTint() + 0.1F)),
            Colors.withAlpha(ThemeManager.cardHover, 250),
            f3 * 0.5F,
            GlassTheme.POPUPS
         );
         Draw2D.outline(arg, 0.0F, 0.0F, f2, f3, f6, 1.0F, Colors.withAlpha(i, 130));
         IconRenderer.draw(arg, vhz2, 14.0F, f3 * 0.5F, 9.0F, i);
         UiKit.LABEL.draw(arg, UiKit.LABEL.ellipsize(text2, f2 - 32.0F), 24.0F, UiKit.LABEL.centerTop(f3 * 0.5F), ThemeManager.text);
         arg.pose().popMatrix();
         Draw2D.popAlpha();
      }
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      if (this.closing) {
         return true;
      } else {
         float f = this.localX(arg.x());
         float f2 = this.localY(arg.y());
         int i = arg.button();
         this.clickedCard = this.hoveredCard;
         if (this.bindingTarget != null) {
            if (i >= 2 && this.bindingTarget.clearable()) {
               this.finishBinding(KeyCodes.mouse(i));
            } else {
               this.bindingTarget = null;
            }

            return true;
         } else if (this.overlay != null) {
            if (this.overlayOpen()) {
               this.overlay.mouseClicked(this, f, f2, i);
            }

            return true;
         } else if (this.dropdownOpen()) {
            if (!this.dropdown.mouseClicked(f, f2)) {
               this.dropdown.close();
            }

            return true;
         } else {
            this.activeField = null;
            if (!UiKit.inside(f, f2, 0.0F, 0.0F, 540.0F, 409.0F)) {
               return true;
            } else if (this.avatarStripDamp.get() > 0.5F && this.overAvatarStrip(f, f2)) {
               for (int i3 = 0; i3 < MenuAvatars.SLOTS.length; i3++) {
                  String text = MenuAvatars.SLOTS[i3];
                  if (i == 0 && UiKit.inside(f, f2, this.avatarSlotX(i3) - 2.0F, this.avatarStripY() + 6.0F, 28.0F, 28.0F)) {
                     if ("own".equals(text) && !MenuAvatars.ownReady()) {
                        AvatarCache.refresh();
                     } else {
                        MenuAvatars.select(text);
                        MenuSettingsStore.saveLater();
                     }
                  }
               }

               return true;
            } else if (this.searchField.mouseClicked(this, f, f2, i)) {
               return true;
            } else if (i == 0 && this.overPanic(f, f2)) {
               this.panicPressDamp.set(1.0F);
               EmergencyShutdown.trigger();
               if (this.minecraft != null) {
                  this.minecraft.setScreen(null);
               }

               return true;
            } else if (i == 0 && UiKit.inside(f, f2, this.languageX(), this.languageY(), 46.0F, 20.0F)) {
               if (this.minecraft != null) {
                  this.minecraft.setScreen(new LanguageScreen(this));
               }

               return true;
            } else {
               for (int i2 = 0; i2 < this.tabs.size(); i2++) {
                  if (UiKit.inside(f, f2, 8.0F, this.tabY(i2), 120.0F, 23.0F)) {
                     this.selectTab(i2);
                     return true;
                  }
               }

               if (i != 0 || !(f2 < 46.0F) && (!(f < 136.0F) || !(f2 < 46.0F))) {
                  if (UiKit.inside(f, f2, 136.0F, 46.0F, 404.0F, 363.0F)) {
                     for (ModuleCard hjg2 : this.visibleCards) {
                        if (hjg2.mouseClicked(this, f, f2, i)) {
                           return true;
                        }
                     }
                  }

                  return true;
               } else {
                  this.draggingWindow = true;
                  this.dragOffsetX = (float)arg.x() - posX;
                  this.dragOffsetY = (float)arg.y() - posY;
                  return true;
               }
            }
         }
      }
   }

   public boolean mouseReleased(MouseButtonEvent arg) {
      this.draggingWindow = false;
      this.draggedWidget = null;
      return true;
   }

   public boolean mouseDragged(MouseButtonEvent arg, double d, double e) {
      if (this.draggingWindow) {
         posX = (float)arg.x() - this.dragOffsetX;
         posY = (float)arg.y() - this.dragOffsetY;
         this.clampWindowPos();
         return true;
      } else if (this.draggedWidget != null) {
         this.draggedWidget.mouseDragged(this.localX(arg.x()), this.localY(arg.y()));
         return true;
      } else {
         return true;
      }
   }

   public boolean mouseScrolled(double d, double e, double f, double g) {
      float f2 = this.localX(d);
      float f3 = this.localY(e);
      if (this.overlay != null) {
         this.overlay.scrolled(g);
         return true;
      } else if (this.dropdownOpen()) {
         return true;
      } else {
         if (UiKit.inside(f2, f3, 136.0F, 46.0F, 404.0F, 363.0F)) {
            this.scroll -= (float)g * 32.0F;
            this.lastScrollAt = System.nanoTime();
         }

         return true;
      }
   }

   public boolean keyReleased(KeyEvent arg) {
      if (this.bindingTarget != null && this.pendingModifier != -1 && arg.key() == this.pendingModifier) {
         this.pendingModifier = -1;
         this.finishBinding(arg.key());
         return true;
      } else {
         return super.keyReleased(arg);
      }
   }

   public boolean keyPressed(KeyEvent arg) {
      int i = arg.key();
      if (this.closing) {
         return true;
      } else if (this.bindingTarget == null) {
         if (this.dropdownOpen() && i == 256) {
            this.dropdown.close();
            return true;
         } else if (this.overlay != null) {
            if (this.overlayOpen()) {
               this.overlay.keyPressed(this, i, arg.modifiers());
            }

            return true;
         } else if (this.activeField != null) {
            if (this.activeField == this.searchField && i == 256 && !this.searchField.text.isEmpty()) {
               this.searchField.setText("");
               return true;
            } else {
               this.activeField.keyPressed(this, i, arg.modifiers());
               return true;
            }
         } else {
            boolean flag2 = (arg.modifiers() & 2) != 0;
            if (flag2 && i == 70) {
               this.focus(this.searchField);
               return true;
            } else if (i == 256 || i == Jldlc.getInstance().getOpenGuiKey()) {
               this.onClose();
               return true;
            } else if (i != 265 && i != 264) {
               return true;
            } else {
               int i2 = selectedTab + (i == 265 ? -1 : 1);
               this.selectTab((i2 + this.tabs.size()) % this.tabs.size());
               return true;
            }
         }
      } else {
         boolean flag = i == 256 || i == 261 || i == 259;
         if (flag) {
            if (this.bindingTarget.clearable()) {
               this.bindingTarget.set(-1);
            }

            this.bindingTarget = null;
            return true;
         } else {
            if (this.bindingTarget.clearable() && KeyCodes.isModifier(i)) {
               this.pendingModifier = i;
            } else {
               this.finishBinding(this.bindingTarget.clearable() ? KeyCodes.combo(i, arg.modifiers() | KeyCodes.heldMods(this.minecraft)) : i);
            }

            return true;
         }
      }
   }

   public boolean charTyped(CharacterEvent arg) {
      if (!this.closing && this.bindingTarget == null && this.activeField != null && arg.isAllowedChatCharacter()) {
         this.activeField.charTyped(arg.codepointAsString());
         return true;
      } else {
         return false;
      }
   }

   private void onSearchChange(String string) {
      if (!string.equals(this.search)) {
         boolean flag = this.search.isEmpty();
         if (flag && !string.isEmpty()) {
            this.saveScroll();
         }

         this.search = string;
         lastSearch = string;
         this.refreshCards(true);
         if (string.isEmpty() && !flag) {
            this.restoreScroll();
         }
      }
   }

   private void selectTab(int i) {
      this.dropdown = null;
      this.overlay = null;
      if (!this.search.isEmpty()) {
         this.searchField.setText("");
         this.focus(null);
      }

      if (i == selectedTab && this.contentTransition.linear() > 0.0F) {
         this.refreshCards(false);
      } else {
         this.saveScroll();
         this.tabSwitchDir = Integer.signum(i - selectedTab);
         selectedTab = i;
         selectedTabTitle = this.tabs.get(i).tabTitle;
         this.tabIconDamps.get(i).set(1.0F);
         this.refreshCards(true);
         this.contentTransition.restart();
         this.restoreScroll();
      }
   }

   public void onClose() {
      if (!this.closing) {
         this.closing = true;
         ClientSounds.menu(false);
         this.saveScroll();
         this.openTransition.backward();
         this.activeField = null;
         this.dropdown = null;
         this.overlay = null;
         this.draggedWidget = null;
         this.draggingWindow = false;
      } else {
         super.onClose();
      }
   }

   public void removed() {
      FontFace.setRenderScale(1.0F);
      this.saveScroll();
      ConfigManager.autoSaveLater();
      MenuSettingsStore.saveLater();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
