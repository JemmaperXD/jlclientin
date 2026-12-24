package jldlc.modules.player;

import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ThemeManager;
import jldlc.internal.HudManager;
import jldlc.internal.ChestMark;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.internal.ItemListKind;
import jldlc.internal.ContainerSlots;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.DeltaTracker;

public class ChestLooter extends Module {
   private static ChestLooter INSTANCE;
   private final SetSetting itemsSetting = this.add(
      new SetSetting(
         "Items",
         ItemListKind.ITEMS,
         "minecraft:diamond",
         "minecraft:diamond_block",
         "minecraft:netherite_ingot",
         "minecraft:netherite_scrap",
         "minecraft:ancient_debris",
         "minecraft:golden_apple",
         "minecraft:enchanted_golden_apple",
         "minecraft:totem_of_undying",
         "minecraft:elytra",
         "minecraft:ender_pearl",
         "minecraft:emerald",
         "minecraft:gold_ingot",
         "minecraft:experience_bottle",
         "minecraft:shulker_box",
         "minecraft:mace"
      )
   );
   private final KeybindSetting keybindSetting = this.add(new KeybindSetting("Key", 71));
   private final NumberSetting delaySetting = this.add(new NumberSetting("Delay", 85.0, 30.0, 300.0, 5.0).suffix("ms"));
   private final BoolSetting closeChestSetting = this.add(new BoolSetting("Close chest", true));
   private final BoolSetting markChestsSetting = this.add(new BoolSetting("Mark chests", true));
   private final BoolSetting notifySetting = this.add(new BoolSetting("Notify", true));
   private final ActionButtonsSetting marksSetting = this.add(
      new ActionButtonsSetting("Marks", new ActionButton("Clear marks", Icons.TRASH, ChestLooter::clearMarks))
   );
   private static final int ore = 1;
   private static final int orf = 2;
   private static final int DONE_MARK_COLOR = -45730;
   private static final int LEFT_MARK_COLOR = -15795;
   private static final int MAX_MARKS = 1024;
   private static final double MAX_MARK_DISTANCE = 160.0;
   private static final FontFace FONT = FontRegistry.medium(6.0F);
   private static final Map<BlockPos, ChestMark> marks = new HashMap<>();
   private static ClientLevel marksWorld;
   private static BlockPos lastUsedPos;
   private static long lastUseTime;
   private final ArrayDeque<Integer> pendingSlots = new ArrayDeque<>();
   private boolean looting;
   private boolean keyWasDown;
   private int containerId = -1;
   private int takenCount;
   private int totalCount;
   private int skippedCount;
   private long nextClickMs;
   private BlockPos chestPos;
   private String statusText;
   private long statusUntil;
   private long lastFrame = -1L;
   private final float[] scratchPoint = new float[2];
   private final float[] scratchSegment = new float[4];
   private final float[] scratchPoint2 = new float[2];
   public static final int MARK_NONE = 0;
   public static final int MARK_DONE = 1;
   public static final int MARK_LEFT = 2;
   private static final int[][] BOX_EDGES = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private final double[][] cornerPositions = new double[8][3];

   public ChestLooter() {
      super(
         "ChestLooter",
         "Takes your listed items from chests",
         Category.PLAYER
      );
      INSTANCE = this;
   }

   public static boolean busy() {
      return INSTANCE != null && INSTANCE.looting;
   }

   public static void onUseBlock(BlockPos arg) {
      lastUsedPos = arg.immutable();
      lastUseTime = System.currentTimeMillis();
   }

   public static boolean wantsItem(Item arg) {
      return INSTANCE != null && INSTANCE.itemsSetting.contains(BuiltInRegistries.ITEM.getKey(arg).toString());
   }

   public static boolean listEmpty() {
      return INSTANCE == null || INSTANCE.itemsSetting.size() == 0;
   }

   public static int markState(ClientLevel arg, BlockPos arg2) {
      if (arg != null && arg2 != null && marksWorld == arg) {
         ChestMark oqq2 = marks.get(arg2);
         return oqq2 == null ? 0 : oqq2.state();
      } else {
         return 0;
      }
   }

   public static void markFromOutside(ClientLevel arg, BlockPos arg2, boolean bl) {
      if (INSTANCE != null && INSTANCE.markChestsSetting.get() && arg != null && arg2 != null) {
         if (marksWorld != arg) {
            marks.clear();
            marksWorld = arg;
         }

         if (marks.size() >= 1024) {
            Iterator iter = marks.keySet().iterator();
            iter.next();
            iter.remove();
         }

         marks.put(arg2.immutable(), new ChestMark(bl ? 2 : 1, System.currentTimeMillis()));
      }
   }

   private static void clearMarks() {
      marks.clear();
   }

   public static void attach(Screen arg) {
      if (arg instanceof AbstractContainerScreen && ContainerSlots.isStorage(arg)) {
         ScreenEvents.afterRender(arg).register((AfterRender)(argx, arg2, i, j, f) -> {
            if (INSTANCE != null && INSTANCE.isEnabled()) {
               INSTANCE.drawStatus(arg2);
            }
         });
      }
   }

   @Override
   protected void onDisable() {
      this.looting = false;
      this.pendingSlots.clear();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (arg.level != marksWorld) {
         marksWorld = arg.level;
         marks.clear();
      }

      boolean flag = arg.screen instanceof AbstractContainerScreen && ContainerSlots.isStorage(arg.screen);
      boolean flag2 = flag && this.keybindSetting.isBound() && KeyCodes.isDown(arg, this.keybindSetting.get());
      if (flag2 && !this.keyWasDown && !this.looting && !ChestSorter.busy()) {
         this.startLooting(arg);
      }

      this.keyWasDown = flag2;
      if (this.looting) {
         if (arg.screen instanceof AbstractContainerScreen handledScreen && handledScreen.getMenu().containerId == this.containerId) {
            long l = System.currentTimeMillis();
            if (l >= this.nextClickMs) {
               AbstractContainerMenu handler = handledScreen.getMenu();
               Inventory playerInventory = arg.player.getInventory();

               while (!this.pendingSlots.isEmpty()) {
                  int i = this.pendingSlots.poll();
                  Slot slot = (Slot)handler.slots.get(i);
                  if (slot.hasItem() && this.isWanted(slot)) {
                     if (ContainerSlots.hasRoom(handler, playerInventory, slot.getItem())) {
                        ContainerSlots.click(arg, handler, i, 0, ClickType.QUICK_MOVE);
                        if (slot.hasItem() && this.isWanted(slot)) {
                           this.skippedCount++;
                        }

                        this.takenCount++;
                        this.statusText = Localization.s("Looter · taking ", "Лутер · забираю ")
                           + this.takenCount
                           + Localization.s(" of ", " из ")
                           + this.totalCount;
                        this.statusUntil = l + 1500L;
                        this.nextClickMs = l + this.delaySetting.getInt();
                        return;
                     }

                     this.skippedCount++;
                  }
               }

               this.finishLooting(arg, handledScreen);
            }
         } else {
            this.looting = false;
         }
      }
   }

   private boolean isWanted(Slot arg) {
      return this.itemsSetting.contains(BuiltInRegistries.ITEM.getKey(arg.getItem().getItem()).toString());
   }

   private void startLooting(Minecraft arg) {
      AbstractContainerScreen handledScreen = (AbstractContainerScreen)arg.screen;
      AbstractContainerMenu handler = handledScreen.getMenu();
      long l = System.currentTimeMillis();
      this.chestPos = lastUsedPos != null && l - lastUseTime < 5000L ? lastUsedPos : null;
      this.pendingSlots.clear();
      this.takenCount = 0;
      this.skippedCount = 0;
      if (this.itemsSetting.size() == 0) {
         this.alert(
            Localization.s(
               "The list is empty: pick items in the module",
               "Список пуст — выберите предметы в модуле"
            ),
            false
         );
      } else if (!handler.getCarried().isEmpty()) {
         this.alert(
            Localization.s("Put the item on the cursor down", "Уберите предмет с курсора"),
            false
         );
      } else {
         for (Slot slot : ContainerSlots.own(handler, arg.player.getInventory())) {
            if (slot.hasItem() && this.isWanted(slot)) {
               this.pendingSlots.add(slot.index);
            }
         }

         this.totalCount = this.pendingSlots.size();
         if (this.totalCount == 0) {
            this.statusText = Localization.s("Looter · nothing to take", "Лутер · брать нечего");
            this.statusUntil = l + 1800L;
            this.markChest(1);
         } else {
            this.looting = true;
            this.containerId = handler.containerId;
            this.nextClickMs = l;
         }
      }
   }

   private void finishLooting(Minecraft arg, AbstractContainerScreen<?> arg2) {
      this.looting = false;
      long l = System.currentTimeMillis();
      if (this.skippedCount > 0) {
         this.statusText = Localization.s("Looter · left ", "Лутер · осталось ")
            + this.skippedCount
            + Localization.s(" (no room)", " (нет места)");
         this.markChest(2);
         this.alert(
            Localization.s("Taken ", "Забрано ")
               + this.takenCount
               + Localization.s(", no room for ", ", не влезло: ")
               + this.skippedCount,
            false
         );
      } else {
         this.statusText = Localization.s("Looter · taken ", "Лутер · забрано ") + this.takenCount;
         this.markChest(1);
         this.alert(Localization.s("Taken ", "Забрано ") + this.takenCount, true);
         if (this.closeChestSetting.get()) {
            arg2.onClose();
         }
      }

      this.statusUntil = l + 2000L;
   }

   private void markChest(int i) {
      if (this.chestPos != null && this.markChestsSetting.get()) {
         if (marks.size() >= 1024) {
            Iterator iter = marks.keySet().iterator();
            iter.next();
            iter.remove();
         }

         marks.put(this.chestPos, new ChestMark(i, System.currentTimeMillis()));
      }
   }

   private void alert(String string, boolean bl) {
      if (this.notifySetting.get()) {
         HudManager.alert(this.getName(), string, bl ? Icons.CHECK : Icons.INFO, bl);
      }
   }

   private void drawStatus(GuiGraphics arg) {
      if (this.statusText != null && System.currentTimeMillis() <= this.statusUntil) {
         Draw2D.beginFrame();
         float f = FONT.width(this.statusText) + 16.0F;
         float f2 = 13.0F;
         float f3 = (arg.guiWidth() - f) * 0.5F;
         float f4 = 6.0F;
         Draw2D.shadow(arg, f3, f4 + 1.0F, f, f2, f2 * 0.5F, 6.0F, 1610612736);
         Draw2D.round(arg, f3, f4, f, f2, f2 * 0.5F, Colors.withAlpha(ThemeManager.window, 240));
         Draw2D.outline(arg, f3, f4, f, f2, f2 * 0.5F, 1.0F, ThemeManager.accent(150));
         FONT.drawCentered(arg, this.statusText, f3 + f * 0.5F, FONT.centerTop(f4 + f2 * 0.5F), -855307);
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      ChestLooter chestLooter = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (chestLooter != null
         && chestLooter.isEnabled()
         && chestLooter.markChestsSetting.get()
         && !marks.isEmpty()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != chestLooter.lastFrame) {
            chestLooter.lastFrame = FrameClock.frame();

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            Draw2D.beginBatch();

            try {
               long l = System.currentTimeMillis();

               for (Entry entry : marks.entrySet()) {
                  BlockPos pos = (BlockPos)entry.getKey();
                  if (!(usn2.distance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 160.0)) {
                     float f = Math.min(1.0F, (float)(l - ((ChestMark)entry.getValue()).at()) / 650.0F);
                     int i = ((ChestMark)entry.getValue()).state() == 1 ? -45730 : -15795;
                     chestLooter.drawMark(arg, usn2, pos, i, f);
                  }
               }
            } finally {
               Draw2D.endBatch();
            }
         }
      }
   }

   private void drawMark(GuiGraphics arg, CameraProjection arg2, BlockPos arg3, int i, float f) {
      double d = 0.06 * (1.0 - f);
      double d2 = arg3.getX() + 0.0625 - d;
      double d3 = arg3.getY() - d;
      double d4 = arg3.getZ() + 0.0625 - d;
      double d5 = arg3.getX() + 0.9375 + d;
      double d6 = arg3.getY() + 0.875 + d;
      double d7 = arg3.getZ() + 0.9375 + d;
      int i2 = Colors.withAlpha(i, Math.round(210.0F * f));
      double[][] ds = this.cornerPositions;

      for (int i3 = 0; i3 < 8; i3++) {
         ds[i3][0] = (i3 & 1) == 0 ? d2 : d5;
         ds[i3][1] = (i3 & 2) == 0 ? d3 : d6;
         ds[i3][2] = (i3 & 4) == 0 ? d4 : d7;
      }

      for (int[] is : BOX_EDGES) {
         double[] ds2 = ds[is[0]];
         double[] ds3 = ds[is[1]];
         if (arg2.projectSegment(ds2[0], ds2[1], ds2[2], ds3[0], ds3[1], ds3[2], 0.05F, this.scratchSegment, this.scratchPoint2)) {
            Draw2D.line(arg, this.scratchSegment[0], this.scratchSegment[1], this.scratchSegment[2], this.scratchSegment[3], 1.1F, i2);
         }
      }

      if (arg2.project(arg3.getX() + 0.5, arg3.getY() + 1.15, arg3.getZ() + 0.5, this.scratchPoint)) {
         Draw2D.circle(arg, this.scratchPoint[0], this.scratchPoint[1], 2.2F, Colors.withAlpha(i, Math.round(230.0F * f)));
      }
   }
}
