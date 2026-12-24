package jldlc.modules.combat;

import jldlc.Jldlc;
import jldlc.config.ConfigManager;
import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.NeuroStudioOverlay;
import jldlc.internal.BotScenario;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.AimModel;
import jldlc.internal.NeuroProfile;
import jldlc.internal.MineModel;
import jldlc.internal.WalkModel;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.AutoMine;

public class NeuroRotation extends Module {
   private static NeuroRotation instance;
   private static NeuroProfile cachedProfile;
   private static String cachedProfileName = "";
   private final ActionButtonsSetting studio = this.add(
      new ActionButtonsSetting("Studio", new ActionButton("Open studio", Icons.LAYERS, NeuroStudioOverlay::open))
   );
   private final StringSetting profile = this.add(new StringSetting("Profile", "", 32));
   private final BoolSetting autoMine = this.add(new BoolSetting("AutoMine", true));
   private final BoolSetting autoEnd = this.add(new BoolSetting("AutoEnd", true));
   private final BoolSetting autoWarden = this.add(new BoolSetting("AutoWarden", true));
   private final KeybindSetting stopStands = this.add(new KeybindSetting("Stop stands", 269));
   private final StringSetting mineProfileSetting = this.add(new StringSetting("Mine profile", "", 32));
   private final StringSetting walkProfileSetting = this.add(new StringSetting("Walk profile", "", 32));
   private static NeuroProfile cachedMineProfile;
   private static String cachedMineProfileName = "";
   private static NeuroProfile cachedWalkProfile;
   private static String cachedWalkProfileName = "";

   public NeuroRotation() {
      super(
         "NeuroRotation",
         "Your own trained rotation for AutoMine, AutoEnd and AutoWarden",
         Category.COMBAT
      );
      instance = this;
      this.profile.visibleWhen(() -> false);
      this.mineProfileSetting.visibleWhen(() -> false);
      this.walkProfileSetting.visibleWhen(() -> false);
   }

   public static NeuroProfile walkProfile() {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation == null) {
         return null;
      } else {
         String text = neuroRotation.walkProfileSetting.get();
         if (text != null && !text.isBlank()) {
            if (cachedWalkProfile == null || !text.equals(cachedWalkProfileName)) {
               cachedWalkProfileName = text;
               cachedWalkProfile = NeuroProfile.open(text);
            }

            return cachedWalkProfile;
         } else {
            cachedWalkProfile = null;
            cachedWalkProfileName = "";
            return null;
         }
      }
   }

   public static void activateWalk(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null) {
         neuroRotation.walkProfileSetting.set(arg == null ? "" : arg.name);
         cachedWalkProfile = arg;
         cachedWalkProfileName = arg == null ? "" : arg.name;
         ConfigManager.autoSaveLater();
      }
   }

   public static void useForWalk(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null) {
         activateWalk(arg);
         neuroRotation.autoEnd.set(true);
         neuroRotation.autoWarden.set(true);
         if (!neuroRotation.isEnabled()) {
            neuroRotation.setEnabled(true);
         }
      }
   }

   public static boolean walksWith(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      return neuroRotation != null && arg != null && (neuroRotation.autoEnd.get() || neuroRotation.autoWarden.get()) && walkProfile() == arg;
   }

   public static WalkModel walkModel(BotScenario arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null && neuroRotation.scenarioEnabled(arg)) {
         NeuroProfile tiq2 = walkProfile();
         return tiq2 != null && tiq2.walk() ? tiq2.walkModel() : null;
      } else {
         return null;
      }
   }

   public static NeuroProfile mineProfile() {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation == null) {
         return null;
      } else {
         String text = neuroRotation.mineProfileSetting.get();
         if (text != null && !text.isBlank()) {
            if (cachedMineProfile == null || !text.equals(cachedMineProfileName)) {
               cachedMineProfileName = text;
               cachedMineProfile = NeuroProfile.open(text);
            }

            return cachedMineProfile;
         } else {
            cachedMineProfile = null;
            cachedMineProfileName = "";
            return null;
         }
      }
   }

   public static void activateMine(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null) {
         neuroRotation.mineProfileSetting.set(arg == null ? "" : arg.name);
         cachedMineProfile = arg;
         cachedMineProfileName = arg == null ? "" : arg.name;
         ConfigManager.autoSaveLater();
      }
   }

   public static void useForMine(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null) {
         activateMine(arg);
         neuroRotation.autoMine.set(true);
         if (!neuroRotation.isEnabled()) {
            neuroRotation.setEnabled(true);
         }
      }
   }

   public static boolean minesWith(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      return neuroRotation != null && arg != null && neuroRotation.autoMine.get() && mineProfile() == arg;
   }

   public static double mineBoost() {
      NeuroProfile tiq2 = mineProfile();
      return tiq2 == null ? 0.0 : tiq2.mineBoost() / 100.0;
   }

   public static MineModel mineModel() {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null && neuroRotation.autoMine.get()) {
         NeuroProfile tiq2 = mineProfile();
         return tiq2 != null && tiq2.mine() ? tiq2.mineModel() : null;
      } else {
         return null;
      }
   }

   @Override
   public boolean isHidden() {
      return true;
   }

   public static NeuroRotation get() {
      return instance;
   }

   public static NeuroProfile activeProfile() {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation == null) {
         return null;
      } else {
         String text = neuroRotation.profile.get();
         if (text != null && !text.isBlank()) {
            if (cachedProfile == null || !text.equals(cachedProfileName)) {
               cachedProfileName = text;
               cachedProfile = NeuroProfile.open(text);
            }

            return cachedProfile;
         } else {
            cachedProfile = null;
            cachedProfileName = "";
            return null;
         }
      }
   }

   public static void activate(NeuroProfile arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null) {
         neuroRotation.profile.set(arg == null ? "" : arg.name);
         cachedProfile = arg;
         cachedProfileName = arg == null ? "" : arg.name;
         ConfigManager.autoSaveLater();
      }
   }

   public static int stopKey() {
      NeuroRotation neuroRotation = instance;
      return neuroRotation == null ? 269 : neuroRotation.stopStands.get();
   }

   public static AimModel model(BotScenario arg) {
      NeuroRotation neuroRotation = instance;
      if (neuroRotation != null && neuroRotation.scenarioEnabled(arg)) {
         NeuroProfile tiq2 = activeProfile();
         return tiq2 != null && !tiq2.aura() && !tiq2.mine() && !tiq2.walk() ? tiq2.model() : null;
      } else {
         return null;
      }
   }

   public static AimModel modelOr1(BotScenario arg) {
      AimModel tck2 = model(arg);
      return tck2 != null ? tck2 : AimModel.profile1();
   }

   public static boolean turning() {
      return moduleEnabled("AimAssist")
         || moduleEnabled("AutoMine")
         || moduleEnabled("AutoEnd")
         || moduleEnabled("AutoWarden")
         || AutoMine.busy()
         || AncientFarmerModule.busy();
   }

   private static boolean moduleEnabled(String string) {
      Jldlc client = Jldlc.getInstance();
      Module module = client.getModuleManager() == null ? null : client.getModuleManager().getByName(string);
      return module != null && module.isEnabled();
   }

   private boolean scenarioEnabled(BotScenario arg) {
      return switch (arg) {
         case MINE -> this.autoMine.get();
         case END -> this.autoEnd.get();
         case WARDEN -> this.autoWarden.get();
      };
   }
}
