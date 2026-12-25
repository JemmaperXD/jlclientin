package jldlc;

import jldlc.config.ConfigManager;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.LanguageScreen;
import jldlc.gui.screens.MainMenuScreen;
import jldlc.gui.screens.WelcomeScreen;
import jldlc.internal.EmergencyShutdown;
import jldlc.internal.FabricCleanup;
import jldlc.internal.BotManager;
import jldlc.internal.BotSessionState;
import jldlc.internal.MetricsRecorderHook;
import jldlc.internal.CameraHook;
import jldlc.internal.JldlcMenuSelfTest;
import jldlc.internal.Lifecycle;
import jldlc.internal.LookSelfTest;
import jldlc.internal.MenuSelfTest;
import jldlc.internal.GameplaySelfTest;
import jldlc.internal.SplashSelfTest;
import jldlc.internal.VideoSelfTest;
import jldlc.internal.MenuSettingsStore;
import jldlc.internal.NeuroStatusHud;
import jldlc.internal.HudManager;
import jldlc.internal.NowPlaying;
import jldlc.internal.PotionsHud;
import jldlc.internal.ServerStatsTracker;
import jldlc.internal.TargetHud;
import jldlc.internal.VanillaButtonSkin;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.AutoEndModule;
import jldlc.internal.AuctionRateLimiter;
import jldlc.internal.AnarchyJoinQueue;
import jldlc.internal.WalkRouteRenderer;
import jldlc.internal.SilentView;
import jldlc.internal.DiamondOreRenderer;
import jldlc.internal.MaceChargeIndicator;
import jldlc.internal.ItemTagRenderer;
import jldlc.internal.NametagRenderer;
import jldlc.internal.TrainingCoordinator;
import jldlc.internal.PartyMarksHud;
import jldlc.internal.EntityFxRenderer;
import jldlc.internal.WeatherRenderer;
import jldlc.internal.ClientSoundPlayer;
import jldlc.internal.WeatherSoundEngine;
import jldlc.internal.HiddenModuleNames;
import jldlc.internal.AsyncFileWriter;
import jldlc.internal.Localization;
import jldlc.internal.OptionOverride;
import jldlc.internal.ForwardKeyHold;
import jldlc.internal.NarratorKeyInterceptor;
import jldlc.internal.WaypointHudRenderer;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.combat.NoFriendDamage;
import jldlc.modules.misc.ChatTweaks;
import jldlc.modules.misc.ClientSounds;
import jldlc.modules.misc.NameProtect;
import jldlc.modules.misc.Optimization;
import jldlc.modules.misc.XRay;
import jldlc.modules.movement.GuiMove;
import jldlc.modules.player.AuctionHelper;
import jldlc.modules.player.AutoAccept;
import jldlc.modules.player.AutoCollector;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.AutoSell;
import jldlc.modules.player.ChestLooter;
import jldlc.modules.player.FreeCam;
import jldlc.modules.player.ItemScroller;
import jldlc.modules.player.ShulkerPreview;
import jldlc.modules.player.Structures;
import jldlc.modules.render.Animations;
import jldlc.modules.render.Arrows;
import jldlc.modules.render.AspectRatio;
import jldlc.modules.render.BlockESP;
import jldlc.modules.render.BlockOutline;
import jldlc.modules.render.JumpCircles;
import jldlc.modules.render.Lyrics;
import jldlc.modules.render.MobESP;
import jldlc.modules.render.NoRender;
import jldlc.modules.render.PlayerESP;
import jldlc.modules.render.Predictions;
import jldlc.modules.render.ShowInvisible;
import jldlc.modules.render.SoulESP;
import jldlc.modules.render.TargetESP;
import jldlc.modules.render.TransparentFriends;
import jldlc.modules.render.WardenHelper;
import jldlc.modules.render.Weather;
import jldlc.net.CloudStore;
import jldlc.net.PartyManager;
import jldlc.splash.ClientLoad;
import jldlc.splash.Splash;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Game;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AfterEntities;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BeforeBlockOutline;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BeforeEntities;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.EndExtraction;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.EndMain;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BeforeInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseDrag;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseRelease;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

public final class Jldlc {
   public static final String NAME = "jldlc";
   public static final String VERSION = "2.0.0";
   private static final Jldlc INSTANCE = new Jldlc();
   private static final AtomicBoolean STARTED = new AtomicBoolean(false);
   private ModuleManager moduleManager;
   private int openGuiKey = 344;
   private boolean openGuiKeyLast = false;
   private boolean languageAsked;
   private volatile boolean initialized;

   public static Jldlc getInstance() {
      return INSTANCE;
   }

   public void start() {
      if (STARTED.compareAndSet(false, true)) {
         CloudStore.init();
         Minecraft client = Minecraft.getInstance();
         boolean injection = client == null || !client.isSameThread();
         ClientLoad.start(this::boot, injection);
      }
   }

   private void boot() {
      if (Lifecycle.isStopping()) {
         return;
      }
      this.moduleManager = new ModuleManager();
      ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
      TrainingCoordinator.install();

      try {
         WorldRenderEvents.END_MAIN.register((EndMain)context -> {
            this.onWorldRender();
            EntityFxRenderer.endMain();
         });
      } catch (Throwable throwable12) {
         System.out.println("[jldlc] world render hook unavailable: " + throwable12);
      }

      try {
         Cosmetics.install();
      } catch (Throwable throwable11) {
         System.out.println("[jldlc] cosmetics unavailable: " + throwable11);
      }

      try {
         WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> EntityFxRenderer.afterEntities());
         EntityFxRenderer.fadeHookReady();
      } catch (Throwable throwable10) {
         System.out.println("[jldlc] entity render hook unavailable, no transparency: " + throwable10);
      }

      try {
         WorldRenderEvents.BEFORE_ENTITIES.register((BeforeEntities)context -> WeatherRenderer.captureDepth(false));
         WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> WeatherRenderer.captureDepth(true));
      } catch (Throwable throwable9) {
         System.out.println("[jldlc] entity depth hooks unavailable: " + throwable9);
      }

      try {
         WorldRenderEvents.END_EXTRACTION.register((EndExtraction)context -> {
            NametagRenderer.hideVanilla(context.worldState());
            Optimization.afterExtraction(context.worldState());
            NoRender.afterExtraction(context.worldState());
            PlayerESP.afterExtraction(context.worldState());
            MobESP.afterExtraction(context.worldState());
            Cosmetics.afterExtraction(context.worldState());
            TransparentFriends.afterExtraction(context.worldState());
            ShowInvisible.afterExtraction(context.worldState());
            EntityFxRenderer.afterExtraction(context.worldState());
            Weather.afterExtraction(context.worldState());
            NameProtect.afterExtraction(context.worldState());
         });
      } catch (Throwable throwable8) {
         System.out
            .println(
               "[jldlc] "
                  + "extraction hook unavailable, vanilla tags stay: "
                  + throwable8
            );
      }

      try {
         WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((BeforeBlockOutline)(context, outline) -> BlockOutline.vanilla());
      } catch (Throwable throwable7) {
         System.out.println("[jldlc] block outline hook unavailable, vanilla's stays: " + throwable7);
      }

      try {
         ClientReceiveMessageEvents.GAME.register((Game)(message, overlay) -> {
            if (!overlay) {
               AutoAccept.onMessage(message);
               AutoCollector.onMessage(message);
               AutoMine.onMessage(message);
               AutoEndModule.onMessage(message);
               AutoSell.onMessage(message);
               AuctionHelper.onMessage(message);
               AncientFarmerModule.onMessage(message);
            }
         });
      } catch (Throwable throwable6) {
         System.out.println("[jldlc] chat events unavailable, " + HiddenModuleNames.a() + " can't read requests: " + throwable6);
      }

      try {
         ClientSendMessageEvents.COMMAND.register(AuctionRateLimiter::observe);
      } catch (Throwable throwable5) {
         System.out.println("[jldlc] command events unavailable, typed auction commands aren't counted: " + throwable5);
      }

      try {
         ClientSendMessageEvents.ALLOW_COMMAND.register(AnarchyJoinQueue::allow);
      } catch (Throwable throwable4) {
         System.out.println("[jldlc] command events unavailable, typed /an isn't queued: " + throwable4);
      }

      try {
         MenuSettingsStore.load();
      } catch (Throwable throwable3) {
         System.out.println("[jldlc] can't load menu settings: " + throwable3);
      }

      String active = ConfigManager.active();
      if (ConfigManager.LOAD_ON_START.get() && active != null && ConfigManager.exists(active)) {
         try {
            ConfigManager.load(active);
            System.out.println("[jldlc] loaded config " + active);
         } catch (Throwable throwable2) {
            System.out.println("[jldlc] can't load config " + active + ": " + throwable2);
         }
      }

      Optimization optimization = this.moduleManager.get(Optimization.class);
      if (optimization != null && !optimization.isEnabled()) {
         optimization.setEnabled(true);
      }

      registerHud();

      try {
         ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
            AsyncFileWriter.flush();
            BotManager.get().persist();
            ConfigManager.autoSave();
            MenuSettingsStore.save();
            CloudStore.flushNow();
            NowPlaying.shutdown();
            NarratorKeyInterceptor.shutdown(client);
            ClientSoundPlayer.shutdown();
            WeatherSoundEngine.shutdown();
         });
      } catch (Throwable throwable) {
         System.out.println("[jldlc] stop hook unavailable: " + throwable);
      }

      GameplaySelfTest.install();
      SplashSelfTest.install();
      MenuSelfTest.install();
      VideoSelfTest.install();
      LookSelfTest.install();
      JldlcMenuSelfTest.install();
      this.initialized = true;
      System.out.println("[jldlc] initialized v2.0.0");
      Lifecycle.startThread("Reference Handler-1", () -> {
         while (!Lifecycle.isStopping()) {
            try {
               Thread.sleep(15000L);
               if (!EmergencyShutdown.armed() && this.moduleManager != null) {
                  for (Module m : this.moduleManager.getModules()) {
                     try {
                        m.wipeCache();
                     } catch (Throwable var4x) {
                     }
                  }
               }
            } catch (InterruptedException var5x) {
               return;
            } catch (Throwable var6x) {
            }
         }
      });
   }

   public void injected() {
   }

   /** Called once per frame after vanilla mouse movement has been applied. */
   public void onInjectedFrame() {
      if (EmergencyShutdown.armed() || Lifecycle.isStopping()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || this.moduleManager == null || mc.player == null || mc.level == null) {
         return;
      }
      this.moduleManager.onFrame(mc);
   }

   /** Called once per game tick from the injected Minecraft bridge. */
   public void onInjectedTick() {
      if (EmergencyShutdown.armed() || Lifecycle.isStopping()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) {
         return;
      }
      // The injected tick hook runs at the HEAD of Minecraft.tick() (same
      // point as Fabric's START_CLIENT_TICK). END_CLIENT_TICK is registered
      // on the Fabric event so modules keep the exact original start/end
      // timing across the whole game tick.
      this.onStartTick(mc);
   }

   public void teardown() {
      this.initialized = false;
      this.moduleManager = null;
      this.openGuiKeyLast = false;
      this.languageAsked = false;
   }

   private static void registerHud() {
      Module.onToggle(HudManager::moduleToggled);
      Module.onToggle(ClientSounds::toggled);
      boolean registry = false;

      try {
         HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("jldlc", "aspect_ratio"), AspectRatio::render);
         HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "weather_drops"), Weather::hud);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "mace_charge"), MaceChargeIndicator::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "party_marks"), PartyMarksHud::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "waypoints"), WaypointHudRenderer::render);
         HudElementRegistry.attachElementAfter(
            VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "nt"), NametagRenderer::render
         );
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "item_tags"), ItemTagRenderer::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "structures"), Structures::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "target_esp"), TargetESP::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "arrows"), Arrows::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "predictions"), Predictions::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "soul_esp"), SoulESP::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "jump_circles"), JumpCircles::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "player_esp"), PlayerESP::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "mob_esp"), MobESP::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "block_esp"), BlockESP::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "mine_xray"), DiamondOreRenderer::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "route_line"), WalkRouteRenderer::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "debris_xray"), XRay::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "loot_marks"), ChestLooter::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "warden_timers"), WardenHelper::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "lyrics"), Lyrics::render);
         HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("jldlc", "outline"), BlockOutline::render);
         HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("jldlc", "hud"), HudManager::render);
         HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("jldlc", "neuro"), NeuroStatusHud::render);
         registry = true;
      } catch (Throwable throwable7) {
         System.out.println("[jldlc] HUD registry unavailable (" + throwable7 + "), using the HUD callback");

         try {
            HudRenderCallback.EVENT.register(AspectRatio::render);
            HudRenderCallback.EVENT.register(BlockOutline::render);
            HudRenderCallback.EVENT.register(Lyrics::render);
            HudRenderCallback.EVENT.register(BlockESP::render);
            HudRenderCallback.EVENT.register(DiamondOreRenderer::render);
            HudRenderCallback.EVENT.register(WalkRouteRenderer::render);
            HudRenderCallback.EVENT.register(XRay::render);
            HudRenderCallback.EVENT.register(ChestLooter::render);
            HudRenderCallback.EVENT.register(WardenHelper::render);
            HudRenderCallback.EVENT.register(MobESP::render);
            HudRenderCallback.EVENT.register(PlayerESP::render);
            HudRenderCallback.EVENT.register(JumpCircles::render);
            HudRenderCallback.EVENT.register(SoulESP::render);
            HudRenderCallback.EVENT.register(Predictions::render);
            HudRenderCallback.EVENT.register(Arrows::render);
            HudRenderCallback.EVENT.register(TargetESP::render);
            HudRenderCallback.EVENT.register(Structures::render);
            HudRenderCallback.EVENT.register(ItemTagRenderer::render);
            HudRenderCallback.EVENT.register(NametagRenderer::render);
            HudRenderCallback.EVENT.register(WaypointHudRenderer::render);
            HudRenderCallback.EVENT.register(PartyMarksHud::render);
            HudRenderCallback.EVENT.register(MaceChargeIndicator::render);
            HudRenderCallback.EVENT.register(HudManager::render);
            HudRenderCallback.EVENT.register(NeuroStatusHud::render);
         } catch (Throwable throwable6) {
            System.out.println("[jldlc] no HUD hook, the HUD and waypoints won't be drawn: " + throwable6);
         }
      }

      if (registry) {
         try {
            replaceHud(VanillaHudElements.STATUS_EFFECTS, vanilla -> (ctx, tickCounter) -> {
               if (!PotionsHud.hidesVanilla() && !NoRender.hidesEffectIcons()) {
                  vanilla.render(ctx, tickCounter);
               }
            });
            replaceHud(VanillaHudElements.SCOREBOARD, vanilla -> (ctx, tickCounter) -> {
               if (!NoRender.hidesScoreboard() && !NameProtect.sidebar(ctx, Minecraft.getInstance())) {
                  vanilla.render(ctx, tickCounter);
               }
            });
            replaceHud(VanillaHudElements.BOSS_BAR, vanilla -> (ctx, tickCounter) -> {
               if (!NoRender.hidesBossBar()) {
                  NameProtect.bossBars(Minecraft.getInstance(), () -> vanilla.render(ctx, tickCounter));
               }
            });
            replaceHud(
               VanillaHudElements.TITLE_AND_SUBTITLE,
               vanilla -> (ctx, tickCounter) -> NameProtect.titles(Minecraft.getInstance(), () -> vanilla.render(ctx, tickCounter))
            );
            replaceHud(
               VanillaHudElements.OVERLAY_MESSAGE,
               vanilla -> (ctx, tickCounter) -> NameProtect.titles(Minecraft.getInstance(), () -> vanilla.render(ctx, tickCounter))
            );
            replaceHud(
               VanillaHudElements.PLAYER_LIST,
               vanilla -> (ctx, tickCounter) -> NameProtect.playerList(Minecraft.getInstance(), () -> vanilla.render(ctx, tickCounter))
            );
            replaceHud(VanillaHudElements.AIR_BAR, vanilla -> (ctx, tickCounter) -> {
               if (!NoRender.hidesAir()) {
                  vanilla.render(ctx, tickCounter);
               }
            });
            replaceHud(VanillaHudElements.MISC_OVERLAYS, vanilla -> (ctx, tickCounter) -> {
               if (!NoRender.hidesPumpkin(Minecraft.getInstance())) {
                  vanilla.render(ctx, tickCounter);
               }
            });
         } catch (Throwable throwable5) {
            System.out.println("[jldlc] can't take over parts of the vanilla HUD: " + throwable5);
         }
      }

      try {
         ScreenEvents.BEFORE_INIT.register((BeforeInit)(client, screen, width, height) -> {
            if (!BotSessionState.isActive()) {
               if (screen instanceof OptionsSubScreen) {
                  OptionOverride.releaseAll();
               }
            }
         });
      } catch (Throwable throwable4) {
         System.out
            .println(
               "[jldlc] "
                  + "screen events unavailable, options show brightness: "
                  + throwable4
            );
      }

      try {
         ScreenEvents.AFTER_INIT
            .register(
               (AfterInit)(client, screen, width, height) -> {
                  if (!BotSessionState.isActive()) {
                     if (EmergencyShutdown.armed()) {
                        if (EmergencyShutdown.ours(screen)) {
                           EmergencyShutdown.shut(client, screen);
                        }
                     } else {
                        if (screen instanceof TitleScreen && Splash.MENU && client.getOverlay() == null) {
                           client.schedule(() -> {
                              if (client.screen == screen) {
                                 client.setScreen(new MainMenuScreen());
                              }
                           });
                        }

                        NameProtect.attach(screen);
                        VanillaButtonSkin.attach(screen);
                        AuctionHelper.attach(screen);
                        Animations.attach(screen);
                        ItemScroller.attach(screen);
                        GuiMove.attach(screen);
                        ShulkerPreview.attach(screen);
                        ChestLooter.attach(screen);
                        ChatTweaks.attach(screen);
                        if (screen instanceof ChatScreen) {
                           ScreenMouseEvents.allowMouseClick(screen)
                              .register((AllowMouseClick)(s, click) -> !HudManager.mouseClicked(click.x(), click.y(), click.button()));
                           ScreenMouseEvents.allowMouseDrag(screen)
                              .register((AllowMouseDrag)(s, click, dx, dy) -> !HudManager.mouseDragged(click.x(), click.y()));
                           ScreenMouseEvents.allowMouseRelease(screen).register((AllowMouseRelease)(s, click) -> !HudManager.mouseReleased());
                        }
                     }
                  }
               }
            );
      } catch (Throwable throwable3) {
         System.out.println("[jldlc] screen events unavailable, the HUD can't be moved in the chat: " + throwable3);
      }

      try {
         AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hit) -> {
            if (BotSessionState.isActive()) {
               return InteractionResult.PASS;
            } else {
               if (world.isClientSide()) {
                  if (TrainingCoordinator.onAttack(player, entity, hit)) {
                     return InteractionResult.FAIL;
                  }

                  if (FreeCam.active() || NoFriendDamage.blocks(entity)) {
                     return InteractionResult.FAIL;
                  }

                  TargetHud.onAttack(entity);
                  TargetESP.onAttack(entity);
                  SoulESP.onAttack(entity);
                  ClientSounds.hit(entity);
               }

               return InteractionResult.PASS;
            }
         });
      } catch (Throwable throwable2) {
         System.out.println("[jldlc] attack event unavailable, the target HUD only follows the crosshair: " + throwable2);
      }

      try {
         AttackBlockCallback.EVENT
            .register(
               (AttackBlockCallback)(player, world, hand, pos, side) -> (InteractionResult)(world.isClientSide() && !BotSessionState.isActive() && FreeCam.active()
                  ? InteractionResult.FAIL
                  : InteractionResult.PASS)
            );
         UseBlockCallback.EVENT.register((UseBlockCallback)(player, world, hand, hit) -> {
            if (!world.isClientSide() || BotSessionState.isActive()) {
               return InteractionResult.PASS;
            } else if (FreeCam.active()) {
               return InteractionResult.FAIL;
            } else {
               ChestLooter.onUseBlock(hit.getBlockPos());
               return InteractionResult.PASS;
            }
         });
         UseItemCallback.EVENT
            .register(
               (UseItemCallback)(player, world, hand) -> (InteractionResult)(world.isClientSide() && !BotSessionState.isActive() && FreeCam.active()
                  ? InteractionResult.FAIL
                  : InteractionResult.PASS)
            );
         UseEntityCallback.EVENT
            .register(
               (UseEntityCallback)(player, world, hand, entity, hit) -> (InteractionResult)(world.isClientSide() && !BotSessionState.isActive() && FreeCam.active()
                  ? InteractionResult.FAIL
                  : InteractionResult.PASS)
            );
      } catch (Throwable throwable) {
         System.out.println("[jldlc] interaction events unavailable: " + throwable);
      }
   }

   private static void replaceHud(Identifier id, Function<HudElement, HudElement> replacer) {
      FabricCleanup.rememberHudLayer(id);
      HudElementRegistry.replaceElement(id, replacer);
   }

   private void onStartTick(Minecraft mc) {
      MetricsRecorderHook.ensure(mc);
      CameraHook.install(mc);
      if (this.moduleManager != null && mc.player != null && mc.level != null && !EmergencyShutdown.armed() && !Lifecycle.isStopping()) {
         SilentView.INSTANCE.begin(mc);
         if (mc.screen == null) {
            this.moduleManager.onStartKeys(mc);
         }

         ForwardKeyHold.settle(mc);
         this.moduleManager.onStartTick(mc);
      }
   }

   private void onEndTick(Minecraft mc) {
      if (this.moduleManager != null) {
         SilentView.INSTANCE.end(mc);
         AnarchyJoinQueue.tick(mc);
         if (EmergencyShutdown.armed()) {
            this.moduleManager.dropKeys();
            if (EmergencyShutdown.ours(mc.screen)) {
               EmergencyShutdown.shut(mc, mc.screen);
            }
         } else {
            Splash.tick(mc);
            this.askLanguage(mc);
            NarratorKeyInterceptor.tick(mc);
            boolean down = mc.getWindow() != null && InputConstants.isKeyDown(mc.getWindow(), this.openGuiKey);
            if (down && !this.openGuiKeyLast && mc.screen == null) {
               mc.setScreen(new ClickGuiScreen());
               ClientSounds.menu(true);
            }

            this.openGuiKeyLast = down;
            ServerStatsTracker.tick(mc);
            PartyManager.tick(mc);
            if (mc.player != null && mc.level != null) {
               if (mc.screen == null) {
                  this.moduleManager.onKeys(mc);
               } else {
                  this.moduleManager.dropKeys();
               }

               this.moduleManager.onEndTick(mc);
            } else {
               NowPlaying.tick(false);
            }
         }
      }
   }

   private void askLanguage(Minecraft mc) {
      if (!this.languageAsked && !Localization.chosen() && !Boolean.getBoolean("jldlc.selftest")) {
         if (this.initialized && !Splash.pending() && mc.getOverlay() == null) {
            if (mc.screen instanceof TitleScreen || mc.screen instanceof MainMenuScreen) {
               this.languageAsked = true;
               mc.setScreen(new WelcomeScreen(null));
            } else if (mc.screen instanceof WelcomeScreen) {
               this.languageAsked = true;
            } else if (mc.screen == null && mc.player != null) {
               this.languageAsked = true;
               mc.setScreen(new LanguageScreen(null));
            }
         }
      }
   }

   private void onWorldRender() {
      Minecraft mc = Minecraft.getInstance();
      if (this.moduleManager != null && mc.player != null && mc.level != null && !EmergencyShutdown.armed()) {
         if (mc.screen == null) {
            this.moduleManager.pollKeys(mc);
         }

         this.moduleManager.onWorldRender(mc);
      }
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public int getOpenGuiKey() {
      return this.openGuiKey;
   }

   public void setOpenGuiKey(int openGuiKey) {
      this.openGuiKey = openGuiKey;
   }
}
