package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.gui.screens.WheelScreen;
import jldlc.internal.CameraHook;
import jldlc.internal.WheelPage;
import jldlc.internal.WheelSlot;
import jldlc.internal.HudManager;
import jldlc.internal.QuickUseItem;
import jldlc.internal.BoundItemEntry;
import jldlc.internal.ItemUsePhase;
import jldlc.internal.MouseSensitivityGrid;
import jldlc.internal.Icons;
import jldlc.internal.BundleBorrower;
import jldlc.internal.InputHold;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.internal.SilentInventoryClicker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.combat.AutoMace;
import jldlc.modules.combat.KeyPearl;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.phys.HitResult.Type;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class ServerHelper extends Module {
   private static final String FUNTIME = "FunTime";
   private static final String HOLYWORLD = "HolyWorld";
   private static final String REALLYWORLD = "ReallyWorld";
   private static final int oya = 10;
   public static final long FLASH_MS = 700L;
   private static ServerHelper INSTANCE;
   public final EnumSetting serverSetting = this.add(
      new EnumSetting(
         "Server",
         "FunTime",
         "FunTime",
         "HolyWorld",
         "ReallyWorld"
      )
   );
   private final KeybindSetting wheelKey = this.add(new KeybindSetting("Item wheel"));
   private final BoolSetting maceAfterCharge = new BoolSetting("Булава после заряда", true);
   private final BoolSetting timedJump = new BoolSetting("Прыжок в тайминг", true);
   private final NumberSetting useDelay = this.add(
      new NumberSetting("Задержка использования", 0.0, 0.0, 1000.0, 25.0).suffix("ms")
   );
   private final List<QuickUseItem> quickItems = new ArrayList<>();
   private final InputHold inputHold = new InputHold(true);
   private final BundleBorrower bundleBorrower = new BundleBorrower();
   private boolean fromBundle;
   public QuickUseItem wheelPick;
   private QuickUseItem afterLanding;
   private QuickUseItem activeItem;
   private ItemUsePhase phase;
   private int itemSlot;
   private boolean inHotbar;
   private int savedSlot;
   private float savedPitch;
   private boolean attackHeld;
   private int timeoutTicks;
   private int lastSelectedSlot = -1;
   private int maceSlot = -1;
   private boolean aimRestored;
   private static final float oyx = 83.0F;
   private static final float oyy = 93.0F;
   private static final float oyz = 3.0F;
   private static final float oza = 40.0F;
   private static final float ozb = 65.0F;
   private static final float ozc = 1.6F;
   private static final float ozd = 1.2F;
   private static final float oze = 30.0F;
   private static final float ozf = 55.0F;
   private static final int ozg = 0;
   private static final int ozh = 1;
   private static final int ozi = 0;
   private static final int ozj = 1;
   private static final long ozk = 120L;
   private static final long ozl = 220L;
   private int delayTicks;
   private long useReadyAt;
   private boolean waitingUse;
   private long lockoutUntil;
   private QuickUseItem queuedItem;
   private float targetPitch;
   private float yawOffset;
   private float restorePitch;
   private float yawRemaining;
   private static final int ozt = 12;
   private int tickCount;
   private int jumpAtTick = -1;
   private boolean jumpHeld;
   private double lastMotionY;
   private float viewYawOffset;
   private float viewPitchOffset;

   public ServerHelper() {
      super(
         "ServerHelper",
         "Keys for FunTime, HolyWorld and ReallyWorld donate items: uses them straight from the inventory, plus a potion wheel",
         Category.PLAYER
      );
      INSTANCE = this;
      QuickUseItem oxf2 = this.registerItem("wind", "Заряд ветра", Items.WIND_CHARGE, null, null, true);
      oxf2.thenMace = true;
      oxf2.groundOnly = true;
      this.add(this.maceAfterCharge);
      this.add(this.timedJump);
      this.maceAfterCharge.activeWhen(oxf2.key::isBound);
      this.timedJump.activeWhen(oxf2.key::isBound);
      this.registerItem(
         "aura",
         "Божья аура",
         Items.PHANTOM_MEMBRANE,
         "божья аура",
         "FunTime",
         false
      );
      this.registerItem(
         "trap",
         "Трапка",
         Items.NETHERITE_SCRAP,
         "трапка",
         "FunTime",
         false
      );
      this.registerItem(
         "plast", "Пласт", Items.DRIED_KELP, "пласт", "FunTime", false
      );
      this.registerItem(
         "dust",
         "Явная пыль",
         Items.SUGAR,
         "явная",
         "FunTime",
         false
      );
      this.registerItem(
         "disorient",
         "Дезориентация",
         Items.ENDER_EYE,
         "дезориентация",
         "FunTime",
         false
      );
      this.registerItem(
         "snowball",
         "Снежок заморозка",
         Items.SNOWBALL,
         "снежок заморозка",
         "FunTime",
         false
      );
      this.registerItem(
         "hlopushka",
         "Хлопушка",
         Items.SPLASH_POTION,
         "хлопушка",
         "FunTime",
         false
      );
      this.registerItem(
         "holywater",
         "Святая вода",
         Items.SPLASH_POTION,
         "святая вода",
         "FunTime",
         true
      );
      this.registerItem(
         "anger",
         "Зелье гнева",
         Items.SPLASH_POTION,
         "зелье гнева",
         "FunTime",
         true
      );
      this.registerItem(
         "paladin",
         "Зелье паладина",
         Items.SPLASH_POTION,
         "зелье палладина",
         "FunTime",
         true
      );
      this.registerItem(
         "assassin",
         "Зелье ассасина",
         Items.SPLASH_POTION,
         "зелье ассасина",
         "FunTime",
         true
      );
      this.registerItem(
         "radiation",
         "Зелье радиации",
         Items.SPLASH_POTION,
         "зелье радиации",
         "FunTime",
         false
      );
      this.registerItem(
         "sleep",
         "Снотворное",
         Items.SPLASH_POTION,
         "снотворное",
         "FunTime",
         false
      );
      this.registerItem(
            "fireball",
            "Огненный шар",
            Items.FIRE_CHARGE,
            "огненный шар",
            "FunTime",
            false
         )
         .anyItem = true;
      this.registerItem(
         "hw.boomtrap",
         "Взрывная трапка",
         Items.PRISMARINE_SHARD,
         "взрывная трапка",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.trap",
         "Обычная трапка",
         Items.POPPED_CHORUS_FRUIT,
         "трапка",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.stun",
         "Стан",
         Items.NETHER_STAR,
         "стан",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.boom",
         "Взрывная штучка",
         Items.FIRE_CHARGE,
         "взрывная штучка",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.snowball",
         "Снежок заморозка HW",
         Items.SNOWBALL,
         "снежок заморозка",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.jack",
         "Светильник Джека",
         Items.JACK_O_LANTERN,
         "светильник джека",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.exp",
         "Пузырь опыта",
         Items.EXPERIENCE_BOTTLE,
         "пузырь опыта",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.bag1",
         "Рюкзак 1 уровня",
         Items.PINK_SHULKER_BOX,
         "рюкзак (i уровень)",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.bag2",
         "Рюкзак 2 уровня",
         Items.BLUE_SHULKER_BOX,
         "рюкзак (ii уровень)",
         "HolyWorld",
         false
      );
      this.registerItem(
         "hw.bag3",
         "Рюкзак 3 уровня",
         Items.RED_SHULKER_BOX,
         "рюкзак (iii уровень)",
         "HolyWorld",
         false
      );
      this.registerItem(
         "rw.antifly",
         "Анти полет",
         Items.FIREWORK_STAR,
         "анти полет",
         "ReallyWorld",
         false
      );
      this.registerItem(
         "rw.exp",
         "Свиток опыта",
         Items.FLOWER_BANNER_PATTERN,
         "свиток опыта",
         "ReallyWorld",
         false
      );
   }

   private QuickUseItem registerItem(String string, String string2, Item arg, String string3, String string4, boolean bl) {
      QuickUseItem oxf2 = new QuickUseItem(string, string2, arg, string3, string4, bl);
      if (string4 != null) {
         oxf2.key.visibleWhen(() -> this.serverSetting.is(string4));
      }

      this.add(oxf2.key);
      this.quickItems.add(oxf2);
      return oxf2;
   }

   private boolean isForCurrentServer(QuickUseItem arg) {
      return arg.server == null || this.serverSetting.is(arg.server);
   }

   public static ServerHelper get() {
      return INSTANCE;
   }

   public static boolean busy() {
      return INSTANCE != null && INSTANCE.activeItem != null;
   }

   @Override
   protected void onEnable() {
      this.activeItem = null;
      this.wheelPick = null;
      this.afterLanding = null;
      this.queuedItem = null;
   }

   @Override
   protected void onDisable() {
      this.afterLanding = null;
      this.queuedItem = null;
      this.cancel();
      this.releaseJump(this.mc);
      this.jumpAtTick = -1;
   }

   @Override
   public boolean keysAtStart() {
      return true;
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (i == this.wheelKey.get()) {
         this.openWheel(arg, i);
      } else {
         if (KeyCodes.mods(i) != 0) {
            this.suppressHotbarKey(arg, KeyCodes.baseKey(i));
         }

         boolean flag = this.activeItem != null || KeyPearl.busy();

         for (QuickUseItem oxf2 : this.quickItems) {
            if (oxf2.key.get() == i && this.isForCurrentServer(oxf2)) {
               if (flag) {
                  if (this.activeItem != oxf2 && arg.player != null && countItem(arg.player, oxf2) > 0) {
                     this.queuedItem = oxf2;
                     return;
                  }
               } else if (this.tryUse(arg, oxf2)) {
                  return;
               }
            }
         }
      }
   }

   private boolean tryUse(Minecraft arg, QuickUseItem arg2) {
      LocalPlayer player = arg.player;
      if (player != null && System.currentTimeMillis() < this.lockoutUntil && countItem(player, arg2) > 0) {
         this.queuedItem = arg2;
         return true;
      } else if (!arg2.groundOnly || player == null || player.onGround() || !player.isAlive()) {
         return this.startUse(arg, arg2);
      } else if (countItem(player, arg2) == 0) {
         HudManager.alert(
            Localization.t(arg2.name),
            Localization.s("Not in the inventory", "Нет в инвентаре"),
            Icons.POTION,
            false
         );
         return false;
      } else {
         if (this.afterLanding != arg2) {
            this.afterLanding = arg2;
            HudManager.alert(
               Localization.t(arg2.name), Localization.s("After landing", "После приземления"), Icons.CLOCK, false
            );
         }

         return true;
      }
   }

   private void openWheel(Minecraft arg, int i) {
      LocalPlayer player2 = arg.player;
      if (player2 != null && arg.screen == null) {
         final ArrayList list2 = new ArrayList();

         for (QuickUseItem oxf2 : this.quickItems) {
            if (oxf2.potion() && this.isForCurrentServer(oxf2) && countItem(player2, oxf2) > 0) {
               list2.add(oxf2);
            }
         }

         if (list2.isEmpty()) {
            HudManager.alert(
               this.getName(),
               Localization.s("No server potions on you", "Нет донат-зелий в инвентаре"),
               Icons.POTION,
               false
            );
         } else {
            arg.setScreen(
               new WheelScreen(
                  new WheelPage() {
                     @Override
                     public String title() {
                        return ServerHelper.this.serverSetting.get();
                     }

                     @Override
                     public List<WheelSlot> slots() {
                        ArrayList list = new ArrayList(list2.size());
                        LocalPlayer player = arg.player;

                        for (QuickUseItem var4x : (Iterable<QuickUseItem>)(list2)) {
                           int i2 = player == null ? 0 : ServerHelper.countItem(player, var4x);
                           ItemStack var6x = player == null ? ItemStack.EMPTY : ServerHelper.findStack(player, var4x);
                           float f = var6x.isEmpty() ? 0.0F : player.getCooldowns().getCooldownPercent(var6x, arg.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                           list.add(
                              new WheelSlot(
                                 var6x.isEmpty() ? new ItemStack(var4x.item) : var6x,
                                 Localization.t(var4x.name),
                                 "x" + i2,
                                 f,
                                 i2 > 0 && f <= 0.0F
                              )
                           );
                        }

                        return list;
                     }

                     @Override
                     public void pick(int i) {
                        if (ServerHelper.this.isEnabled() && i >= 0 && i < list2.size()) {
                           ServerHelper.this.wheelPick = (QuickUseItem)list2.get(i);
                        }
                     }
                  },
                  i
               )
            );
         }
      }
   }

   public static int countItem(LocalPlayer arg, QuickUseItem arg2) {
      Inventory playerInventory = arg.getInventory();
      int i = BundleBorrower.count(playerInventory, arg2::matches);

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = playerInventory.getItem(i2);
         if (arg2.matches(stack)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   public static ItemStack findStack(LocalPlayer arg, QuickUseItem arg2) {
      Inventory playerInventory = arg.getInventory();

      for (int i = 0; i < 36; i++) {
         if (arg2.matches(playerInventory.getItem(i))) {
            return playerInventory.getItem(i);
         }
      }

      return BundleBorrower.peek(playerInventory, arg2::matches);
   }

   private boolean startUse(Minecraft arg, QuickUseItem arg2) {
      LocalPlayer player = arg.player;
      if (player != null && player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu) {
         int i = findItemSlot(player, arg2);
         ItemStack stack = i >= 0 ? player.getInventory().getItem(i) : BundleBorrower.peek(player.getInventory(), arg2::matches);
         if (stack.isEmpty()) {
            HudManager.alert(
               Localization.t(arg2.name),
               Localization.s("Not in the inventory", "Нет в инвентаре"),
               Icons.POTION,
               false
            );
            return false;
         } else if (player.getCooldowns().isOnCooldown(stack)) {
            HudManager.alert(Localization.t(arg2.name), Localization.s("Cooldown", "Кулдаун"), Icons.CLOCK, false);
            return true;
         } else if (KeyBindingHelper.getBoundKeyOf(arg.options.keyUse).equals(InputConstants.UNKNOWN)) {
            HudManager.alert(
               Localization.t(arg2.name),
               Localization.s("Right click isn't bound", "Не назначена ПКМ"),
               Icons.KEYBOARD,
               false
            );
            return true;
         } else {
            Inventory playerInventory = player.getInventory();
            this.activeItem = arg2;
            this.itemSlot = i;
            this.fromBundle = i < 0;
            this.inHotbar = !this.fromBundle && i < 9;
            this.savedSlot = playerInventory.getSelectedSlot();
            this.savedPitch = player.getXRot();
            this.targetPitch = Math.min(90.0F, randomFloat(83.0F, 93.0F));
            this.yawOffset = randomFloat(-3.0F, 3.0F);
            this.yawRemaining = this.yawOffset;
            this.timeoutTicks = 0;
            this.maceSlot = -1;
            this.aimRestored = false;
            this.delayTicks = 0;
            this.waitingUse = false;
            this.useReadyAt = 0L;
            if (this.inHotbar) {
               this.phase = ItemUsePhase.SELECT;
            } else if (this.canClickInventory(player)) {
               if (!this.takeOutItem(arg)) {
                  return true;
               }

               this.phase = ItemUsePhase.USE;
               this.delayTicks = randomInt(0, 1);
               this.beginUseDelay();
            } else {
               this.phase = ItemUsePhase.PREPARE;
            }

            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.tickCount++;
      this.lastSelectedSlot = arg.player.getInventory().getSelectedSlot();
      this.releaseJump(arg);
      this.releaseAttack(arg);
      this.processQueued(arg);
      this.runPhase(arg);
      this.windChargeJump(arg);
   }

   private void processQueued(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (this.afterLanding != null && (!player.isAlive() || player.isSpectator())) {
         this.afterLanding = null;
      }

      if (this.activeItem == null && !KeyPearl.busy() && arg.screen == null) {
         if (this.afterLanding != null && player.onGround()) {
            QuickUseItem oxf4 = this.afterLanding;
            this.afterLanding = null;
            this.startUse(arg, oxf4);
         } else if (this.wheelPick != null) {
            QuickUseItem oxf3 = this.wheelPick;
            this.wheelPick = null;
            this.startUse(arg, oxf3);
         } else {
            if (this.queuedItem != null && System.currentTimeMillis() >= this.lockoutUntil) {
               QuickUseItem oxf2 = this.queuedItem;
               this.queuedItem = null;
               this.tryUse(arg, oxf2);
            }
         }
      }
   }

   private void runPhase(Minecraft arg) {
      if (this.activeItem != null) {
         LocalPlayer player = arg.player;
         if (player.isAlive() && player.containerMenu == player.inventoryMenu && arg.screen == null) {
            switch (this.phase) {
               case SELECT:
                  Inventory playerInventory = player.getInventory();
                  boolean flag = playerInventory.getSelectedSlot() != this.itemSlot;
                  if (flag) {
                     playerInventory.setSelectedSlot(this.itemSlot);
                  }

                  this.phase = ItemUsePhase.USE;
                  this.delayTicks = 0;
                  if (flag) {
                     this.beginUseDelay();
                  }

                  if (this.waitingUse) {
                     this.aimForSelf(player);
                     return;
                  }

                  if (flag && randomInt(0, 1) > 0) {
                     this.aimForSelf(player);
                  } else {
                     this.triggerUse(arg, player);
                  }
                  break;
               case PREPARE:
                  this.holdInput(arg, player);
                  this.aimForSelf(player);
                  break;
               case USE:
                  if (this.waitingUse) {
                     if (System.currentTimeMillis() < this.useReadyAt) {
                        if (!this.inHotbar) {
                           this.holdInput(arg, player);
                        }

                        this.aimForSelf(player);
                        return;
                     }

                     this.waitingUse = false;
                  }

                  if (this.delayTicks > 0) {
                     this.delayTicks--;
                     if (!this.inHotbar) {
                        this.holdInput(arg, player);
                     }

                     this.aimForSelf(player);
                     return;
                  }

                  this.triggerUse(arg, player);
                  break;
               case SWAP_BACK:
               default:
                  this.holdInput(arg, player);
                  break;
               case RESTORE:
                  if (this.delayTicks > 0) {
                     this.delayTicks--;
                     return;
                  }

                  this.runRestore(arg, player);
            }
         } else {
            this.cancel();
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.lastMotionY = arg.player.getDeltaMovement().y;
      if (this.activeItem != null) {
         LocalPlayer player = arg.player;
         if (this.phase == ItemUsePhase.PREPARE) {
            if (!this.fromBundle && !this.activeItem.matches(player.getInventory().getItem(this.itemSlot))) {
               this.cancel();
            } else if (this.canClickInventory(player)) {
               if (this.takeOutItem(arg)) {
                  this.phase = ItemUsePhase.USE;
                  this.delayTicks = randomInt(0, 1);
                  this.beginUseDelay();
               }
            } else if (++this.timeoutTicks > 10) {
               this.cancel();
            }
         } else if (this.phase == ItemUsePhase.SWAP_BACK && this.delayTicks > 0) {
            this.delayTicks--;
         } else if (this.phase == ItemUsePhase.SWAP_BACK) {
            boolean flag = this.fromBundle ? player.containerMenu == player.inventoryMenu && this.inputHold.idle(player) : SilentInventoryClicker.canClick(player) && this.inputHold.idle(player);
            if (flag) {
               if (this.fromBundle) {
                  this.bundleBorrower.giveBack(arg);
               } else {
                  SilentInventoryClicker.click(arg, this.itemSlot, this.savedSlot);
               }

               if (this.shouldTakeMace() && player.inventoryMenu.getCarried().isEmpty()) {
                  int i = findMaceSlot(player, this.savedSlot);
                  if (i >= 9) {
                     SilentInventoryClicker.click(arg, i, this.savedSlot);
                  } else if (i >= 0) {
                     player.getInventory().setSelectedSlot(i);
                  }
               }

               SilentInventoryClicker.close(arg);
               this.inputHold.release(arg);
               this.timeoutTicks = 0;
               if (this.activeItem.self) {
                  this.phase = ItemUsePhase.RESTORE;
               } else {
                  this.cancel();
               }
            } else if (++this.timeoutTicks > 10) {
               this.cancel();
            }
         } else if (this.phase == ItemUsePhase.RESTORE && this.maceSlot >= 0) {
            if (this.canClickInventory(player)) {
               SilentInventoryClicker.swap(arg, this.maceSlot, player.getInventory().getSelectedSlot());
               this.maceSlot = -1;
               this.inputHold.release(arg);
               if (this.aimRestored) {
                  this.cancel();
               }
            } else if (++this.timeoutTicks > 10) {
               this.maceSlot = -1;
               this.inputHold.release(arg);
            }
         }
      }
   }

   private void beginUseDelay() {
      double ms = this.useDelay.get();
      if (ms > 0.5) {
         this.useReadyAt = System.currentTimeMillis() + Math.round(ms);
         this.waitingUse = true;
      } else {
         this.useReadyAt = 0L;
         this.waitingUse = false;
      }
   }

   private void triggerUse(Minecraft arg, LocalPlayer arg2) {
      Inventory playerInventory = arg2.getInventory();
      if (!this.inHotbar) {
         this.holdInput(arg, arg2);
      } else if (playerInventory.getSelectedSlot() != this.itemSlot) {
         playerInventory.setSelectedSlot(this.itemSlot);
      }

      if (this.aimForSelf(arg2)) {
         if (this.activeItem.self) {
            this.restorePitch = Mth.clamp(this.savedPitch + randomFloat(-1.6F, 1.6F), -90.0F, 90.0F);
            this.yawRemaining = randomFloat(-1.2F, 1.2F) - (this.yawOffset - this.yawRemaining);
         }

         if (!this.activeItem.matches(arg2.getMainHandItem())) {
            if (this.inHotbar) {
               this.cancel();
            } else {
               this.timeoutTicks = 0;
               this.phase = ItemUsePhase.SWAP_BACK;
            }
         } else {
            if (arg2.isUsingItem()) {
               arg.gameMode.releaseUsingItem(arg2);
            }

            if (arg.gameMode.isDestroying()) {
               arg.gameMode.stopDestroyBlock();
               arg.options.keyAttack.setDown(false);
               this.attackHeld = true;
            }

            for (KeyMapping keyBinding : arg.options.keyHotbarSlots) {
               while (keyBinding.consumeClick()) {
               }
            }

            KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyUse));
            this.activeItem.usedAt = System.currentTimeMillis();
            if (this.activeItem.thenMace && this.timedJump.get() && arg2.onGround()) {
               this.jumpAtTick = this.tickCount + 12;
            }

            this.timeoutTicks = 0;
            this.phase = this.inHotbar ? ItemUsePhase.RESTORE : ItemUsePhase.SWAP_BACK;
            this.delayTicks = this.inHotbar ? randomInt(0, 1) : randomInt(0, 1);
         }
      }
   }

   private void releaseAttack(Minecraft arg) {
      if (this.attackHeld) {
         this.attackHeld = false;
         if (arg.options != null && arg.getWindow() != null) {
            arg.options.keyAttack.setDown(KeyCodes.isPhysicallyDown(arg, arg.options.keyAttack));
         }
      }
   }

   private void runRestore(Minecraft arg, LocalPlayer arg2) {
      Inventory playerInventory = arg2.getInventory();
      if (this.inHotbar) {
         if (playerInventory.getSelectedSlot() == this.itemSlot && this.itemSlot != this.savedSlot) {
            playerInventory.setSelectedSlot(this.savedSlot);
         }

         this.inHotbar = false;
         if (this.shouldTakeMace() && playerInventory.getSelectedSlot() == this.savedSlot) {
            int i = findMaceSlot(arg2, this.savedSlot);
            if (i >= 9) {
               this.maceSlot = i;
            } else if (i >= 0) {
               playerInventory.setSelectedSlot(i);
            }
         }
      }

      this.aimRestored = !this.activeItem.self || this.aimToward(arg2, this.restorePitch, 30.0F, 55.0F);
      if (this.maceSlot >= 0) {
         this.holdInput(arg, arg2);
      } else {
         if (this.aimRestored) {
            this.cancel();
         }
      }
   }

   private boolean takeOutItem(Minecraft arg) {
      if (!this.fromBundle) {
         SilentInventoryClicker.swap(arg, this.itemSlot, this.savedSlot);
         return true;
      } else if (!this.bundleBorrower.take(arg, this.activeItem::matches, this.savedSlot)) {
         HudManager.alert(
            Localization.t(this.activeItem.name),
            Localization.s("No room to take it out", "Некуда достать из мешка"),
            Icons.POTION,
            false
         );
         this.cancel();
         return false;
      } else {
         if (!this.bundleBorrower.cursorHeld(arg.player)) {
            SilentInventoryClicker.close(arg);
         }

         return true;
      }
   }

   private void cancel() {
      LocalPlayer player = this.mc.player;
      if (this.bundleBorrower.active() && player != null) {
         this.bundleBorrower.giveBack(this.mc);
         SilentInventoryClicker.close(this.mc);
      }

      this.inputHold.release(this.mc);
      this.releaseAttack(this.mc);
      if (this.activeItem != null && this.inHotbar && player != null) {
         Inventory playerInventory = player.getInventory();
         if (playerInventory.getSelectedSlot() == this.itemSlot && this.itemSlot != this.savedSlot) {
            playerInventory.setSelectedSlot(this.savedSlot);
         }
      }

      if (this.activeItem != null) {
         this.lockoutUntil = System.currentTimeMillis() + 120L + ThreadLocalRandom.current().nextLong(101L);
      }

      this.activeItem = null;
      this.phase = null;
      this.maceSlot = -1;
      this.delayTicks = 0;
      this.waitingUse = false;
      this.useReadyAt = 0L;
      this.viewYawOffset = 0.0F;
      this.viewPitchOffset = 0.0F;
      CameraHook.releaseView();
   }

   private static int randomInt(int i, int j) {
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      double d = (threadLocalRandom.nextDouble() + threadLocalRandom.nextDouble()) * 0.5;
      return i + (int)Math.round(d * (j - i));
   }

   private void windChargeJump(Minecraft arg) {
      if (this.jumpAtTick >= 0) {
         LocalPlayer player = arg.player;
         if (this.tickCount <= this.jumpAtTick && player.onGround() && !(player.getDeltaMovement().y - this.lastMotionY > 0.5)) {
            for (WindCharge windCharge : arg.level
               .getEntitiesOfClass(WindCharge.class, player.getBoundingBox().inflate(2.0, 3.0, 2.0), arg2 -> arg2.getOwner() == null || arg2.getOwner() == player)) {
               Vec3 vec = windCharge.position();
               Vec3 vec2 = vec.add(windCharge.getDeltaMovement().scale(2.0));
               BlockHitResult hit = arg.level.clip(new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, windCharge));
               if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                  this.jumpAtTick = -1;
                  if (arg.screen == null) {
                     arg.options.keyJump.setDown(true);
                     this.jumpHeld = true;
                  }

                  return;
               }
            }
         } else {
            this.jumpAtTick = -1;
         }
      }
   }

   private void releaseJump(Minecraft arg) {
      if (this.jumpHeld) {
         this.jumpHeld = false;
         if (arg.options != null && arg.getWindow() != null) {
            arg.options.keyJump.setDown(KeyCodes.isPhysicallyDown(arg, arg.options.keyJump));
         }
      }
   }

   private boolean shouldTakeMace() {
      return this.activeItem.thenMace && this.maceAfterCharge.get() && !AutoMace.takesWindMace();
   }

   private static int findMaceSlot(LocalPlayer arg, int i) {
      Inventory playerInventory = arg.getInventory();
      if (playerInventory.getItem(i).is(Items.MACE)) {
         return i;
      } else {
         for (int i2 = 0; i2 < 36; i2++) {
            if (playerInventory.getItem(i2).is(Items.MACE)) {
               return i2;
            }
         }

         return -1;
      }
   }

   private void suppressHotbarKey(Minecraft arg, int i) {
      for (KeyMapping keyBinding : arg.options.keyHotbarSlots) {
         Key obj = KeyBindingHelper.getBoundKeyOf(keyBinding);
         if (obj.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM && obj.getValue() == i) {
            while (keyBinding.consumeClick()) {
            }
         }
      }

      if (!ModuleManager.startPhase()) {
         Inventory playerInventory = arg.player.getInventory();
         int i2 = playerInventory.getSelectedSlot();
         if (this.lastSelectedSlot >= 0 && i2 != this.lastSelectedSlot && i2 < arg.options.keyHotbarSlots.length) {
            Key obj2 = KeyBindingHelper.getBoundKeyOf(arg.options.keyHotbarSlots[i2]);
            if (obj2.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM && obj2.getValue() == i) {
               playerInventory.setSelectedSlot(this.lastSelectedSlot);
            }
         }
      }
   }

   private void holdInput(Minecraft arg, LocalPlayer arg2) {
      this.inputHold.hold(arg);
      if (arg2.isUsingItem()) {
         arg.gameMode.releaseUsingItem(arg2);
      }
   }

   private boolean aimForSelf(LocalPlayer arg) {
      return !this.activeItem.self || this.aimToward(arg, this.targetPitch, 40.0F, 65.0F);
   }

   private boolean aimToward(LocalPlayer arg, float f, float g, float h) {
      float f2 = f - arg.getXRot();
      float f3 = randomFloat(g, h);
      boolean flag = Math.abs(f2) <= f3;
      float f4 = flag ? 1.0F : f3 / Math.abs(f2);
      double d = MouseSensitivityGrid.multiplier();
      float f5 = quantize(flag ? f2 : Math.signum(f2) * f3, d);
      float f6 = quantize(this.yawRemaining * f4, d);
      float f7 = arg.getXRot();
      arg.setXRot(Mth.clamp(arg.getXRot() + f5, -90.0F, 90.0F));
      arg.setYRot(arg.getYRot() + f6);
      this.yawRemaining -= f6;
      this.viewYawOffset += f6;
      this.viewPitchOffset = this.viewPitchOffset + (arg.getXRot() - f7);
      CameraHook.viewOffset(this.viewYawOffset, this.viewPitchOffset);
      return flag;
   }

   private static float quantize(float f, double d) {
      return d > 0.0 ? MouseSensitivityGrid.quantize(f, d) : f;
   }

   private static float randomFloat(float f, float g) {
      return f + ThreadLocalRandom.current().nextFloat() * (g - f);
   }

   private boolean canClickInventory(LocalPlayer arg) {
      return SilentInventoryClicker.canClick(arg) && this.inputHold.idle(arg) && !arg.isUsingItem();
   }

   private static int findItemSlot(LocalPlayer arg, QuickUseItem arg2) {
      Inventory playerInventory = arg.getInventory();
      int i = playerInventory.getSelectedSlot();
      if (arg2.matches(playerInventory.getItem(i))) {
         return i;
      } else {
         for (int i2 = 0; i2 < 36; i2++) {
            if (arg2.matches(playerInventory.getItem(i2))) {
               return i2;
            }
         }

         return -1;
      }
   }

   public static String normalizeText(String string) {
      return string.toLowerCase(Locale.ROOT).replace('ё', 'е');
   }

   public List<BoundItemEntry> entries(float f) {
      ArrayList list = new ArrayList();
      LocalPlayer player = this.mc.player;
      if (player == null) {
         return list;
      } else {
         Inventory playerInventory = player.getInventory();

         for (QuickUseItem oxf2 : this.quickItems) {
            if (oxf2.key.isBound() && this.isForCurrentServer(oxf2)) {
               int i = BundleBorrower.count(playerInventory, oxf2::matches);
               ItemStack stack = ItemStack.EMPTY;

               for (int i2 = 0; i2 < 36; i2++) {
                  ItemStack stack2 = playerInventory.getItem(i2);
                  if (oxf2.matches(stack2)) {
                     i += stack2.getCount();
                     if (stack.isEmpty()) {
                        stack = stack2;
                     }
                  }
               }

               if (stack.isEmpty() && i > 0) {
                  stack = BundleBorrower.peek(playerInventory, oxf2::matches);
               }

               float f2 = stack.isEmpty() ? 0.0F : player.getCooldowns().getCooldownPercent(stack, f);
               list.add(
                  new BoundItemEntry(
                     oxf2.id,
                     oxf2.name,
                     stack.isEmpty() ? new ItemStack(oxf2.item) : stack,
                     i,
                     oxf2.key.get(),
                     f2,
                     oxf2.usedAt,
                     this.activeItem == oxf2 || this.afterLanding == oxf2
                  )
               );
            }
         }

         return list;
      }
   }
}
