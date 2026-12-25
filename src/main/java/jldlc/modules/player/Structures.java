package jldlc.modules.player;

import jldlc.internal.JLog;
import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.internal.GlassTheme;
import jldlc.internal.ThemeManager;
import jldlc.internal.HudManager;
import jldlc.internal.TrapKind;
import jldlc.internal.StructureMarker;
import jldlc.internal.BlurLayer;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.EasingFunctions;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Localization;
import jldlc.internal.PacketChannelHook;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;

public class Structures extends Module {
   private static final Set<Block> TRAP_BLOCKS = Set.of(
      Blocks.QUARTZ_BLOCK,
      Blocks.DEAD_TUBE_CORAL_BLOCK,
      Blocks.INFESTED_MOSSY_STONE_BRICKS,
      Blocks.PURPUR_PILLAR,
      Blocks.END_STONE_BRICKS,
      Blocks.NETHER_BRICKS,
      Blocks.GILDED_BLACKSTONE,
      Blocks.PRISMARINE_BRICKS,
      Blocks.ICE,
      Blocks.NETHER_WART_BLOCK,
      Blocks.RESPAWN_ANCHOR,
      Blocks.NETHERITE_BLOCK,
      Blocks.WHITE_STAINED_GLASS,
      Blocks.BLACK_CONCRETE,
      Blocks.POLISHED_BASALT
   );
   private static final int pcb = 2;
   private static final int pcc = 2;
   private static final long MIN_LEFT_MS = 200L;
   private static final long DEATH_GRACE_MS = 400L;
   private static final FontFace FONT = FontRegistry.semibold(6.4F);
   private static final float MARKER_HEIGHT = 13.0F;
   private static final float ICON_GAP = 4.5F;
   private static final float ICON_X = 9.0F;
   private static final float pcj = 3.5F;
   private static Structures INSTANCE;
   private static Field bossBarField;
   private static boolean bossBarUnavailable;
   private final Set<BlockPos> pendingBlocks = ConcurrentHashMap.newKeySet();
   private final Map<BlockPos, Integer> placedBlocks = new HashMap<>();
   private final List<StructureMarker> markers = new ArrayList<>();
   private volatile boolean listening;
   private ClientLevel lastWorld;
   private int tick;

   public Structures() {
      super("Structures", "Timers over traps and plasts", Category.PLAYER);
      INSTANCE = this;
      PacketChannelHook.listen(this::onPacket);
   }

   @Override
   protected void onEnable() {
      this.lastWorld = this.mc.level;
      this.listening = true;
      if (this.mc.level != null) {
         PacketChannelHook.ensure(this.mc);
      }
   }

   @Override
   protected void onDisable() {
      this.listening = false;
      this.clearMarkers();
      this.pendingBlocks.clear();
   }

   private void clearMarkers() {
      for (StructureMarker pbw2 : this.markers) {
         removeBossBar(pbw2);
      }

      this.markers.clear();
      this.placedBlocks.clear();
   }

   private void onPacket(Packet<?> arg) {
      if (this.listening) {
         if (arg instanceof ClientboundSectionBlocksUpdatePacket chunkDeltaUpdateS2CPacket) {
            chunkDeltaUpdateS2CPacket.runUpdates(this::onBlockUpdate);
         } else if (arg instanceof ClientboundBlockUpdatePacket blockUpdateS2CPacket) {
            this.onBlockUpdate(blockUpdateS2CPacket.getPos(), blockUpdateS2CPacket.getBlockState());
         }
      }
   }

   private void onBlockUpdate(BlockPos arg, BlockState arg2) {
      ClientLevel world = this.mc.level;
      if (world != null && TRAP_BLOCKS.contains(arg2.getBlock())) {
         if (world.hasChunk(arg.getX() >> 4, arg.getZ() >> 4) && !TRAP_BLOCKS.contains(world.getBlockState(arg).getBlock())) {
            this.pendingBlocks.add(arg.immutable());
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      PacketChannelHook.ensure(arg);
      this.tick++;
      if (arg.level != this.lastWorld) {
         this.clearMarkers();
         this.lastWorld = arg.level;
      }

      Iterator iter = this.pendingBlocks.iterator();

      while (iter.hasNext()) {
         this.placedBlocks.put((BlockPos)iter.next(), this.tick);
         iter.remove();
      }

      if (!this.placedBlocks.isEmpty()) {
         this.buildClusters();
      }

      this.updateMarkers(arg);
   }

   private void buildClusters() {
      HashSet set = new HashSet<>(this.placedBlocks.keySet());
      ArrayDeque arrayDeque = new ArrayDeque();

      while (!set.isEmpty()) {
         BlockPos pos = (BlockPos)set.iterator().next();
         set.remove(pos);
         arrayDeque.add(pos);
         ArrayList list = new ArrayList();
         int i = Integer.MAX_VALUE;
         int i2 = Integer.MIN_VALUE;

         while (!arrayDeque.isEmpty()) {
            BlockPos pos2 = (BlockPos)arrayDeque.poll();
            list.add(pos2);
            int i3 = this.placedBlocks.get(pos2);
            i = Math.min(i, i3);
            i2 = Math.max(i2, i3);

            for (int i4 = -2; i4 <= 2; i4++) {
               for (int i5 = -2; i5 <= 2; i5++) {
                  for (int i6 = -2; i6 <= 2; i6++) {
                     BlockPos pos3 = pos2.offset(i4, i5, i6);
                     if (set.remove(pos3)) {
                        arrayDeque.add(pos3);
                     }
                  }
               }
            }
         }

         if (this.tick - i2 >= 2) {
            for (BlockPos pos4 : (Iterable<BlockPos>)(list)) {
               this.placedBlocks.remove(pos4);
            }

            this.addMarker(list, System.currentTimeMillis() - (this.tick - i) * 50L);
         }
      }
   }

   private void addMarker(List<BlockPos> list, long l) {
      BoundingBox blockBox = (BoundingBox)BoundingBox.encapsulatingPositions(list).orElse(null);
      if (blockBox != null) {
         for (TrapKind pbs2 : TrapKind.values()) {
            if (pbs2.matches(blockBox, list)) {
               this.markers.removeIf(arg2 -> {
                  if (arg2.box.equals(blockBox)) {
                     removeBossBar(arg2);
                     return true;
                  } else {
                     return false;
                  }
               });
               this.markers.add(new StructureMarker(pbs2, blockBox, list, l));
               return;
            }
         }
      }
   }

   private void updateMarkers(Minecraft arg) {
      long l = System.currentTimeMillis();
      BlockPos pos = arg.player.blockPosition();
      Iterator iter = this.markers.iterator();

      while (iter.hasNext()) {
         StructureMarker pbw2 = (StructureMarker)iter.next();
         if (pbw2.deadAt == 0L && isBroken(arg.level, pbw2)) {
            pbw2.deadAt = l;
         }

         if (pbw2.left(l) > 0L && (pbw2.deadAt == 0L || l - pbw2.deadAt <= 400L)) {
            if (pbw2.deadAt == 0L && pbw2.box.isInside(pos)) {
               showBossBar(pbw2, l);
            } else {
               removeBossBar(pbw2);
            }
         } else {
            removeBossBar(pbw2);
            iter.remove();
         }
      }
   }

   private static boolean isBroken(ClientLevel arg, StructureMarker arg2) {
      int i = 0;

      for (BlockPos pos : arg2.blocks) {
         if (!arg.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return false;
         }

         if (!TRAP_BLOCKS.contains(arg.getBlockState(pos).getBlock())) {
            i++;
         }
      }

      return i * 2 > arg2.blocks.size();
   }

   private static void showBossBar(StructureMarker arg, long l) {
      Map map = bossBarMap();
      if (map != null) {
         long l2 = Math.max(0L, arg.left(l));
         MutableComponent message = Component.literal(
            Localization.t(arg.kind.title) + " — " + formatSeconds(l2) + Localization.s(" s", " сек")
         );
         float f = Math.min(1.0F, (float)l2 / (float)arg.kind.duration);
         if (arg.bar == null) {
            arg.bar = new LerpingBossEvent(UUID.randomUUID(), message, f, BossBarColor.WHITE, BossBarOverlay.PROGRESS, false, false, false);
         } else {
            arg.bar.setName(message);
            arg.bar.setProgress(f);
         }

         map.putIfAbsent(arg.bar.getId(), arg.bar);
      }
   }

   private static void removeBossBar(StructureMarker arg) {
      if (arg.bar != null) {
         Map map = bossBarMap();
         if (map != null) {
            map.remove(arg.bar.getId());
         }

         arg.bar = null;
      }
   }

   private static Map<UUID, LerpingBossEvent> bossBarMap() {
      Minecraft client = Minecraft.getInstance();
      if (!bossBarUnavailable && client.gui != null) {
         try {
            if (bossBarField == null) {
               for (Field field : BossHealthOverlay.class.getDeclaredFields()) {
                  if (!Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType())) {
                     field.setAccessible(true);
                     bossBarField = field;
                     break;
                  }
               }

               if (bossBarField == null) {
                  throw new IllegalStateException("boss bar map not found");
               }
            }

            return (Map<UUID, LerpingBossEvent>)bossBarField.get(client.gui.getBossOverlay());
         } catch (Throwable throwable) {
            bossBarUnavailable = true;
            JLog.out.println("boss bars unavailable: " + throwable);
            return null;
         }
      } else {
         return null;
      }
   }

   private static String formatSeconds(long l) {
      long l2 = Math.round(l / 100.0);
      return l2 / 10L + "." + l2 % 10L;
   }

   public static Structures get() {
      return INSTANCE;
   }

   public int count() {
      return this.markers.size();
   }

   public String describe() {
      StringBuilder stringBuilder = new StringBuilder();
      long l = System.currentTimeMillis();

      for (StructureMarker pbw2 : this.markers) {
         stringBuilder.append(pbw2.kind.name())
            .append('@')
            .append(pbw2.box.getCenter().toShortString())
            .append(' ')
            .append(formatSeconds(Math.max(0L, pbw2.left(l))))
            .append(pbw2.bar != null ? " bar" : "")
            .append(pbw2.deadAt != 0L ? " dead" : "")
            .append("; ");
      }

      return stringBuilder.toString();
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Structures structures = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (structures != null && structures.isEnabled() && !structures.markers.isEmpty() && client.level != null && client.player != null && !client.options.hideGui) {
         FrameClock.observe(arg);
         float f = FrameClock.delta();
         ThemeManager.update(f * (float)ThemeManager.ANIMATION.get());
         float f2 = arg.guiWidth();
         float f3 = arg.guiHeight();

         CameraProjection usn2;
         try {
            usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), f2, f3);
         } catch (Throwable throwable) {
            return;
         }

         Draw2D.beginFrame();
         GpuTextureView gpuTextureView = null;
         if (HudManager.BACKGROUND.is("Glass") && GlassTheme.ENABLED.get() && BlurLayer.HUD.capture(arg, GlassTheme.FROST.getInt(), null)) {
            gpuTextureView = BlurLayer.HUD.result(arg);
         }

         long l = System.currentTimeMillis();
         ArrayList<StructureMarker> list = new ArrayList<>(structures.markers);
         list.sort((arg2x, arg3) -> Double.compare(markerDistance(usn2, arg3), markerDistance(usn2, arg2x)));
         float f4 = Math.max(1, client.getWindow().getGuiScale());
         float[] fs = new float[2];

         for (StructureMarker pbw2 : (Iterable<StructureMarker>)(list)) {
            float f5 = pbw2.shown.step(pbw2.deadAt == 0L && pbw2.left(l) > 200L, f);
            BlockPos pos = pbw2.box.getCenter();
            if (!(f5 < 0.01F) && usn2.project(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, fs)) {
               drawMarker(arg, pbw2, Math.round(fs[0] * f4) / f4, Math.round(fs[1] * f4) / f4, f5, l, gpuTextureView);
            }
         }
      }
   }

   private static double markerDistance(CameraProjection arg, StructureMarker arg2) {
      BlockPos pos = arg2.box.getCenter();
      return arg.distance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
   }

   private static void drawMarker(GuiGraphics arg, StructureMarker arg2, float f, float g, float h, long l, GpuTextureView gpuTextureView) {
      long l2 = Math.max(0L, arg2.left(l));
      String text2 = formatSeconds(l2);
      float f2 = 17.0F + FONT.width(text2) + 4.5F;
      float f3 = ThemeManager.r(4.0F);
      float f4 = EasingFunctions.outCubic(h);
      float f5 = 0.8F + 0.2F * f4;
      arg.pose().pushMatrix();
      arg.pose().translate(f, g);
      arg.pose().scale(f5, f5);
      arg.pose().translate(-f2 * 0.5F, -6.5F);
      Draw2D.pushAlpha(h);

      try {
         float f6 = (float)HudManager.OPACITY.get();
         int i = Colors.withAlpha(ThemeManager.window, Math.round(255.0F * Math.min(1.0F, f6 * 0.55F)));
         if (gpuTextureView == null || !Draw2D.glass(arg, gpuTextureView, 0.0F, 0.0F, f2, 13.0F, f3, i, 1.0F)) {
            Draw2D.round(arg, 0.0F, 0.0F, f2, 13.0F, f3, Colors.withAlpha(ThemeManager.window, Math.round(255.0F * f6 * 0.6F)));
         }

         Draw2D.outline(arg, 0.0F, 0.0F, f2, 13.0F, f3, 1.0F, Colors.withAlpha(16777215, Math.round(14.0F + 16.0F * ThemeManager.lightness())));
         float f7 = 6.5F;
         float f8 = 0.5625F * f4;
         arg.pose().pushMatrix();
         arg.pose().translate(9.0F, f7);
         arg.pose().scale(f8, f8);
         arg.renderItem(arg2.icon, -8, -8);
         arg.pose().popMatrix();
         FONT.draw(arg, text2, 17.0F, FONT.centerTop(f7), ThemeManager.text);
         float f9 = f2 - f3 * 2.0F;
         float f10 = Math.min(1.0F, (float)l2 / (float)arg2.kind.duration);
         Draw2D.round(arg, f3, 10.8F, f9, 1.2F, 0.6F, Colors.withAlpha(16777215, 30));
         Draw2D.gradientH(arg, f3, 10.8F, Math.max(1.2F, f9 * f10), 1.2F, 0.6F, ThemeManager.accent(), ThemeManager.accent2());
      } finally {
         Draw2D.popAlpha();
         arg.pose().popMatrix();
      }
   }
}
