package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.HudEditorScreen;
import jldlc.gui.screens.LanguageScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.combat.KeyPearl;
import jldlc.modules.player.ServerHelper;
import jldlc.modules.player.Structures;
import jldlc.modules.render.Nametags;
import jldlc.modules.render.TargetESP;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import org.lwjgl.glfw.GLFW;

public final class GameplaySelfTest {
   private static int step;
   private static int tick;
   private static final String scene = System.getenv("JLDLC_SELFTEST_SCENE");
   private static final List<Player> fakePlayers = new ArrayList<>();
   private static PlayerTeam testTeam;
   private static final int STAGE_TICKS = 70;
   private static final String[] STAGE_LABELS = new String[]{
      "off",
      "HUD liquid",
      "off",
      "HUD solid",
      "off",
      "nametags glass",
      "off",
      "all on",
      "off",
      "all on turning",
      "off turning",
      "all on turning"
   };
   private static final int[] STAGE_CONFIGS = new int[]{0, 1, 0, 4, 0, 5, 0, 7, 0, 8, 9, 8};
   private static long hudFrames;
   private static long timingStartNanos;
   private static boolean hudFrameHookInstalled;
   private static Player testDummy;
   private static String savedTab;
   private static final List<ServerBossEvent> bossBars = new ArrayList<>();
   private static double startY;
   private static float firedPitch = Float.NaN;
   private static double peakY;
   private static float gui;
   private static int windFailures;
   private static final int[] JUMP_OFFSET_TICKS = new int[]{Integer.MIN_VALUE, -3, -2, -1, 0, 1, 2, 3, 4, 5, 6, 8};
   private static final int TRIAL_TICKS = 70;
   private static int pearlFailures;
   private static int peakPearlCount;
   private static int structureFailures;
   private static int shotCounter;
   private static String pendingShotName;
   private static String shotPrefix = "fog-look-";
   private static int pendingShotTick = -1;
   private static int brightFailures;

   private GameplaySelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && !"menu".equals(scene)
         && !"video".equals(scene)
         && !"look".equals(scene)
         && !"jldlcmenu".equals(scene)) {
         System.out.println("self test armed");
         ClientTickEvents.END_CLIENT_TICK.register(GameplaySelfTest::onTick);
      }
   }

   private static void onTick(Minecraft arg) {
      tick++;

      try {
         switch (step) {
            case 0:
               if (arg.getOverlay() == null && arg.screen != null && tick > 40) {
                  CreateWorldScreen.testWorld(arg, () -> arg.setScreen(new TitleScreen()));
                  advanceStep();
               }
               break;
            case 1:
               if (arg.screen instanceof CreateWorldScreen createWorldScreen && tick > 20) {
                  if ("scenery".equals(scene)
                     || "snowsky".equals(scene)
                     || "summersky".equals(scene)
                     || "storm".equals(scene)) {
                     WorldCreationUiState worldCreator = createWorldScreen.getUiState();
                     worldCreator.setWorldType((WorldTypeEntry)worldCreator.getNormalPresetList().get(0));
                     worldCreator.setSeed(System.getenv().getOrDefault("JLDLC_SEED", "flowclient"));
                  }

                  Method method = CreateWorldScreen.class.getDeclaredMethod("createLevel");
                  method.setAccessible(true);
                  method.invoke(createWorldScreen);
                  advanceStep();
               }
               break;
            case 2:
               if (arg.level != null && arg.player != null && arg.screen == null) {
                  if (tick > 100 && "nametags".equals(scene)) {
                     step = 4;
                     tick = 0;
                  } else if (tick > 100 && "wind".equals(scene)) {
                     step = 5;
                     tick = 0;
                  } else if (tick > 100 && "windjump".equals(scene)) {
                     step = 6;
                     tick = 0;
                  } else if (tick > 100 && "pearl".equals(scene)) {
                     step = 7;
                     tick = 0;
                  } else if (tick > 100 && "structures".equals(scene)) {
                     step = 8;
                     tick = 0;
                  } else if (tick > 100 && "esp".equals(scene)) {
                     step = 9;
                     tick = 0;
                  } else if (tick > 100 && "bright".equals(scene)) {
                     step = 10;
                     tick = 0;
                  } else if (tick > 100 && "fog".equals(scene)) {
                     step = 11;
                     tick = 0;
                  } else if (tick > 100 && "foglook".equals(scene)) {
                     step = 12;
                     tick = 0;
                  } else if (tick > 100 && "wet".equals(scene)) {
                     step = 40;
                     tick = 0;
                  } else if (tick > 100 && "winter".equals(scene)) {
                     step = 41;
                     tick = 0;
                  } else if (tick > 100 && "guimove".equals(scene)) {
                     step = 42;
                     tick = 0;
                  } else if (tick > 100 && "motion".equals(scene)) {
                     step = 43;
                     tick = 0;
                  } else if (tick > 100 && "crit".equals(scene)) {
                     step = 13;
                     tick = 0;
                  } else if (tick > 100 && "mace".equals(scene)) {
                     step = 14;
                     tick = 0;
                  } else if (tick > 100 && "visuals".equals(scene)) {
                     step = 15;
                     tick = 0;
                  } else if (tick > 100 && "lang".equals(scene)) {
                     step = 16;
                     tick = 0;
                  } else if (tick > 100 && "paint".equals(scene)) {
                     step = 17;
                     tick = 0;
                  } else if (tick > 100 && "totem".equals(scene)) {
                     step = 44;
                     tick = 0;
                  } else if (tick > 100 && "tool".equals(scene)) {
                     step = 45;
                     tick = 0;
                  } else if (tick > 100 && "fx".equals(scene)) {
                     step = 46;
                     tick = 0;
                  } else if (tick > 100 && "perf".equals(scene)) {
                     step = 61;
                     tick = 0;
                  } else if (tick > 100 && "chest".equals(scene)) {
                     step = 60;
                     tick = 0;
                  } else if (tick > 100 && "anim".equals(scene)) {
                     step = 62;
                     tick = 0;
                  } else if (tick > 100 && "players".equals(scene)) {
                     step = 47;
                     tick = 0;
                  } else if (tick > 100 && "winterplants".equals(scene)) {
                     step = 48;
                     tick = 0;
                  } else if (tick > 100 && "duel".equals(scene)) {
                     step = 63;
                     tick = 0;
                  } else if (tick > 100 && "aurastudio".equals(scene)) {
                     step = 64;
                     tick = 0;
                  } else if (tick > 100 && "aurastands".equals(scene)) {
                     step = 65;
                     tick = 0;
                  } else if (tick > 100 && "orbit".equals(scene)) {
                     step = 66;
                     tick = 0;
                  } else if (tick > 100 && "party".equals(scene)) {
                     step = 70;
                     tick = 0;
                  } else if (tick > 100 && "automace".equals(scene)) {
                     step = 49;
                     tick = 0;
                  } else if (tick > 100 && "bundle".equals(scene)) {
                     step = 50;
                     tick = 0;
                  } else if (tick > 100 && "themes".equals(scene)) {
                     step = 51;
                     tick = 0;
                  } else if (tick > 100 && "collector".equals(scene)) {
                     step = 52;
                     tick = 0;
                  } else if (tick > 100 && "bots".equals(scene)) {
                     step = 74;
                     tick = 0;
                  } else if (tick > 100 && "farm".equals(scene)) {
                     step = 18;
                     tick = 0;
                  } else if (tick > 100 && "automine".equals(scene)) {
                     step = 72;
                     tick = 0;
                  } else if (tick > 100 && "minebase".equals(scene)) {
                     step = 73;
                     tick = 0;
                  } else if (tick > 100 && "friendtag".equals(scene)) {
                     step = 53;
                     tick = 0;
                  } else if (tick > 100 && "sky".equals(scene)) {
                     step = 54;
                     tick = 0;
                  } else if (tick > 100 && "neuro".equals(scene)) {
                     step = 56;
                     tick = 0;
                  } else if (tick > 100 && "scenery".equals(scene)) {
                     step = 58;
                     tick = 0;
                  } else if (tick > 100 && "snowsky".equals(scene)) {
                     step = 81;
                     tick = 0;
                  } else if (tick > 100 && "summersky".equals(scene)) {
                     step = 82;
                     tick = 0;
                  } else if (tick > 100 && "storm".equals(scene)) {
                     step = 83;
                     tick = 0;
                  } else if (tick > 100 && "glass".equals(scene)) {
                     step = 84;
                     tick = 0;
                  } else if (tick > 100 && "swing".equals(scene)) {
                     step = 85;
                     tick = 0;
                  } else if (tick > 100 && "windmace".equals(scene)) {
                     step = 86;
                     tick = 0;
                  } else if (tick > 100 && "auc".equals(scene)) {
                     step = 87;
                     tick = 0;
                  } else if (tick > 100 && "sit".equals(scene)) {
                     step = 88;
                     tick = 0;
                  } else if (tick > 100 && "cosmetics".equals(scene)) {
                     step = 89;
                     tick = 0;
                  } else if (tick > 100 && "flowlook".equals(scene)) {
                     step = 90;
                     tick = 0;
                  } else if (tick > 100 && "newmods".equals(scene)) {
                     step = 93;
                     tick = 0;
                  } else if (tick > 100 && "mobs".equals(scene)) {
                     step = 94;
                     tick = 0;
                  } else if (tick > 100 && "firsthud".equals(scene)) {
                     step = 91;
                     tick = 0;
                  } else if (tick > 100) {
                     Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
                     field.setAccessible(true);
                     field.set(null, "Combat");
                     resetGuiPosition();
                     arg.setScreen(new ClickGuiScreen());
                     advanceStep();
                  }
               } else {
                  tick = 0;
               }
               break;
            case 3:
               runGuiWalkthrough(arg);
               break;
            case 4:
               runNametagsTest(arg);
               break;
            case 5:
               runWindTest(arg);
               break;
            case 6:
               runWindJumpTest(arg);
               break;
            case 7:
               runPearlTest(arg);
               break;
            case 8:
               runStructuresTest(arg);
               break;
            case 9:
               runEspTest(arg);
               break;
            case 10:
               runBrightTest(arg);
               break;
            case 11:
               runFogTest(arg);
               break;
            case 12:
               runFogLookTest(arg);
               takePendingShot(arg);
               break;
            case 13:
               if (CritTestHarness.crit(arg)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 14:
               if (CritTestHarness.mace(arg)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 15:
               if (VisualSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 16:
               runLangWalkthrough(arg);
               break;
            case 17:
               if (GuiPaintSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 18:
               if (FarmSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
            case 55:
            case 57:
            case 59:
            case 67:
            case 68:
            case 69:
            case 71:
            case 75:
            case 76:
            case 77:
            case 78:
            case 79:
            case 80:
            case 92:
            default:
               break;
            case 40:
               runWetTest(arg);
               takePendingShot(arg);
               break;
            case 41:
               runWinterTest(arg);
               takePendingShot(arg);
               break;
            case 42:
               if (GuiMoveSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 43:
               if (MotionBlurSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 44:
               if (InventorySwapSelfTest.totem(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 45:
               if (InventorySwapSelfTest.tool(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 46:
               if (RenderFxSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 47:
               if (EntityFxSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 48:
               if (WinterPlantsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 49:
               if (AutoMaceSelfTest.tick(arg)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 50:
               if (BundleSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 51:
               if (GuiThemeSearchSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 52:
               if (CollectorSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 53:
               if (NametagsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 54:
               if (ShaderSkySelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 56:
               if (NeuroAimSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 58:
               if (SeasonScenerySelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 60:
               if (ChestsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 61:
               if (EspPerfBenchmark.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 62:
               if (AnimationsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 63:
               if (DuelTestHarness.tick(arg)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 64:
               if (AuraStudioSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 65:
               if (AuraStandsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 66:
               if (OrbitSelfTest.tick(arg)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 70:
               if (LegacySelfTestStub.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 72:
               if (AutoMineSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 73:
               if (MineBaseSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 74:
               if (BotSmokeTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 81:
               if (SnowSkySelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 82:
               if (SummerSkySelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 83:
               if (StormSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 84:
               if (SoulEspGlassSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 85:
               if (SwingAnimationsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 86:
               if (MaceWindChargeSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 87:
               if (AutoSellSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 88:
               if (AutoSitSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 89:
               if (CosmeticsSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 90:
               if (GuiLookSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 91:
               if (FirstHudSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 93:
               if (NewModulesSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
               break;
            case 94:
               if (MobRenderSelfTest.tick(arg, tick)) {
                  arg.stop();
                  step = 99;
               }
         }
      } catch (Throwable throwable) {
         System.out.println("self test failed: " + throwable);
         throwable.printStackTrace();
         arg.stop();
         step = 99;
      }
   }

   private static void runGuiWalkthrough(Minecraft arg) throws Exception {
      Screen screen = arg.screen;
      switch (tick) {
         case 1:
            Module module2 = Jldlc.getInstance().getModuleManager().getByName("TriggerBot");
            if (module2 != null) {
               module2.setEnabled(true);
            }
            break;
         case 25:
            screenshot(arg, "01-combat");
            break;
         case 26:
            clickAt(screen, 200.0F, 69.0F, 1);
            break;
         case 36:
            screenshot(arg, "02-unfolded");
            break;
         case 37:
            for (int i5 = 0; i5 < 5; i5++) {
               pressKey(screen, 264);
            }
            break;
         case 55:
            screenshot(arg, "03-theme");
            break;
         case 56:
            pressKey(screen, 264);
            pressKey(screen, 264);
            break;
         case 70:
            clickAt(screen, 250.0F, 101.0F, 0);
            type(screen, "PvP");
            pressKey(screen, 257);
            break;
         case 76:
            clickAt(screen, 250.0F, 101.0F, 1);
            type(screen, "Legit");
            pressKey(screen, 257);
            break;
         case 92:
            screenshot(arg, "04-configs");
            break;
         case 93:
            pressKey(screen, 264);
            break;
         case 105:
            int i4 = arg.player.getBlockX();
            int i8 = arg.player.getBlockY();
            int i11 = arg.player.getBlockZ();
            clickAt(screen, 220.0F, 100.0F, 0);
            type(screen, "Base");
            pressKey(screen, 258);
            type(screen, String.valueOf(i4 + 14));
            pressKey(screen, 258);
            type(screen, String.valueOf(i8));
            pressKey(screen, 258);
            type(screen, String.valueOf(i11 + 26));
            pressKey(screen, 257);
            break;
         case 110:
            int i3 = arg.player.getBlockX();
            int i7 = arg.player.getBlockY();
            int i10 = arg.player.getBlockZ();
            clickAt(screen, 220.0F, 100.0F, 0);
            type(screen, "Mine");
            pressKey(screen, 258);
            type(screen, String.valueOf(i3 - 22));
            pressKey(screen, 258);
            type(screen, String.valueOf(i7 + 3));
            pressKey(screen, 258);
            type(screen, String.valueOf(i10 + 40));
            pressKey(screen, 257);
            break;
         case 115:
            clickAt(screen, 189.0F, 167.0F, 0);
            clickAt(screen, 220.0F, 100.0F, 0);
            type(screen, "Spawn");
            pressKey(screen, 257);
            break;
         case 120:
            int i2 = arg.player.getBlockX();
            int i6 = arg.player.getBlockY();
            int i9 = arg.player.getBlockZ();
            WaypointStore.add("Far village", i2 + 420, i6 + 8, i9 - 610, WaypointStore.COLORS[4]);
            break;
         case 138:
            screenshot(arg, "05-waypoints");
            break;
         case 139:
            pressKey(screen, 256);
            break;
         case 160:
            screenshot(arg, "06-hud-markers");
            System.out
               .println(
                  "self test HUD cpu "
                     + String.format("%.1f", HudManager.cpuMicros())
                     + " us/frame"
               );
            break;
         case 161:
            testDummy = spawnDummy(arg);
            TargetHud.onAttack(testDummy);
            break;
         case 166:
            testDummy.setHealth(9.0F);
            testDummy.hurtTime = 10;
            testDummy.hurtDuration = 10;
            break;
         case 169:
            screenshot(arg, "07-target-hit");
            break;
         case 184:
            screenshot(arg, "07b-target");
            break;
         case 185:
            testDummy.setInvisible(true);
            break;
         case 195:
            screenshot(arg, "07c-target-invisible");
            break;
         case 196:
            arg.level.removeEntity(testDummy.getId(), RemovalReason.DISCARDED);
            arg.setScreen(new ClickGuiScreen());
            break;
         case 212:
            screenshot(arg, "08-reopen-same-tab");
            break;
         case 213:
            pressKey(screen, 265);
            pressKey(screen, 265);
            pressKey(screen, 265);
            break;
         case 215:
            scrollAt(screen, 330.0F, 200.0F, -7.0);
            break;
         case 232:
            pressKey(screen, 256);
            break;
         case 250:
            arg.setScreen(new ClickGuiScreen());
            break;
         case 275:
            screenshot(arg, "09-reopen-same-scroll");
            break;
         case 276:
            type(screen, "trig");
            break;
         case 290:
            screenshot(arg, "10-typing-ignored");
            break;
         case 291:
            clickAt(screen, 400.0F, 23.0F, 0);
            type(screen, "trig");
            break;
         case 310:
            screenshot(arg, "11-search");
            break;
         case 311:
            pressKey(screen, 256);
            pressKey(screen, 256);
            pressKey(screen, 256);
            break;
         case 315:
            screenshot(arg, "12-closing");
            break;
         case 335:
            ModuleManager module = Jldlc.getInstance().getModuleManager();
            module.getByName("TriggerBot").setKey(82);
            module.getByName("AimAssist").setKey(71);
            module.getByName("AutoSwap").setKey(88);
            arg.player.addEffect(new MobEffectInstance(MobEffects.SPEED, 2400, 1));
            arg.player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 900, 0));
            arg.player.addEffect(new MobEffectInstance(MobEffects.POISON, 180, 0));
            arg.player.getInventory().setItem(1, new ItemStack(Items.ENDER_PEARL, 16));
            arg.player.getCooldowns().addCooldown(new ItemStack(Items.ENDER_PEARL), 400);
            Module module3 = module.getByName("ServerHelper");
            module3.setEnabled(true);

            for (Setting setting : module3.getSettings()) {
               if (setting instanceof KeybindSetting keybindSetting) {
                  String text2 = keybindSetting.getName();
                  switch (text2) {
                     case "Трапка":
                        keybindSetting.set(86);
                        break;
                     case "Святая вода":
                        keybindSetting.set(90);
                        break;
                     case "Снотворное":
                        keybindSetting.set(66);
                  }
               }
            }

            ItemStack stack = new ItemStack(Items.NETHERITE_SCRAP, 6);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Трапка"));
            arg.player.getInventory().setItem(12, stack);
            ItemStack stack2 = new ItemStack(Items.SPLASH_POTION, 2);
            stack2.set(DataComponents.CUSTOM_NAME, Component.literal("Святая вода"));
            arg.player.getInventory().setItem(20, stack2);
            arg.player.getCooldowns().addCooldown(stack, 300);
            break;
         case 360:
            screenshot(arg, "13-hud");
            break;
         case 361:
            Jldlc.getInstance().getModuleManager().getByName("AimAssist").toggle();
            break;
         case 368:
            screenshot(arg, "14-island-alert");
            break;
         case 400:
            arg.setScreen(new ChatScreen("", false));
            break;
         case 425:
            screenshot(arg, "15-hud-chat");
            break;
         case 426:
            Field field4 = ClickGuiScreen.class.getDeclaredField("tabKey");
            field4.setAccessible(true);
            field4.set(null, "HUD");
            arg.setScreen(new ClickGuiScreen());
            break;
         case 455:
            screenshot(arg, "16-hud-tab");
            break;
         case 456:
            arg.setScreen(new HudEditorScreen());
            break;
         case 480:
            screenshot(arg, "17-hud-editor");
            break;
         case 481:
            float f2 = hudElementFloat(HudManager.KEYBINDS, "x");
            float f4 = hudElementFloat(HudManager.KEYBINDS, "y");
            float f5 = hudElementFloat(HudManager.KEYBINDS, "w");
            screen.mouseClicked(new MouseButtonEvent(f2 + 10.0F, f4 + 6.0F, new MouseButtonInfo(0, 0)), false);
            screen.mouseDragged(new MouseButtonEvent(screen.width - f5 + 8.0F, f4 + 26.0F, new MouseButtonInfo(0, 0)), 0.0, 0.0);
            break;
         case 490:
            screenshot(arg, "18-hud-drag");
            break;
         case 491:
            screen.mouseReleased(new MouseButtonEvent(0.0, 0.0, new MouseButtonInfo(0, 0)));
            pressKey(screen, 256);
            break;
         case 500:
            pressKey(arg.screen, 256);
            break;
         case 520:
            ThemeManager.PRESET.set("Frost");
            break;
         case 545:
            screenshot(arg, "19-hud-frost");
            break;
         case 546:
            ThemeManager.PRESET.set("Midnight");
            HudManager.resetLayout();
            NowPlaying.shutdown();
            Field field3 = NowPlaying.class.getDeclaredField("track");
            field3.setAccessible(true);
            field3.set(
               null,
               new MusicTrack(
                  "Spotify.exe",
                  "Blinding Lights",
                  "The Weeknd",
                  true,
                  64000L,
                  200000L,
                  System.currentTimeMillis()
               )
            );
            Field field5 = NowPlaying.class.getDeclaredField("changedAt");
            field5.setAccessible(true);
            field5.setLong(null, System.currentTimeMillis());
            break;
         case 575:
            screenshot(arg, "20-island-player");
            break;
         case 660:
            screenshot(arg, "21-island-compact");
            System.out
               .println(
                  "self test HUD cpu "
                     + String.format("%.1f", HudManager.cpuMicros())
                     + " us/frame"
               );
            break;
         case 661:
            for (String text : new String[]{"Ender Dragon", "Wither"}) {
               ServerBossEvent serverBossBar = new ServerBossEvent(Component.literal(text), BossBarColor.PURPLE, BossBarOverlay.PROGRESS);
               bossBars.add(serverBossBar);
               arg.gui.getBossOverlay().update(ClientboundBossEventPacket.createAddPacket(serverBossBar));
            }
            break;
         case 690:
            screenshot(arg, "22-boss-bars");
            break;
         case 691:
            arg.setScreen(new ChatScreen("", false));
            break;
         case 700:
            float f = hudElementFloat(HudManager.KEYBINDS, "x");
            float f3 = hudElementFloat(HudManager.KEYBINDS, "y");
            HudManager.mouseClicked(f + 12.0F, f3 + 6.0F, 0);
            HudManager.mouseDragged(arg.getWindow().getGuiScaledWidth() * 0.5 - 40.0, arg.getWindow().getGuiScaledHeight() * 0.62);
            break;
         case 712:
            screenshot(arg, "23-chat-drag");
            break;
         case 713:
            HudManager.mouseReleased();

            for (ServerBossEvent serverBossBar2 : bossBars) {
               arg.gui.getBossOverlay().update(ClientboundBossEventPacket.createRemovePacket(serverBossBar2.getId()));
            }

            arg.setScreen(null);
            HudManager.resetLayout();
            break;
         case 720:
            savedTab = WallpaperManager.selected();
            WallpaperManager.select("world");
            Field field2 = ClickGuiScreen.class.getDeclaredField("tabKey");
            field2.setAccessible(true);
            field2.set(null, "Combat");
            arg.setScreen(new ClickGuiScreen());
            break;
         case 745:
            screenshot(arg, "24-menu-plain");
            break;
         case 746:
            pressKey(arg.screen, 264);
            break;
         case 747:
            for (int i = 0; i < 4; i++) {
               pressKey(arg.screen, 264);
            }
            break;
         case 765:
            screenshot(arg, "25-theme-plain");
            break;
         case 766:
            WallpaperManager.select(savedTab);
            arg.setScreen(null);
            break;
         case 770:
            ThemeManager.PRESET.set("Tokyo Night");
            ThemeManager.ACCENT.set("Auto");
            openTab(arg, "Theme");
            break;
         case 795:
            screenshot(arg, "26-theme-tokyo");
            break;
         case 796:
            scrollAt(screen, 330.0F, 200.0F, -7.0);
            break;
         case 815:
            screenshot(arg, "27-theme-middle");
            break;
         case 816:
            scrollAt(screen, 330.0F, 200.0F, -12.0);
            break;
         case 835:
            screenshot(arg, "28-theme-wallpapers");
            break;
         case 836:
            ThemeManager.BG_HUE.set(0.93);
            ThemeManager.BG_SATURATION.set(0.5);
            ThemeManager.BG_BRIGHTNESS.set(0.17);
            scrollAt(screen, 330.0F, 200.0F, 30.0);
            break;
         case 860:
            screenshot(arg, "29-theme-custom");
            break;
         case 861:
            Field field = CommandBinding.class.getDeclaredField("key");
            field.setAccessible(true);
            field.setInt(GlobalHotkeys.ALL.get(0), 82);
            field.setInt(GlobalHotkeys.ALL.get(2), 72);
            ThemeManager.PRESET.set("Tokyo Night");
            openTab(arg, "Configs");
            break;
         case 875:
            scrollAt(arg.screen, 330.0F, 200.0F, -10.0);
            break;
         case 895:
            screenshot(arg, "30-hotkeys");
            break;
         case 896:
            arg.setScreen(null);
            break;
         case 925:
            screenshot(arg, "31-markers-accent");
            break;
         case 926:
            WaypointStore.COLOR.set("Own");
            ThemeManager.PRESET.set("Frost");
            break;
         case 950:
            screenshot(arg, "32-markers-own-frost");
            break;
         case 951:
            WaypointStore.COLOR.reset();
            ThemeManager.PRESET.set("Midnight");
            ThemeManager.ACCENT.reset();

            for (NumberSetting numberSetting : List.of(ThemeManager.BG_HUE, ThemeManager.BG_SATURATION, ThemeManager.BG_BRIGHTNESS)) {
               numberSetting.reset();
            }

            for (CommandBinding hzq2 : GlobalHotkeys.ALL) {
               hzq2.reset();
            }
            break;
         case 955:
            for (WaypointData wkq2 : WaypointStore.inWorld()) {
               WaypointStore.remove(wkq2);
            }

            MenuSettingsStore.save();
            advanceStep();
      }
   }

   private static void runLangWalkthrough(Minecraft arg) throws Exception {
      Screen screen = arg.screen;
      switch (tick) {
         case 1:
            Localization.set(AppLanguage.RU);
            Field field2 = ClickGuiScreen.class.getDeclaredField("tabKey");
            field2.setAccessible(true);
            field2.set(null, "Combat");
            resetGuiPosition();
            arg.setScreen(new ClickGuiScreen());
            break;
         case 25:
            screenshot(arg, "lang-01-combat");
            break;
         case 26:
            clickAt(screen, 200.0F, 69.0F, 1);
            break;
         case 40:
            screenshot(arg, "lang-02-unfolded");
            break;
         case 41:
            clickAt(screen, 400.0F, 23.0F, 0);
            type(screen, "фшь фыышые");
            break;
         case 60:
            screenshot(arg, "lang-03-search-layout");
            clickAt(screen, 400.0F, 23.0F, 1);
            type(screen, "аим ассист");
            break;
         case 80:
            screenshot(arg, "lang-04-search-translit");
            clickAt(screen, 400.0F, 23.0F, 1);
            type(screen, "погода");
            break;
         case 100:
            screenshot(arg, "lang-05-search-ru");
            screen.onClose();
            break;
         case 120:
            arg.setScreen(new ClickGuiScreen());
            break;
         case 140:
            screenshot(arg, "lang-06-search-kept");
            break;
         case 141:
            clickAt(screen, 400.0F, 23.0F, 1);
            pressKey(screen, 256);
            Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
            field.setAccessible(true);
            field.set(null, "Render");
            arg.setScreen(new ClickGuiScreen());
            break;
         case 160:
            screenshot(arg, "lang-07-render");
            moveCursorTo(arg, arg.screen, 26.0F, 362.0F);
            break;
         case 180:
            screenshot(arg, "lang-08-avatar-picker");
            break;
         case 181:
            moveCursorTo(arg, arg.screen, 500.0F, 23.0F);
            arg.setScreen(new LanguageScreen(arg.screen));
            break;
         case 200:
            screenshot(arg, "lang-09-language-picker");
            break;
         case 201:
            Localization.set(AppLanguage.EN);
            arg.setScreen(null);
            Jldlc.getInstance().getModuleManager().getByName("Predictions").setEnabled(true);
            ItemStack stack = new ItemStack(Items.CROSSBOW);
            ItemStack stack2 = new ItemStack(Items.ARROW);
            stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.of(stack2, stack2.copy(), stack2.copy())));
            arg.player.getInventory().setItem(arg.player.getInventory().getSelectedSlot(), stack);
            arg.player.setXRot(-12.0F);
            break;
         case 220:
            screenshot(arg, "lang-10-multishot");
            break;
         case 225:
            Jldlc.getInstance().getModuleManager().getByName("Predictions").setEnabled(false);
            MenuSettingsStore.save();
            arg.stop();
            step = 99;
      }
   }

   private static void moveCursorTo(Minecraft arg, Screen arg2, float f, float g) throws Exception {
      float f2 = screenFloat(arg2, "originX");
      float f3 = screenFloat(arg2, "originY");
      float f4 = screenFloat(arg2, "scale");
      float f5 = screenFloat(arg2, "scaleY");
      double d = arg.getWindow().getGuiScale();
      GLFW.glfwSetCursorPos(arg.getWindow().handle(), (f2 + f * f4) * d, (f3 + g * f5) * d);
   }

   private static float screenFloat(Object object, String string) throws Exception {
      Field field = object.getClass().getDeclaredField(string);
      field.setAccessible(true);
      return field.getFloat(object);
   }

   private static void runNametagsTest(Minecraft arg) throws Exception {
      Nametags nametags2 = Nametags.get();
      Screen screen = arg.screen;
      switch (tick) {
         case 1:
            nametags2.setEnabled(true);
            Player player5 = spawnPlayer(arg, "Verhovenstvo", 4.6, -1.8, 10.0F);
            player5.setItemSlot(EquipmentSlot.HEAD, glintedStack(Items.NETHERITE_HELMET));
            player5.setItemSlot(EquipmentSlot.CHEST, glintedStack(Items.NETHERITE_CHESTPLATE));
            player5.setItemSlot(EquipmentSlot.LEGS, glintedStack(Items.NETHERITE_LEGGINGS));
            player5.setItemSlot(EquipmentSlot.FEET, glintedStack(Items.NETHERITE_BOOTS));
            player5.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 58));
            Player player6 = spawnPlayer(arg, "R2SSS", 10.5, 4.6, 2.0F);
            player6.setItemSlot(EquipmentSlot.HEAD, damagedStack(Items.IRON_HELMET, 0.6F));
            player6.setItemSlot(EquipmentSlot.CHEST, damagedStack(Items.IRON_CHESTPLATE, 0.3F));
            player6.setItemSlot(EquipmentSlot.MAINHAND, damagedStack(Items.DIAMOND_SWORD, 0.2F));
            player6.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            Player player2 = spawnPlayer(arg, "lakichel33333", 22.0, -9.0, 17.0F);
            player2.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            player2.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            Player player3 = spawnPlayer(arg, "Kolya", 7.0, 1.2, 20.0F);
            player3.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
            player3.setAbsorptionAmount(4.0F);
            Scoreboard scoreboard = arg.level.getScoreboard();
            testTeam = scoreboard.addPlayerTeam("jldlctest");
            testTeam.setPlayerPrefix(
               Component.literal("[ELITE] ").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
            );
            testTeam.setPlayerSuffix(Component.literal(" §c❤"));
            scoreboard.addPlayerToTeam("Verhovenstvo", testTeam);
            FriendList.add("Kolya");
            break;
         case 40:
            screenshot(arg, "33-nametags-glass");
            break;
         case 41:
            nametags2.background.set("Liquid");
            break;
         case 55:
            screenshot(arg, "34-nametags-liquid");
            break;
         case 56:
            nametags2.background.set("Solid");
            nametags2.health.set("Both");
            nametags2.items.set("Above");
            nametags2.distance.set(true);
            break;
         case 70:
            screenshot(arg, "35-nametags-solid");
            break;
         case 71:
            nametags2.background.set("None");
            nametags2.tint.set("Dark");
            nametags2.items.set("Inline");
            nametags2.health.set("Text");
            nametags2.distance.set(false);
            break;
         case 85:
            screenshot(arg, "36-nametags-none");
            break;
         case 86:
            nametags2.background.set("Glass");
            Player player4 = fakePlayers.get(1);
            Vec3 vec = player4.getEyePosition().subtract(arg.player.getEyePosition());
            arg.player.setYRot((float)Math.toDegrees(Math.atan2(-vec.x, vec.z)));
            arg.player.setXRot((float)(-Math.toDegrees(Math.atan2(vec.y, Math.hypot(vec.x, vec.z)))));
            FriendList.toggleAimed();
            break;
         case 94:
            screenshot(arg, "37-friend-key");
            System.out
               .println(
                  "self test friends "
                     + FriendList.all().size()
                     + " (R2SSS friend: "
                     + FriendList.isFriend("r2sss")
                     + ")"
               );
            break;
         case 95:
            openTab(arg, "Friends");
            break;
         case 120:
            screenshot(arg, "38-friends-tab");
            break;
         case 121:
            openTab(arg, "Render");
            break;
         case 145:
            screenshot(arg, "39-nametags-card");
            break;
         case 146:
            if (screen != null) {
               pressKey(screen, 256);
            }

            nametags2.setEnabled(false);
            break;
         case 160:
            screenshot(arg, "40-vanilla-tags");
            break;
         case 161:
            for (Player player : fakePlayers) {
               arg.level.removeEntity(player.getId(), RemovalReason.DISCARDED);
            }

            fakePlayers.clear();
            arg.level.getScoreboard().removePlayerTeam(testTeam);
            FriendList.remove("Kolya");
            FriendList.remove("R2SSS");
            MenuSettingsStore.save();
            arg.stop();
      }
   }

   private static void runEspTest(Minecraft arg) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      TargetESP targetESP = (TargetESP)module.getByName("TargetESP");
      switch (tick) {
         case 1:
            targetESP.setEnabled(true);
            module.getByName("HitColor").setEnabled(true);
            module.getByName("AutoSprint").setEnabled(true);
            arg.player.setXRot(8.0F);
            testDummy = spawnDummy(arg);
            TargetESP.onAttack(testDummy);
            arg.player.setItemSlot(EquipmentSlot.HEAD, damagedStack(Items.NETHERITE_HELMET, 0.05F));
            arg.player.setItemSlot(EquipmentSlot.CHEST, damagedStack(Items.NETHERITE_CHESTPLATE, 0.4F));
            arg.player.setItemSlot(EquipmentSlot.LEGS, damagedStack(Items.DIAMOND_LEGGINGS, 0.7F));
            arg.player.setItemSlot(EquipmentSlot.FEET, damagedStack(Items.DIAMOND_BOOTS, 0.93F));
            ItemStack stack = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 12);
            stack.set(
               DataComponents.CUSTOM_NAME,
               Component.literal(
                  "✦ Enchanted Golden Apple of the Ancient Kings [Legendary] ✦"
               )
            );
            arg.player.getInventory().setItem(2, stack);
            arg.player.getCooldowns().addCooldown(stack, 600);
            arg.player.getInventory().setItem(1, new ItemStack(Items.ENDER_PEARL, 16));
            arg.player.getCooldowns().addCooldown(new ItemStack(Items.ENDER_PEARL), 300);
            HudManager.TARGET.enabled.set(false);
            break;
         case 14:
            HudManager.cpuMicros();
            TargetESP.cpuMicros();
            break;
         case 24:
            screenshot(arg, "50-esp-ghosts");
            System.out
               .println(
                  "self test steady HUD cpu "
                     + String.format("%.1f", HudManager.cpuMicros())
                     + " us/frame, ESP "
                     + String.format("%.1f", TargetESP.cpuMicros())
                     + " us/frame"
               );
            break;
         case 25:
            targetESP.mode.set("Sparkles");
            break;
         case 40:
            screenshot(arg, "51-esp-sparkles");
            break;
         case 41:
            targetESP.mode.set("Lightning");
            break;
         case 50:
            simulateHit(testDummy);
            break;
         case 52:
            screenshot(arg, "52-esp-lightning-hit");
            break;
         case 60:
            screenshot(arg, "52b-esp-lightning");
            break;
         case 61:
            targetESP.mode.set("Ring");
            break;
         case 75:
            screenshot(arg, "53-esp-ring");
            break;
         case 76:
            targetESP.mode.set("Comets");
            break;
         case 90:
            screenshot(arg, "54-esp-comets");
            break;
         case 91:
            targetESP.mode.set("Ghosts");
            break;
         case 105:
            screenshot(arg, "55-esp-ghosts-again");
            break;
         case 106:
            targetESP.mode.set("Ghosts");
            break;
         case 111:
            simulateHit(testDummy);
            break;
         case 113:
            screenshot(arg, "56-esp-ghosts-hit-color");
            break;
         case 114:
            HudManager.TARGET.enabled.set(true);
            break;
         case 116:
            arg.setScreen(new ChatScreen("", false));
            break;
         case 125:
            ArmorHud ixu2 = HudManager.ARMOR;
            float f2 = hudFloat(ixu2, "x");
            float f3 = hudFloat(ixu2, "y");
            float f4 = hudFloat(ixu2, "w");
            float f = hudFloat(ixu2, "h");
            HudManager.mouseClicked(f2 + f4 * 0.9, f3 + f * 0.2, 1);
            HudManager.mouseDragged(f2 + f4 * 1.08, f3 - f * 0.1);
            break;
         case 135:
            screenshot(arg, "57-armor-resize-in-chat");
            break;
         case 136:
            HudManager.mouseReleased();
            arg.setScreen(null);
            break;
         case 138:
            arg.options.keyUp.setDown(true);
            break;
         case 144:
            System.out.println("self test AutoSprint walking: sprinting " + arg.player.isSprinting());
            arg.options.keyUp.setDown(false);
            break;
         case 150:
            screenshot(arg, "58-hud-armor-cooldowns");
            System.out
               .println(
                  "self test HUD cpu "
                     + String.format("%.1f", HudManager.cpuMicros())
                     + " us/frame"
               );
            System.out.println("self test sprinting " + arg.player.isSprinting());
            break;
         case 151:
            resetHudSize(HudManager.ARMOR);
            countHudFrames();
            applyStage(arg, targetESP, 0);
            break;
         case 995:
            HudManager.ENABLED.set(true);
            HudManager.BACKGROUND.set("Glass");
            Nametags.get().setEnabled(false);
            targetESP.setEnabled(true);
            arg.level.removeEntity(testDummy.getId(), RemovalReason.DISCARDED);
            openTab(arg, "Render");
            break;
         case 1017:
            screenshot(arg, "59-render-tab");
            break;
         case 1018:
            targetESP.setEnabled(false);
            module.getByName("HitColor").setEnabled(false);
            module.getByName("AutoSprint").setEnabled(false);
            MenuSettingsStore.save();
            arg.stop();
            break;
         default:
            int i = tick - 151;
            if (tick > 151 && tick < 151 + 70 * STAGE_LABELS.length) {
               int i2 = i / 70;
               int i3 = i % 70;
               if (STAGE_CONFIGS[i2] >= 8) {
                  arg.player.setYRot(arg.player.getYRot() + 3.0F);
               }

               if (i3 == 0) {
                  applyStage(arg, targetESP, STAGE_CONFIGS[i2]);
               } else if (i3 == 20) {
                  hudFrames = 0L;
                  timingStartNanos = System.nanoTime();
               } else if (i3 == 69) {
                  double d = (System.nanoTime() - timingStartNanos) / 1.0E9;
                  double d2 = d * 1000.0 / Math.max(1L, hudFrames);
                  System.out
                     .println(
                        "self test cost "
                           + STAGE_LABELS[i2]
                           + ": "
                           + String.format("%.2f", d2)
                           + " ms/frame ("
                           + Math.round(hudFrames / d)
                           + " fps)"
                     );
               }
            }
      }
   }

   private static void countHudFrames() {
      if (!hudFrameHookInstalled) {
         hudFrameHookInstalled = true;
         HudRenderCallback.EVENT.register((HudRenderCallback)(arg, arg2) -> hudFrames++);
      }
   }

   private static void applyStage(Minecraft arg, TargetESP targetESP, int i) {
      if (arg.screen != null) {
         arg.setScreen(null);
      }

      boolean flag = i == 7 || i == 8;
      HudManager.ENABLED.set(i >= 1 && i <= 4 || flag);
      HudManager.BACKGROUND.set(i == 4 ? "Solid" : "Glass");
      GlassTheme.STYLE.set(i == 2 ? "Frosted" : "Liquid");
      GlassTheme.FROST.set(i == 3 ? 0.0 : 2.0);
      Nametags.get().setEnabled(i == 5 || flag);
      targetESP.setEnabled(i == 6 || flag);
   }

   private static void simulateHit(Player arg) {
      arg.setHealth(Math.max(2.0F, arg.getHealth() - 5.0F));
      arg.hurtTime = 10;
      arg.hurtDuration = 10;
   }

   private static float hudFloat(HudElement arg, String string) throws Exception {
      Field field = HudElement.class.getDeclaredField(string);
      field.setAccessible(true);
      return field.getFloat(arg);
   }

   private static void resetHudSize(HudElement arg) throws Exception {
      Field field = HudElement.class.getDeclaredField("size");
      field.setAccessible(true);
      field.setFloat(arg, 1.0F);
   }

   private static Player spawnPlayer(Minecraft arg, String string, double d, double e, float f) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
      Vec3 vec2 = new Vec3(-vec.z, 0.0, vec.x);
      Vec3 vec3 = arg.player.position().add(vec.scale(d)).add(vec2.scale(e));
      otherClientPlayer.snapTo(vec3.x, arg.player.getY(), vec3.z, arg.player.getYRot() + 180.0F, 0.0F);
      otherClientPlayer.setHealth(f);
      arg.level.addEntity(otherClientPlayer);
      fakePlayers.add(otherClientPlayer);
      return otherClientPlayer;
   }

   private static ItemStack glintedStack(Item arg) {
      ItemStack stack = new ItemStack(arg);
      stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      return stack;
   }

   private static Player spawnDummy(Minecraft arg) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), "Dream"));
      Vec3 vec = arg.player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
      Vec3 vec2 = arg.player.position().add(vec.scale(3.2));
      otherClientPlayer.snapTo(vec2.x, arg.player.getY(), vec2.z, arg.player.getYRot() + 180.0F, 0.0F);
      otherClientPlayer.setItemSlot(EquipmentSlot.HEAD, damagedStack(Items.NETHERITE_HELMET, 0.1F));
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, damagedStack(Items.DIAMOND_CHESTPLATE, 0.45F));
      otherClientPlayer.setItemSlot(EquipmentSlot.LEGS, damagedStack(Items.DIAMOND_LEGGINGS, 0.7F));
      otherClientPlayer.setItemSlot(EquipmentSlot.FEET, damagedStack(Items.IRON_BOOTS, 0.9F));
      otherClientPlayer.setItemSlot(EquipmentSlot.MAINHAND, damagedStack(Items.NETHERITE_SWORD, 0.3F));
      otherClientPlayer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
      otherClientPlayer.setAbsorptionAmount(4.0F);
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static ItemStack damagedStack(Item arg, float f) {
      ItemStack stack = new ItemStack(arg);
      stack.setDamageValue(Math.round(stack.getMaxDamage() * f));
      return stack;
   }

   private static void openTab(Minecraft arg, String string) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, string);
      Field field2 = ClickGuiScreen.class.getDeclaredField("SCROLLS");
      field2.setAccessible(true);
      ((Map)field2.get(null)).clear();
      resetGuiPosition();
      arg.setScreen(new ClickGuiScreen());
   }

   private static void resetGuiPosition() throws Exception {
      for (String text : new String[]{"windowX", "windowY"}) {
         Field field = ClickGuiScreen.class.getDeclaredField(text);
         field.setAccessible(true);
         field.setFloat(null, Float.NaN);
      }
   }

   private static float hudElementFloat(Object object, String string) throws Exception {
      Field field = HudElement.class.getDeclaredField(string);
      field.setAccessible(true);
      return field.getFloat(object);
   }

   private static void runWindTest(Minecraft arg) {
      LocalPlayer player = arg.player;
      Module module = Jldlc.getInstance().getModuleManager().getByName("ServerHelper");
      KeybindSetting keybindSetting = null;
      BoolSetting boolSetting = null;
      BoolSetting boolSetting2 = null;

      for (Setting setting : module.getSettings()) {
         if (setting instanceof KeybindSetting keybindSetting2 && keybindSetting2.getName().equals("Заряд ветра")) {
            keybindSetting = keybindSetting2;
         } else if (setting instanceof BoolSetting boolSetting3 && boolSetting3.getName().equals("Булава после заряда")) {
            boolSetting = boolSetting3;
         } else if (setting instanceof BoolSetting boolSetting4 && boolSetting4.getName().equals("Прыжок в тайминг")) {
            boolSetting2 = boolSetting4;
         }
      }

      byte b = 74;
      if (tick > 1) {
         peakY = Math.max(peakY, player.getY());
         if (Float.isNaN(firedPitch) && !ServerHelper.busy()) {
            firedPitch = player.getXRot();
         }
      }

      switch (tick) {
         case 1:
            module.setEnabled(true);
            keybindSetting.set(b);
            command(arg, "gamemode survival");
            command(arg, "effect give @s resistance 600 4 true");
            break;
         case 5:
            giveWindLoadout(arg, "inventory.11", "inventory.5", 0);
            break;
         case 40:
            pressWindKey(arg, module, b, 10.0F);
            break;
         case 41:
         case 42:
         case 43:
         case 44:
         case 45:
            logWindStatus(arg, "A");
            break;
         case 90:
            checkWindResult(arg, "A", Items.MACE, 20, 7, 0, 9.0, 99.0);
            break;
         case 100:
            giveWindLoadout(arg, "hotbar.3", "hotbar.5", 0);
            break;
         case 140:
            pressWindKey(arg, module, b, -20.0F);
            break;
         case 141:
         case 142:
         case 143:
         case 144:
         case 145:
            logWindStatus(arg, "B");
            break;
         case 190:
            checkWindResult(arg, "B", Items.MACE, 3, 7, 5, 9.0, 99.0);
            break;
         case 200:
            boolSetting.set(false);
            giveWindLoadout(arg, "inventory.11", "inventory.5", 0);
            break;
         case 240:
            pressWindKey(arg, module, b, 30.0F);
            break;
         case 241:
         case 242:
         case 243:
         case 244:
         case 245:
            logWindStatus(arg, "C");
            break;
         case 290:
            checkWindResult(arg, "C", Items.DIAMOND_SWORD, 20, 7, 0, 9.0, 99.0);
            break;
         case 300:
            boolSetting.set(true);
            boolSetting2.set(false);
            giveWindLoadout(arg, "hotbar.3", "hotbar.5", 0);
            break;
         case 340:
            pressWindKey(arg, module, b, 0.0F);
            break;
         case 341:
         case 342:
         case 343:
         case 344:
         case 345:
            logWindStatus(arg, "D");
            break;
         case 390:
            checkWindResult(arg, "D", Items.MACE, 3, 7, 5, 5.0, 8.0);
            boolSetting2.set(true);
            System.out
               .println(
                  "wind test "
                     + (windFailures == 0 ? "PASS" : "FAIL (" + windFailures + ")")
               );
            arg.stop();
            step = 99;
      }
   }

   private static void runWindJumpTest(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (tick == 1) {
         command(arg, "gamemode survival");
         command(arg, "effect give @s resistance 900 4 true");
         command(arg, "clear @s");
         command(arg, "item replace entity @s hotbar.0 with minecraft:wind_charge 64");
         player.getInventory().setSelectedSlot(0);
      } else {
         int i = (tick - 40) / 70;
         if (tick >= 40) {
            if (i >= JUMP_OFFSET_TICKS.length) {
               System.out.println("windjump done");
               arg.stop();
               step = 99;
            } else {
               int i2 = JUMP_OFFSET_TICKS[i];
               boolean flag = i2 != Integer.MIN_VALUE;
               int i3 = flag ? i2 : 0;
               int i4 = 40 + i * 70 + 20;
               int i5 = tick - i4;
               player.setXRot(90.0F);
               if (i5 == -12) {
                  startY = player.getY();
                  peakY = startY;
               }

               if (i5 > -12) {
                  peakY = Math.max(peakY, player.getY());
               }

               if (flag && i5 == -1) {
                  arg.options.keyJump.setDown(true);
               } else if (flag && i5 == 0) {
                  arg.options.keyJump.setDown(false);
               }

               if (i5 == i3 - 1) {
                  KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyUse));
               }

               if (i5 >= Math.min(-1, i3 - 1) && i5 <= Math.max(i3, 0) + 8) {
                  System.out
                     .println(
                        "windjump "
                           + (flag ? "o=" + i3 : "stand")
                           + " rel="
                           + i5
                           + " y="
                           + formatDouble(player.getY() - startY)
                           + " vy="
                           + formatDouble(player.getDeltaMovement().y)
                           + " ground="
                           + player.onGround()
                     );
               }

               if (i5 == 45) {
                  System.out
                     .println(
                        "windjump RESULT "
                           + (flag ? "o=" + i3 : "stand")
                           + " rise="
                           + formatDouble(peakY - startY)
                     );
               }
            }
         }
      }
   }

   private static void runPearlTest(Minecraft arg) {
      LocalPlayer player = arg.player;
      Module module = Jldlc.getInstance().getModuleManager().getByName("KeyPearl");
      byte b = 75;
      switch (tick) {
         case 1:
            module.setEnabled(true);

            for (Setting setting : module.getSettings()) {
               if (setting instanceof KeybindSetting keybindSetting) {
                  keybindSetting.set(b);
               }
            }

            command(arg, "gamemode survival");
            command(arg, "effect give @s resistance 600 4 true");
            break;
         case 5:
            givePearls(arg, "inventory.11");
            break;
         case 30:
            pressPearlKey(arg, module, b);
            break;
         case 31:
         case 32:
         case 33:
         case 34:
            logPearlStatus(arg, "A");
            break;
         case 70:
            checkPearlResult(arg, "A", 20);
            break;
         case 75:
            givePearls(arg, "hotbar.4");
            break;
         case 100:
            pressPearlKey(arg, module, b);
            break;
         case 101:
         case 102:
         case 103:
            logPearlStatus(arg, "B");
            break;
         case 140:
            checkPearlResult(arg, "B", 4);
            break;
         case 145:
            givePearls(arg, "inventory.11");
            break;
         case 160:
            arg.options.keyUp.setDown(true);
            break;
         case 165:
            pressPearlKey(arg, module, b);
            break;
         case 166:
         case 167:
         case 168:
         case 169:
         case 170:
            logPearlStatus(arg, "C");
            break;
         case 210:
            checkPearlResult(arg, "C", 20);
            if (arg.options.keyUp.isDown()) {
               pearlFailures++;
               System.out.println("pearl C FAIL forward still held");
            }
            break;
         case 215:
            command(arg, "clear @s");
            break;
         case 225:
            pressPearlKey(arg, module, b);
            break;
         case 226:
            if (KeyPearl.busy()) {
               pearlFailures++;
               System.out.println("pearl D FAIL busy without a pearl");
            } else {
               System.out.println("pearl D ok");
            }

            System.out
               .println(
                  "pearl test " + (pearlFailures == 0 ? "PASS" : "FAIL (" + pearlFailures + ")")
               );
            arg.stop();
            step = 99;
      }

      if (player != null && tick > 30) {
         peakPearlCount = Math.max(peakPearlCount, arg.level.getEntitiesOfClass(ThrownEnderpearl.class, player.getBoundingBox().inflate(64.0), argx -> true).size());
      }
   }

   private static void givePearls(Minecraft arg, String string) {
      command(arg, "clear @s");
      command(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
      command(arg, "item replace entity @s " + string + " with minecraft:ender_pearl 16");
      arg.player.getInventory().setSelectedSlot(0);
      peakPearlCount = 0;
   }

   private static void pressPearlKey(Minecraft arg, Module module, int i) {
      LocalPlayer player = arg.player;
      player.getInventory().setSelectedSlot(0);
      player.setXRot(-35.0F);
      System.out
         .println(
            "pearl press: held="
               + player.getMainHandItem().getItem()
               + " idle="
               + InputHold.serverIdle(player)
               + " forward="
               + arg.options.keyUp.isDown()
         );
      module.onKey(arg, i);
   }

   private static void logPearlStatus(Minecraft arg, String string) {
      LocalPlayer player = arg.player;
      System.out
         .println(
            "pearl "
               + string
               + " t"
               + tick
               + ": busy="
               + KeyPearl.busy()
               + " hand="
               + player.getMainHandItem().getItem()
               + " slot="
               + player.getInventory().getSelectedSlot()
               + " forward="
               + arg.options.keyUp.isDown()
               + " idle="
               + InputHold.serverIdle(player)
         );
   }

   private static void checkPearlResult(Minecraft arg, String string, int i) {
      LocalPlayer player = arg.player;
      Inventory playerInventory = player.getInventory();
      ItemStack stack = playerInventory.getItem(i);
      StringBuilder stringBuilder = new StringBuilder();
      if (!player.getMainHandItem().is(Items.DIAMOND_SWORD)) {
         stringBuilder.append(" hand=").append(player.getMainHandItem().getItem());
      }

      if (!stack.is(Items.ENDER_PEARL) || stack.getCount() != 15) {
         stringBuilder.append(" pearls@").append(i).append('=').append(stack);
      }

      if (playerInventory.getSelectedSlot() != 0) {
         stringBuilder.append(" slot=").append(playerInventory.getSelectedSlot());
      }

      if (peakPearlCount == 0) {
         stringBuilder.append(" no pearl entity");
      }

      if (KeyPearl.busy()) {
         stringBuilder.append(" still busy");
      }

      if (!stringBuilder.isEmpty()) {
         pearlFailures++;
      }

      System.out
         .println(
            "pearl "
               + string
               + (stringBuilder.isEmpty() ? " ok" : " FAIL" + stringBuilder)
         );
   }

   private static void runStructuresTest(Minecraft arg) {
      LocalPlayer player = arg.player;
      Structures structures2 = Structures.get();
      switch (tick) {
         case 1:
            structures2.setEnabled(true);
            command(arg, "gamemode creative");
            player.setYRot(0.0F);
            player.setXRot(10.0F);
            break;
         case 10:
            command(arg, "fill ~-2 ~ ~8 ~2 ~4 ~8 minecraft:ice");
            break;
         case 14:
            command(arg, "fill ~-10 ~-1 ~12 ~-4 ~5 ~18 minecraft:nether_bricks hollow");
            break;
         case 18:
            command(arg, "fill ~4 ~ ~12 ~8 ~4 ~16 minecraft:end_stone_bricks");
            break;
         case 22:
            command(arg, "fill ~12 ~ ~4 ~14 ~2 ~6 minecraft:quartz_block");
            break;
         case 40:
            screenshot(arg, "structures");
            checkStructures(arg, "outside", 3, 0);
            break;
         case 45:
            command(arg, "fill ~-2 ~ ~8 ~2 ~4 ~8 minecraft:air");
            break;
         case 60:
            checkStructures(arg, "plast gone", 2, 0);
            break;
         case 65:
            command(arg, "fill ~-2 ~-1 ~-2 ~2 ~3 ~2 minecraft:quartz_block hollow");
            break;
         case 80:
            screenshot(arg, "structures-inside");
            checkStructures(arg, "inside", 3, 1);
            break;
         case 390:
            checkStructures(arg, "trap expired", -1, 0);
            if (("; " + structures2.describe()).contains("; TRAP@")) {
               structureFailures++;
               System.out.println("structures FAIL trap still tracked");
            }

            System.out
               .println(
                  "structures test "
                     + (structureFailures == 0 ? "PASS" : "FAIL (" + structureFailures + ")")
               );
            arg.stop();
            step = 99;
      }
   }

   private static void runFogTest(Minecraft arg) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      Module module2 = module.getByName("VolumetricFog");
      EnumSetting enumSetting = (EnumSetting)findSetting(module2, "Качество");
      switch (tick) {
         case 1:
            command(arg, "gamemode creative");
            command(arg, "time set 1000");
            command(arg, "weather clear");
            arg.player.setYRot(-90.0F);
            arg.player.setXRot(4.0F);
            break;
         case 4:
            command(arg, "fill ~5 ~ ~-2 ~5 ~6 ~-2 minecraft:oak_log");
            break;
         case 5:
            command(arg, "fill ~12 ~ ~3 ~12 ~9 ~3 minecraft:stone_bricks");
            break;
         case 6:
            command(arg, "fill ~22 ~ ~-8 ~22 ~12 ~8 minecraft:stone_bricks");
            break;
         case 7:
            command(arg, "fill ~9 ~ ~-7 ~9 ~4 ~-5 minecraft:spruce_planks");
            break;
         case 8:
            command(arg, "fill ~16 ~ ~6 ~18 ~3 ~8 minecraft:mossy_cobblestone");
            break;
         case 60:
            screenshot(arg, "fog-00-off");
            break;
         case 61:
            module2.setEnabled(true);
            VolumetricFogRenderer.timing(true);
            break;
         case 100:
            VolumetricFogRenderer.gpuMillis();
            break;
         case 140:
            logFogGpu("Высокое");
            screenshot(arg, "fog-01-sunrise-east");
            enumSetting.set("Низкое");
            break;
         case 141:
         case 181:
         case 221:
            VolumetricFogRenderer.gpuMillis();
            break;
         case 180:
            logFogGpu("Низкое");
            enumSetting.set("Среднее");
            break;
         case 220:
            logFogGpu("Среднее");
            enumSetting.set("Ультра");
            break;
         case 260:
            logFogGpu("Ультра");
            screenshot(arg, "fog-01b-ultra");
            enumSetting.set("Высокое");
            arg.player.setYRot(90.0F);
            break;
         case 300:
            screenshot(arg, "fog-02-sunrise-west");
            break;
         case 301:
            command(arg, "time set 6000");
            arg.player.setYRot(-60.0F);
            break;
         case 340:
            screenshot(arg, "fog-03-noon");
            break;
         case 341:
            command(arg, "time set 12400");
            arg.player.setYRot(90.0F);
            break;
         case 380:
            screenshot(arg, "fog-04-sunset");
            break;
         case 381:
            command(arg, "time set 18000");
            break;
         case 420:
            screenshot(arg, "fog-05-night");
            break;
         case 421:
            command(arg, "time set 2000");
            arg.player.getAbilities().flying = true;
            command(arg, "tp @s ~ ~22 ~");
            break;
         case 425:
            arg.player.setXRot(35.0F);
            arg.player.setYRot(-60.0F);
            break;
         case 470:
            screenshot(arg, "fog-06-above");
            break;
         case 471:
            command(arg, "tp @s ~ ~-22 ~");
            break;
         case 475:
            arg.player.setXRot(10.0F);
            arg.player.setYRot(-90.0F);
            ((ThemeSetting)findSetting(module2, "Цвет")).set("Aurora");
            break;
         case 510:
            screenshot(arg, "fog-07-aurora");
            break;
         case 511:
            ((ThemeSetting)findSetting(module2, "Цвет")).set("Snow");
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            arg.player.setXRot(22.0F);
            arg.player.setYRot(0.0F);
            break;
         case 550:
            screenshot(arg, "fog-08-stand-3p");
      }

      if (tick > 552 && tick <= 590) {
         arg.player.setPos(arg.player.getX(), arg.player.getY(), arg.player.getZ() + 0.28);
      }

      switch (tick) {
         case 591:
            screenshot(arg, "fog-09-wake-3p");
            break;
         case 620:
            screenshot(arg, "fog-10-wake-later");
            break;
         case 621:
            arg.options.setCameraType(CameraType.FIRST_PERSON);
            break;
         case 660:
            logFogGpu("first person");
            screenshot(arg, "fog-11-first-person");
            break;
         case 661:
            module2.setEnabled(false);
            VolumetricFogRenderer.timing(false);
            break;
         case 690:
            screenshot(arg, "fog-12-off-again");
            System.out.println("fog test done");
            arg.stop();
            step = 99;
      }
   }

   private static void runFogLookTest(Minecraft arg) throws Exception {
      Module module = Jldlc.getInstance().getModuleManager().getByName("VolumetricFog");
      switch (tick) {
         case 1:
            command(arg, "gamemode creative");
            command(arg, "time set 1000");
            command(arg, "weather clear");
            command(arg, "tp @s 0 ~ 0");
            break;
         case 4:
            command(arg, "fill 5 ~ -2 5 ~6 -2 minecraft:oak_log");
            break;
         case 5:
            command(arg, "fill 12 ~ 3 12 ~9 3 minecraft:stone_bricks");
            break;
         case 6:
            command(arg, "fill 22 ~ -8 22 ~12 8 minecraft:stone_bricks");
            break;
         case 7:
            command(arg, "fill -9 ~ -7 -9 ~4 -5 minecraft:spruce_planks");
            break;
         case 8:
            command(arg, "fill -16 ~ 6 -18 ~3 8 minecraft:mossy_cobblestone");
            break;
         case 9:
            command(arg, "fill 3 ~ -14 4 ~7 -13 minecraft:birch_log");
            break;
         case 40:
            module.setEnabled(true);
            VolumetricFogRenderer.timing(true);
            break;
         case 90:
            VolumetricFogRenderer.gpuMillis();
            break;
         case 130:
            aimShot(arg, -90.0F, 4.0F, "east");
            break;
         case 170:
            aimShot(arg, 90.0F, 4.0F, "west");
            break;
         case 210:
            aimShot(arg, 180.0F, -2.0F, "north");
            break;
         case 211:
            arg.player.getAbilities().flying = true;
            command(arg, "tp @s 0 ~20 0");
            break;
         case 260:
            aimShot(arg, -60.0F, 35.0F, "above");
            break;
         case 261:
            command(arg, "tp @s 0 ~-20 0");
            command(arg, "time set 12300");
            break;
         case 300:
            aimShot(arg, 90.0F, 2.0F, "sunset");
            break;
         case 311:
            command(arg, "time set 3000");
            ((NumberSetting)findSetting(module, "Плотность")).set(0.8);
            break;
         case 340:
            aimShot(arg, -30.0F, 0.0F, "dense");
            break;
         case 351:
            ((NumberSetting)findSetting(module, "Плотность")).set(0.2);
            break;
         case 380:
            aimShot(arg, -30.0F, 0.0F, "light");
            break;
         case 391:
            ((NumberSetting)findSetting(module, "Плотность")).set(0.45);
            command(arg, "time set 18000");
            break;
         case 400:
            aimShot(arg, -90.0F, 4.0F, "night");
            break;
         case 420:
            Module module2 = Jldlc.getInstance().getModuleManager().getByName("FullBright");
            ((EnumSetting)findSetting(module2, "Mode")).set("Full");
            module2.setEnabled(true);
            break;
         case 430:
            aimShot(arg, -90.0F, 4.0F, "night-fullbright");
            break;
         case 450:
            Jldlc.getInstance().getModuleManager().getByName("FullBright").setEnabled(false);
            module.setEnabled(false);
            arg.stop();
            step = 99;
      }
   }

   private static void aimShot(Minecraft arg, float f, float g, String string) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
      pendingShotName = string;
      pendingShotTick = tick + 8;
   }

   private static void takePendingShot(Minecraft arg) {
      if (tick == pendingShotTick) {
         shotCounter++;
         logFogGpu(pendingShotName);
         screenshot(arg, shotPrefix + shotCounter + "-" + pendingShotName);
      }
   }

   private static void runWetTest(Minecraft arg) throws Exception {
      Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
      EnumSetting enumSetting = (EnumSetting)findSetting(module, "Season");
      Module module2 = Jldlc.getInstance().getModuleManager().getByName("FullBright");
      shotPrefix = "weather-";
      switch (tick) {
         case 1:
            command(arg, "gamemode creative");
            command(arg, "time set 1500");
            command(arg, "weather clear");
            command(arg, "tp @s 0 ~ 0");
            break;
         case 3:
            command(arg, "fill -14 ~-1 -14 14 ~-1 14 minecraft:stone_bricks");
            break;
         case 4:
            command(arg, "fill -14 ~-1 -14 -4 ~-1 14 minecraft:grass_block");
            break;
         case 5:
            command(arg, "fill 8 ~ -3 8 ~7 -3 minecraft:quartz_pillar");
            break;
         case 6:
            command(arg, "fill 8 ~ 3 8 ~7 3 minecraft:quartz_pillar");
            break;
         case 7:
            command(arg, "fill 14 ~ -8 14 ~9 8 minecraft:red_terracotta");
            break;
         case 8:
            command(arg, "fill -3 ~3 5 1 ~3 9 minecraft:oak_planks");
            break;
         case 9:
            command(arg, "fill 3 ~-1 6 6 ~-1 9 minecraft:water");
            break;
         case 10:
            command(arg, "setblock 6 ~ 1 minecraft:lantern");
            break;
         case 11:
            command(arg, "setblock 4 ~ -2 minecraft:glowstone");
            break;
         case 12:
            command(
               arg,
               "fill -13 ~ 9 -9 ~3 13 minecraft:oak_leaves[persistent=true]"
            );
            break;
         case 13:
            command(arg, "fill -12 ~ -12 -8 ~2 -8 minecraft:birch_leaves[persistent=true]");
            break;
         case 40:
            enumSetting.set("Rain");
            module.setEnabled(true);
            WeatherRenderer.timing(true);
            break;
         case 70:
            WeatherRenderer.gpuMillis();
            break;
         case 80:
            System.out.println("wet gpu " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            aimShot(arg, -90.0F, 12.0F, "east");
            break;
         case 96:
            if (System.getenv("JLDLC_SHORT") != null) {
               arg.stop();
               step = 99;
            }
            break;
         case 100:
            aimShot(arg, 90.0F, 14.0F, "west");
            break;
         case 120:
            aimShot(arg, 0.0F, 30.0F, "roof");
            break;
         case 121:
            command(arg, "tp @s -9 ~ -2");
      }

      if (tick > 130 && tick <= 160) {
         arg.player.setYRot(-90.0F);
         arg.player.setPos(arg.player.getX() + 0.22, arg.player.getY(), arg.player.getZ());
      }

      switch (tick) {
         case 163:
            arg.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            aimShot(arg, -90.0F, 45.0F, "prints");
            break;
         case 180:
            arg.options.setCameraType(CameraType.FIRST_PERSON);
            aimShot(arg, 90.0F, 55.0F, "prints-back");
            break;
         case 200:
            command(arg, "time set 12400");
            aimShot(arg, 90.0F, 10.0F, "sunset");
            break;
         case 220:
            command(arg, "time set 18000");
            aimShot(arg, -90.0F, 18.0F, "night");
            break;
         case 232:
            ((EnumSetting)findSetting(module2, "Mode")).set("Full");
            module2.setEnabled(true);
            break;
         case 236:
            aimShot(arg, -90.0F, 18.0F, "night-fullbright");
            break;
         case 250:
            module2.setEnabled(false);
            command(arg, "time set 6000");
            command(arg, "weather rain");
            ((NumberSetting)findSetting(module, "Drops")).set(1.0);
            aimShot(arg, -90.0F, 55.0F, "rain");
            break;
         case 270:
            command(arg, "weather clear");
            enumSetting.set("Winter");
            WeatherRenderer.gpuMillis();
            aimShot(arg, -90.0F, 12.0F, "winter-day");
            break;
         case 285:
            System.out.println("season gpu winter " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            break;
         case 290:
            aimShot(arg, 150.0F, 8.0F, "winter-trees");
            break;
         case 310:
            command(arg, "time set 18000");
            aimShot(arg, -90.0F, 12.0F, "winter-night");
            break;
         case 330:
            command(arg, "time set 6000");
            enumSetting.set("Spring");
            aimShot(arg, 150.0F, 8.0F, "spring-day");
            break;
         case 350:
            enumSetting.set("Summer");
            aimShot(arg, -90.0F, -20.0F, "summer-day");
            break;
         case 370:
            command(arg, "time set 18000");
            aimShot(arg, 150.0F, 5.0F, "summer-night");
            break;
         case 390:
            command(arg, "time set 6000");
            enumSetting.set("Autumn");
            WeatherRenderer.gpuMillis();
            aimShot(arg, 150.0F, 8.0F, "autumn-day");
            break;
         case 405:
            System.out.println("season gpu autumn " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            break;
         case 410:
            command(arg, "time set 18000");
            ((EnumSetting)findSetting(module2, "Mode")).set("Full");
            module2.setEnabled(true);
            break;
         case 414:
            aimShot(arg, 150.0F, 8.0F, "autumn-night-fullbright");
            break;
         case 430:
            module2.setEnabled(false);
            module.setEnabled(false);
            arg.stop();
            step = 99;
      }
   }

   private static void runWinterTest(Minecraft arg) throws Exception {
      Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
      EnumSetting enumSetting = (EnumSetting)findSetting(module, "Season");
      shotPrefix = "winter-";
      switch (tick) {
         case 1:
            command(arg, "gamemode creative");
            command(arg, "time set 2500");
            command(arg, "weather clear");
            command(arg, "tp @s 0 ~ 0");
            break;
         case 3:
            command(arg, "fill -24 ~-1 -24 24 ~-1 24 minecraft:grass_block");
            break;
         case 4:
            command(arg, "fill 6 ~ -6 11 ~3 -1 minecraft:stone_bricks hollow");
            break;
         case 5:
            command(arg, "fill 5 ~4 -7 12 ~4 0 minecraft:spruce_planks");
            break;
         case 6:
            command(arg, "fill 8 ~1 -1 9 ~2 -1 minecraft:air");
            break;
         case 7:
            command(arg, "fill -9 ~ -3 -9 ~4 -3 minecraft:spruce_log");
            break;
         case 8:
            command(arg, "fill -11 ~3 -5 -7 ~5 -1 minecraft:spruce_leaves[persistent=true]");
            break;
         case 9:
            command(arg, "fill -3 ~-1 6 3 ~-1 11 minecraft:water");
            break;
         case 10:
            command(arg, "fill 4 ~ 5 6 ~ 9 minecraft:cobblestone");
            break;
         case 11:
            command(arg, "fill 5 ~1 6 6 ~1 8 minecraft:cobblestone");
            break;
         case 12:
            command(arg, "setblock -4 ~ -8 minecraft:lantern");
            break;
         case 13:
            command(arg, "fill -16 ~ 3 -14 ~6 5 minecraft:quartz_pillar");
            break;
         case 14:
            command(arg, "fill -2 ~ -12 2 ~1 -12 minecraft:oak_fence");
            break;
         case 40:
            enumSetting.set("Winter");
            module.setEnabled(true);
            WeatherRenderer.timing(true);
            break;
         case 70:
            WeatherRenderer.gpuMillis();
            break;
         case 90:
            System.out.println("winter gpu " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            aimShot(arg, -90.0F, 14.0F, "day-east");
            break;
         case 110:
            aimShot(arg, -135.0F, 10.0F, "house");
            break;
         case 130:
            aimShot(arg, 108.0F, -8.0F, "trees");
            break;
         case 150:
            aimShot(arg, 0.0F, 25.0F, "ice");
            break;
         case 170:
            aimShot(arg, -36.0F, 24.0F, "steps");
            break;
         case 180:
            aimShot(arg, 30.0F, 62.0F, "close");
            break;
         case 190:
            command(arg, "tp @s -20 ~ 18");
      }

      if (tick > 203 && tick <= 233) {
         arg.player.setYRot(-90.0F);
         arg.player.setPos(arg.player.getX() + 0.2, arg.player.getY(), arg.player.getZ());
      }

      switch (tick) {
         case 236:
            aimShot(arg, 90.0F, 55.0F, "prints");
            break;
         case 250:
            command(arg, "tp @s 0 ~ 0");
            command(arg, "time set 12200");
            WeatherRenderer.gpuMillis();
            break;
         case 270:
            aimShot(arg, -100.0F, 10.0F, "sunset");
            break;
         case 282:
            System.out.println("winter gpu sunset " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            command(arg, "time set 18000");
            break;
         case 310:
            aimShot(arg, 60.0F, 12.0F, "night");
            break;
         case 325:
            command(arg, "time set 6000");
            ((NumberSetting)findSetting(module, "Particles")).set(1.0);
            break;
         case 345:
            WeatherRenderer.gpuMillis();
            aimShot(arg, -60.0F, 6.0F, "heavy");
            break;
         case 357:
            System.out
               .println("winter gpu heavy " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            break;
         case 360:
            ((NumberSetting)findSetting(module, "Particles")).set(0.6);
            arg.player.setYRot(-90.0F);
            arg.player.setXRot(30.0F);
            break;
         case 380:
            WeatherRenderer.gpuMillis();
            break;
         case 440:
            System.out.println("winter gpu ground " + formatDouble(WeatherRenderer.gpuMillis()) + " ms");
            break;
         case 445:
            module.setEnabled(false);
            arg.stop();
            step = 99;
      }
   }

   private static void logFogGpu(String string) {
      System.out.println("fog gpu " + string + " " + formatDouble(VolumetricFogRenderer.gpuMillis()) + " ms");
   }

   private static void runBrightTest(Minecraft arg) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      Module module2 = module.getByName("FullBright");
      Module module3 = module.getByName("CustomTime");
      switch (tick) {
         case 1:
            command(arg, "gamemode creative");
            command(arg, "time set 6000");
            arg.player.setYRot(0.0F);
            arg.player.setXRot(15.0F);
            break;
         case 5:
            command(arg, "fill ~-4 ~-1 ~-4 ~4 ~4 ~4 minecraft:stone hollow");
            break;
         case 50:
            screenshot(arg, "bright-room-off");
            break;
         case 51:
            ((EnumSetting)findSetting(module2, "Mode")).set("Full");
            module2.setEnabled(true);
            break;
         case 80:
            screenshot(arg, "bright-room-full");
            checkGamma(arg, "room full", 15.0, 16.0);
            break;
         case 81:
            ((EnumSetting)findSetting(module2, "Mode")).set("Auto");
            break;
         case 130:
            screenshot(arg, "bright-room-auto");
            checkGamma(arg, "room auto", 6.5, 8.0);
            break;
         case 131:
            command(arg, "fill ~-4 ~ ~-4 ~4 ~4 ~4 minecraft:air");
            break;
         case 190:
            screenshot(arg, "bright-day-auto");
            checkGamma(arg, "day auto", 0.0, 1.05);
            break;
         case 191:
            ((NumberSetting)findSetting(module3, "Time")).set(0.0);
            module3.setEnabled(true);
            break;
         case 260:
            screenshot(arg, "bright-night-auto");
            checkGamma(arg, "night auto", 1.2, 1.7);
            long l2 = Math.floorMod(arg.level.getDayTime(), 24000L);
            boolean flag4 = l2 == 18000L;
            if (!flag4) {
               brightFailures++;
            }

            System.out
               .println(
                  "bright custom time "
                     + (flag4 ? "ok" : "FAIL")
                     + " timeOfDay="
                     + l2
               );
            break;
         case 261:
            module2.setEnabled(false);
            break;
         case 280:
            screenshot(arg, "bright-night-off");
            double d = (Double)arg.options.gamma().get();
            boolean flag3 = d >= 0.0 && d <= 1.0;
            if (!flag3) {
               brightFailures++;
            }

            System.out
               .println(
                  "bright gamma back "
                     + (flag3 ? "ok" : "FAIL")
                     + " gamma="
                     + d
               );
            break;
         case 281:
            module2.setEnabled(true);
            break;
         case 300:
            arg.options.save();
            String text = "?";

            for (String text2 : Files.readAllLines(arg.gameDirectory.toPath().resolve("options.txt"))) {
               if (text2.startsWith("gamma:")) {
                  text = text2.substring(6);
               }
            }

            boolean flag2 = !text.equals("?") && Double.parseDouble(text) <= 1.0;
            if (!flag2) {
               brightFailures++;
            }

            System.out
               .println(
                  "bright saved gamma "
                     + (flag2 ? "ok" : "FAIL")
                     + " options.txt gamma="
                     + text
                     + " live="
                     + arg.options.gamma().get()
               );
            break;
         case 301:
            module2.setEnabled(false);
            module3.setEnabled(false);
            break;
         case 310:
            long l = Math.floorMod(arg.level.getDayTime(), 24000L);
            boolean flag = l != 18000L;
            if (!flag) {
               brightFailures++;
            }

            System.out
               .println(
                  "bright server time back "
                     + (flag ? "ok" : "FAIL")
                     + " timeOfDay="
                     + l
               );
            screenshot(arg, "bright-time-off");
            System.out
               .println(
                  "bright test "
                     + (brightFailures == 0 ? "PASS" : "FAIL (" + brightFailures + ")")
               );
            arg.stop();
            step = 99;
      }
   }

   private static void checkGamma(Minecraft arg, String string, double d, double e) {
      double d2 = (Double)arg.options.gamma().get();
      boolean flag = d2 >= d && d2 <= e;
      if (!flag) {
         brightFailures++;
      }

      System.out
         .println(
            "bright "
               + string
               + (flag ? " ok" : " FAIL")
               + " gamma="
               + String.format(Locale.ROOT, "%.2f", d2)
               + " (want "
               + d
               + ".."
               + e
               + ")"
         );
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void checkStructures(Minecraft arg, String string, int i, int j) {
      Structures structures2 = Structures.get();
      int i2 = 0;

      try {
         for (Field field : BossHealthOverlay.class.getDeclaredFields()) {
            if (Map.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               i2 = ((Map)field.get(arg.gui.getBossOverlay())).size();
            }
         }
      } catch (ReflectiveOperationException reflectiveOperationException) {
         i2 = -1;
      }

      boolean flag = (i < 0 || structures2.count() == i) && i2 == j;
      if (!flag) {
         structureFailures++;
      }

      System.out
         .println(
            "structures "
               + string
               + (flag ? " ok" : " FAIL")
               + " count="
               + structures2.count()
               + " bars="
               + i2
               + " : "
               + structures2.describe()
         );
   }

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void giveWindLoadout(Minecraft arg, String string, String string2, int i) {
      command(arg, "clear @s");
      command(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
      command(
         arg,
         "item replace entity @s "
            + string
            + " with minecraft:wind_charge 8"
      );
      command(arg, "item replace entity @s " + string2 + " with minecraft:mace");
      arg.player.getInventory().setSelectedSlot(i);
   }

   private static void pressWindKey(Minecraft arg, Module module, int i, float f) {
      LocalPlayer player = arg.player;
      player.getInventory().setSelectedSlot(0);
      player.setXRot(f);
      gui = f;
      firedPitch = Float.NaN;
      startY = player.getY();
      peakY = startY;
      System.out
         .println(
            "wind press: onGround="
               + player.onGround()
               + " y="
               + formatDouble(player.getY())
               + " held="
               + player.getMainHandItem().getItem()
               + " slot="
               + player.getInventory().getSelectedSlot()
         );
      module.onKey(arg, i);
   }

   private static void logWindStatus(Minecraft arg, String string) {
      LocalPlayer player = arg.player;
      System.out
         .println(
            "wind "
               + string
               + " t"
               + tick
               + ": busy="
               + ServerHelper.busy()
               + " hand="
               + player.getMainHandItem().getItem()
               + " slot="
               + player.getInventory().getSelectedSlot()
               + " pitch="
               + formatDouble(player.getXRot())
               + " y="
               + formatDouble(player.getY())
               + " vy="
               + formatDouble(player.getDeltaMovement().y)
         );
   }

   private static void checkWindResult(Minecraft arg, String string, Item arg2, int i, int j, int k, double d, double e) {
      LocalPlayer player = arg.player;
      Inventory playerInventory = player.getInventory();
      ItemStack stack = playerInventory.getItem(i);
      boolean flag = true;
      StringBuilder stringBuilder = new StringBuilder();
      if (!player.getMainHandItem().is(arg2)) {
         flag = false;
         stringBuilder.append(" hand=").append(player.getMainHandItem().getItem());
      }

      if (!stack.is(Items.WIND_CHARGE) || stack.getCount() != j) {
         flag = false;
         stringBuilder.append(" charge@").append(i).append('=').append(stack);
      }

      if (playerInventory.getSelectedSlot() != k) {
         flag = false;
         stringBuilder.append(" slot=").append(playerInventory.getSelectedSlot());
      }

      if (Float.isNaN(firedPitch) || Math.abs(firedPitch - gui) > 0.01F) {
         flag = false;
         stringBuilder.append(" pitch=").append(formatDouble(firedPitch));
      }

      double d2 = peakY - startY;
      if (d2 < d || d2 > e) {
         flag = false;
         stringBuilder.append(" rose ")
            .append(formatDouble(d2))
            .append(" (want ")
            .append(formatDouble(d))
            .append("..")
            .append(formatDouble(e))
            .append(')');
      }

      if (ServerHelper.busy()) {
         flag = false;
         stringBuilder.append(" still busy");
      }

      if (!flag) {
         windFailures++;
      }

      System.out
         .println(
            "wind "
               + string
               + (flag ? " ok" : " FAIL" + stringBuilder)
               + "  (rose "
               + formatDouble(peakY - startY)
               + ", hand "
               + player.getMainHandItem().getItem()
               + ")"
         );
   }

   private static String formatDouble(double d) {
      return String.format(Locale.ROOT, "%.2f", d);
   }

   private static void advanceStep() {
      step++;
      tick = 0;
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out
         .println(
            "self test "
               + string
               + " @ "
               + arg.getFps()
               + " fps, screen="
               + (arg.screen == null ? "none" : arg.screen.getClass().getSimpleName())
         );
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }

   private static void pressKey(Screen arg, int i) {
      if (arg != null) {
         arg.keyPressed(new KeyEvent(i, 0, 0));
      }
   }

   private static void type(Screen arg, String string) {
      if (arg != null) {
         for (char ch : string.toCharArray()) {
            arg.charTyped(new CharacterEvent(ch, 0));
         }
      }
   }

   private static void clickAt(Screen arg, float f, float g, int i) throws Exception {
      if (arg instanceof ClickGuiScreen) {
         float f2 = guiFloat(arg, "originX");
         float f3 = guiFloat(arg, "originY");
         float f4 = guiFloat(arg, "scale");
         arg.mouseClicked(new MouseButtonEvent(f2 + f * f4, f3 + g * f4, new MouseButtonInfo(i, 0)), false);
      }
   }

   private static void scrollAt(Screen arg, float f, float g, double d) throws Exception {
      if (arg instanceof ClickGuiScreen) {
         float f2 = guiFloat(arg, "originX");
         float f3 = guiFloat(arg, "originY");
         float f4 = guiFloat(arg, "scale");
         arg.mouseScrolled(f2 + f * f4, f3 + g * f4, 0.0, d);
      }
   }

   private static float guiFloat(Object object, String string) throws Exception {
      Field field = object.getClass().getDeclaredField(string);
      field.setAccessible(true);
      return field.getFloat(object);
   }
}
