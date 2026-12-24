package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.concurrent.TimeUnit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class ClientContextSwitcher {
   private static final Minecraft CLIENT = Minecraft.getInstance();
   private static final long SOUND_OFFSET = UnsafeAccess.offsetOf(CLIENT, CLIENT.getSoundManager());
   private static final long PARTICLES_OFFSET = UnsafeAccess.offsetOf(CLIENT, CLIENT.particleEngine);
   private static final long MOUSE_OFFSET = UnsafeAccess.offsetOf(CLIENT, CLIENT.mouseHandler);
   private static final long LEVEL_RENDERER_OFFSET = UnsafeAccess.offsetOf(CLIENT, CLIENT.levelRenderer);
   private static final Field CAMERA_FIELD = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_1719",
      "Lnet/minecraft/class_1297;"
   );
   private static final Field COOLDOWN_FIELD = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_1752",
      "I"
   );
   private static final long CAMERA_OFFSET = CAMERA_FIELD == null ? -1L : UnsafeAccess.U.objectFieldOffset(CAMERA_FIELD);
   private static final long COOLDOWN_OFFSET = COOLDOWN_FIELD == null ? -1L : UnsafeAccess.U.objectFieldOffset(COOLDOWN_FIELD);
   private static final long KEY_DOWN_OFFSET;
   private static final long KEY_CLICKS_OFFSET;
   private static LocalPlayer savedPlayer;
   private static ClientLevel savedLevel;
   private static MultiPlayerGameMode savedGameMode;
   private static Screen savedScreen;
   private static HitResult savedHitResult;
   private static Entity savedTargeted;
   private static Entity savedCamera;
   private static Object savedSoundManager;
   private static Object savedParticles;
   private static Object savedMouse;
   private static Object savedLevelRenderer;
   private static Object savedBossBars;
   private static int savedCooldown;
   private static boolean holdsCooldown;
   private static BossHealthOverlay bossOverlay;
   private static SilentHitState previousSilentInput;
   private static boolean inputSwapped;
   private static boolean[] savedKeyDown = new boolean[0];
   private static int[] savedKeyClicks = new int[0];
   private static boolean keysSaved;
   private static boolean savedToggleCrouch;
   private static boolean savedToggleSprint;
   private static boolean savedAutoJump;
   private static double savedSensitivity;
   private static boolean optionsSaved;
   private static Object[] savedAddons;
   private static boolean addonsSaved;

   private ClientContextSwitcher() {
   }

   private static long[] findKeyOffsets() {
      long l = -1L;
      long l2 = -1L;

      try {
         KeyMapping keyBinding = UnsafeAccess.allocate(KeyMapping.class);

         for (Field field : KeyMapping.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
               long l3 = UnsafeAccess.U.objectFieldOffset(field);
               if (field.getType() == boolean.class && l < 0L) {
                  keyBinding.setDown(true);
                  boolean flag = UnsafeAccess.U.getBoolean(keyBinding, l3);
                  keyBinding.setDown(false);
                  if (flag && !UnsafeAccess.U.getBoolean(keyBinding, l3)) {
                     l = l3;
                  }
               } else if (field.getType() == int.class && l2 < 0L) {
                  UnsafeAccess.U.putInt(keyBinding, l3, 1);
                  if (keyBinding.consumeClick() && UnsafeAccess.U.getInt(keyBinding, l3) == 0) {
                     l2 = l3;
                  } else {
                     UnsafeAccess.U.putInt(keyBinding, l3, 0);
                  }
               }
            }
         }
      } catch (Throwable throwable) {
      }

      return new long[]{l >= 0L ? l : UnsafeAccess.offset(KeyMapping.class, boolean.class), l2 >= 0L ? l2 : UnsafeAccess.offset(KeyMapping.class, int.class)};
   }

   static boolean isActive() {
      return BotSessionState.active != null;
   }

   static BotClient current() {
      return BotSessionState.active;
   }

   static boolean holdsUseCooldown(BotClient arg) {
      return holdsCooldown && BotSessionState.active == arg;
   }

   static int useCooldown() {
      return COOLDOWN_OFFSET < 0L ? 0 : UnsafeAccess.U.getInt(CLIENT, COOLDOWN_OFFSET);
   }

   static void useCooldown(int i) {
      if (COOLDOWN_OFFSET >= 0L) {
         UnsafeAccess.U.putInt(CLIENT, COOLDOWN_OFFSET, i);
      }
   }

   static void click(KeyMapping arg) {
      if (BotSessionState.active != null) {
         UnsafeAccess.U.putInt(arg, KEY_CLICKS_OFFSET, UnsafeAccess.U.getInt(arg, KEY_CLICKS_OFFSET) + 1);
      }
   }

   private static Entity cameraEntity() {
      return CAMERA_OFFSET < 0L ? CLIENT.getCameraEntity() : (Entity)UnsafeAccess.U.getObject(CLIENT, CAMERA_OFFSET);
   }

   static void camera(Entity arg) {
      if (CAMERA_OFFSET >= 0L) {
         UnsafeAccess.U.putObject(CLIENT, CAMERA_OFFSET, arg);
      }
   }

   static boolean enter(BotClient arg) {
      if (BotSessionState.active == null && CLIENT.isSameThread()) {
         try {
            if (!BotSessionState.LOCK.tryLock() && !BotSessionState.LOCK.tryLock(60L, TimeUnit.MILLISECONDS)) {
               return false;
            }
         } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            return false;
         }

         savedPlayer = CLIENT.player;
         savedLevel = CLIENT.level;
         savedGameMode = CLIENT.gameMode;
         savedScreen = CLIENT.screen;
         savedHitResult = CLIENT.hitResult;
         savedTargeted = CLIENT.crosshairPickEntity;
         savedCamera = cameraEntity();
         savedSoundManager = UnsafeAccess.get(CLIENT, SOUND_OFFSET);
         savedParticles = UnsafeAccess.get(CLIENT, PARTICLES_OFFSET);
         savedMouse = UnsafeAccess.get(CLIENT, MOUSE_OFFSET);
         savedLevelRenderer = UnsafeAccess.get(CLIENT, LEVEL_RENDERER_OFFSET);
         bossOverlay = CLIENT.gui == null ? null : CLIENT.gui.getBossOverlay();
         Field field2 = BossBarAccess.field();

         try {
            savedBossBars = bossOverlay != null && field2 != null ? field2.get(bossOverlay) : null;
         } catch (ReflectiveOperationException reflectiveOperationException) {
            savedBossBars = null;
         }

         try {
            BotSessionState.active = arg;
            CLIENT.player = arg.player;
            CLIENT.level = arg.world;
            CLIENT.gameMode = arg.interaction;
            CLIENT.screen = arg.screen;
            CLIENT.hitResult = arg.crosshair;
            CLIENT.crosshairPickEntity = arg.targeted;
            camera(arg.camera);
            UnsafeAccess.put(CLIENT, SOUND_OFFSET, McDummyInstances.SOUND);
            UnsafeAccess.put(CLIENT, PARTICLES_OFFSET, McDummyInstances.PARTICLES);
            UnsafeAccess.put(CLIENT, MOUSE_OFFSET, McDummyInstances.MOUSE);
            UnsafeAccess.put(CLIENT, LEVEL_RENDERER_OFFSET, McDummyInstances.WORLD_RENDERER);
            if (bossOverlay != null && field2 != null && savedBossBars != null) {
               field2.set(bossOverlay, arg.bossBars);
            }

            previousSilentInput = CrosshairOverride.swap(arg.silent);
            inputSwapped = true;
            savedCooldown = useCooldown();
            holdsCooldown = COOLDOWN_OFFSET >= 0L;
            useCooldown(arg.itemUseCooldown);
            swapKeys(arg);
            swapOptions();
            Object[] objs = arg.fabricAddons;
            if (objs != null) {
               savedAddons = NetworkingAddonSwap.saveAddons();
               addonsSaved = true;
               NetworkingAddonSwap.restoreAddons(objs);
            }

            return true;
         } catch (Throwable throwable) {
            restoreClient(null);
            return false;
         }
      } else {
         return false;
      }
   }

   static void exit() {
      BotClient dtv2 = BotSessionState.active;
      if (dtv2 != null) {
         dtv2.player = CLIENT.player;
         dtv2.world = CLIENT.level;
         dtv2.interaction = CLIENT.gameMode;
         dtv2.screen = CLIENT.screen;
         dtv2.crosshair = CLIENT.hitResult;
         dtv2.targeted = CLIENT.crosshairPickEntity;
         dtv2.camera = cameraEntity();
         restoreClient(dtv2);
      }
   }

   private static void restoreClient(BotClient arg) {
      try {
         CLIENT.player = savedPlayer;
         CLIENT.level = savedLevel;
         CLIENT.gameMode = savedGameMode;
         CLIENT.screen = savedScreen;
         CLIENT.hitResult = savedHitResult;
         CLIENT.crosshairPickEntity = savedTargeted;
         camera(savedCamera);
         if (savedSoundManager != null) {
            UnsafeAccess.put(CLIENT, SOUND_OFFSET, savedSoundManager);
         }

         if (savedParticles != null) {
            UnsafeAccess.put(CLIENT, PARTICLES_OFFSET, savedParticles);
         }

         if (savedMouse != null) {
            UnsafeAccess.put(CLIENT, MOUSE_OFFSET, savedMouse);
         }

         if (savedLevelRenderer != null) {
            UnsafeAccess.put(CLIENT, LEVEL_RENDERER_OFFSET, savedLevelRenderer);
         }

         Field field2 = BossBarAccess.field();
         if (bossOverlay != null && field2 != null && savedBossBars != null) {
            try {
               field2.set(bossOverlay, savedBossBars);
            } catch (ReflectiveOperationException reflectiveOperationException) {
            }
         }

         if (inputSwapped) {
            CrosshairOverride.swap(previousSilentInput);
         }

         if (holdsCooldown) {
            if (arg != null) {
               arg.itemUseCooldown = useCooldown();
            }

            useCooldown(savedCooldown);
         }

         if (keysSaved) {
            restoreKeys(arg);
         }

         if (optionsSaved) {
            restoreOptions();
         }

         if (addonsSaved) {
            if (arg != null) {
               Object[] objs = NetworkingAddonSwap.saveAddons();
               if (objs != null) {
                  arg.fabricAddons = objs;
               }
            }

            NetworkingAddonSwap.restoreAddons(savedAddons);
         }
      } finally {
         savedPlayer = null;
         savedLevel = null;
         savedGameMode = null;
         savedScreen = null;
         savedHitResult = null;
         savedTargeted = null;
         savedCamera = null;
         savedSoundManager = null;
         savedParticles = null;
         savedMouse = null;
         savedLevelRenderer = null;
         savedBossBars = null;
         bossOverlay = null;
         previousSilentInput = null;
         inputSwapped = false;
         holdsCooldown = false;
         keysSaved = false;
         optionsSaved = false;
         savedAddons = null;
         addonsSaved = false;
         BotSessionState.active = null;
         BotSessionState.LOCK.unlock();
      }
   }

   private static void swapKeys(BotClient arg) {
      KeyMapping[] keyBindings = CLIENT.options.keyMappings;
      if (savedKeyDown.length != keyBindings.length) {
         savedKeyDown = new boolean[keyBindings.length];
         savedKeyClicks = new int[keyBindings.length];
      }

      arg.ensureKeys(keyBindings.length);

      for (int i = 0; i < keyBindings.length; i++) {
         savedKeyDown[i] = UnsafeAccess.U.getBoolean(keyBindings[i], KEY_DOWN_OFFSET);
         savedKeyClicks[i] = UnsafeAccess.U.getInt(keyBindings[i], KEY_CLICKS_OFFSET);
      }

      keysSaved = true;

      for (int i2 = 0; i2 < keyBindings.length; i2++) {
         UnsafeAccess.U.putBoolean(keyBindings[i2], KEY_DOWN_OFFSET, arg.keyPressed[i2]);
         UnsafeAccess.U.putInt(keyBindings[i2], KEY_CLICKS_OFFSET, arg.keyTimes[i2]);
      }
   }

   private static void restoreKeys(BotClient arg) {
      KeyMapping[] keyBindings = CLIENT.options.keyMappings;
      int i = Math.min(keyBindings.length, savedKeyDown.length);

      for (int i2 = 0; i2 < i; i2++) {
         KeyMapping keyBinding = keyBindings[i2];
         if (arg != null && i2 < arg.keyPressed.length) {
            arg.keyPressed[i2] = UnsafeAccess.U.getBoolean(keyBinding, KEY_DOWN_OFFSET);
            arg.keyTimes[i2] = UnsafeAccess.U.getInt(keyBinding, KEY_CLICKS_OFFSET);
         }

         UnsafeAccess.U.putBoolean(keyBinding, KEY_DOWN_OFFSET, savedKeyDown[i2]);
         UnsafeAccess.U.putInt(keyBinding, KEY_CLICKS_OFFSET, savedKeyClicks[i2]);
      }
   }

   private static void swapOptions() {
      Options options = CLIENT.options;
      savedToggleCrouch = (Boolean)options.toggleCrouch().get();
      savedToggleSprint = (Boolean)options.toggleSprint().get();
      savedAutoJump = (Boolean)options.autoJump().get();
      savedSensitivity = (Double)options.sensitivity().get();
      optionsSaved = true;
      BotClient dtv2 = BotSessionState.active;
      if (dtv2 != null) {
         options.sensitivity().set(dtv2.sensitivity());
      }

      if (savedToggleCrouch) {
         options.toggleCrouch().set(false);
      }

      if (savedToggleSprint) {
         options.toggleSprint().set(false);
      }

      if (savedAutoJump) {
         options.autoJump().set(false);
      }
   }

   private static void restoreOptions() {
      Options options = CLIENT.options;
      if (savedToggleCrouch) {
         options.toggleCrouch().set(true);
      }

      if (savedToggleSprint) {
         options.toggleSprint().set(true);
      }

      if (savedAutoJump) {
         options.autoJump().set(true);
      }

      options.sensitivity().set(savedSensitivity);
   }

   static {
      long[] ls = findKeyOffsets();
      KEY_DOWN_OFFSET = ls[0];
      KEY_CLICKS_OFFSET = ls[1];
   }
}
