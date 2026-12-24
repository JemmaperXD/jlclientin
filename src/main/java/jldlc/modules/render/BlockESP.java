package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.BlockEspBox;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.ItemListKind;
import jldlc.internal.PacketChannelHook;
import jldlc.modules.Category;
import jldlc.modules.Module;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongListIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.BlockPos.MutableBlockPos;

public class BlockESP extends Module {
   private static BlockESP INSTANCE;
   private final SetSetting blocksSetting = this.add(
      new SetSetting(
         "Blocks",
         ItemListKind.BLOCKS,
         "minecraft:diamond_ore",
         "minecraft:deepslate_diamond_ore",
         "minecraft:ancient_debris",
         "minecraft:emerald_ore",
         "minecraft:deepslate_emerald_ore",
         "minecraft:gold_ore",
         "minecraft:deepslate_gold_ore",
         "minecraft:spawner",
         "minecraft:chest",
         "minecraft:trapped_chest",
         "minecraft:ender_chest",
         "minecraft:barrel"
      )
   );
   private final EnumSetting modeSetting = this.add(new EnumSetting("Mode", "Box", "Box", "Corners", "Fill"));
   private final BoolSetting blockColorsSetting = this.add(new BoolSetting("Block colors", true));
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Theme"));
   private final NumberSetting rangeSetting = this.add(new NumberSetting("Range", 48.0, 16.0, 128.0, 8.0).suffix("blocks"));
   private final NumberSetting fillSetting = this.add(new NumberSetting("Fill", 0.18, 0.0, 0.6, 0.02).percent());
   private final NumberSetting widthSetting = this.add(new NumberSetting("Width", 1.0, 0.5, 2.5, 0.1));
   private final NumberSetting limitSetting = this.add(new NumberSetting("Limit", 300.0, 50.0, 1000.0, 50.0));
   private static final long SCAN_BUDGET_NS = 1500000L;
   private final Long2IntOpenHashMap fullCubeColors = new Long2IntOpenHashMap();
   private static final int[][] NEIGHBOR_OFFSETS = new int[][]{{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
   private final Long2ObjectOpenHashMap<List<BlockEspBox>> chunkBoxes = new Long2ObjectOpenHashMap();
   private final LongLinkedOpenHashSet pendingChunks = new LongLinkedOpenHashSet();
   private final LongLinkedOpenHashSet scannedChunks = new LongLinkedOpenHashSet();
   private static final Set<Long> dirtyChunks = ConcurrentHashMap.newKeySet();
   private boolean[] wantedBlocks = new boolean[0];
   private int blockSetVersion = -1;
   private ClientLevel lastWorld;
   private final List<BlockEspBox> visibleBoxes = new ArrayList<>();
   private int rebuildCountdown;
   private long lastFrame = -1L;
   private final double[][] cornerPositions = new double[8][3];
   private final float[][] cornerScreen = new float[8][2];
   private final boolean[] cornerVisible = new boolean[8];
   private final boolean[] faceVisible = new boolean[6];
   private final float[] scratchSegment = new float[4];
   private final float[] scratchPoint = new float[2];
   private static final int[][] CUBE_FACES = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};
   private static final int[][] CUBE_EDGES = new int[][]{
      {0, 1, 0, 2},
      {2, 3, 1, 2},
      {4, 5, 0, 3},
      {6, 7, 1, 3},
      {0, 2, 2, 4},
      {1, 3, 2, 5},
      {4, 6, 3, 4},
      {5, 7, 3, 5},
      {0, 4, 0, 4},
      {1, 5, 0, 5},
      {2, 6, 1, 4},
      {3, 7, 1, 5}
   };
   private boolean resultsDirty;

   public BlockESP() {
      super("BlockESP", "Chosen blocks seen through walls", Category.RENDER);
      INSTANCE = this;
      PacketChannelHook.listen(BlockESP::onPacket);
      this.colorSetting.visibleWhen(() -> !this.blockColorsSetting.get());
      this.fillSetting.visibleWhen(() -> this.modeSetting.is("Fill") || this.modeSetting.is("Box"));
      this.widthSetting.visibleWhen(() -> !this.modeSetting.is("Fill"));
   }

   private static void onPacket(Packet<?> arg) {
      BlockESP blockESP = INSTANCE;
      if (blockESP != null && blockESP.isEnabled()) {
         if (arg instanceof ClientboundBlockUpdatePacket blockUpdateS2CPacket) {
            BlockPos pos = blockUpdateS2CPacket.getPos();
            dirtyChunks.add(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
         } else if (arg instanceof ClientboundSectionBlocksUpdatePacket chunkDeltaUpdateS2CPacket) {
            long[] ls = new long[]{Long.MIN_VALUE};
            chunkDeltaUpdateS2CPacket.runUpdates((argx, arg2) -> {
               long var3x = ChunkPos.asLong(argx.getX() >> 4, argx.getZ() >> 4);
               if (var3x != ls[0]) {
                  ls[0] = var3x;
                  dirtyChunks.add(var3x);
               }
            });
         } else if (arg instanceof ClientboundLevelChunkWithLightPacket chunkDataS2CPacket) {
            dirtyChunks.add(ChunkPos.asLong(chunkDataS2CPacket.getX(), chunkDataS2CPacket.getZ()));
         }
      }
   }

   @Override
   protected void onEnable() {
      this.resetCaches();
   }

   @Override
   protected void onDisable() {
      this.resetCaches();
   }

   private void resetCaches() {
      this.chunkBoxes.clear();
      this.pendingChunks.clear();
      this.scannedChunks.clear();
      this.visibleBoxes.clear();
      this.fullCubeColors.clear();
      dirtyChunks.clear();
      this.blockSetVersion = -1;
   }

   private void rebuildBlockFilter() {
      boolean[] flags = new boolean[BuiltInRegistries.BLOCK.size()];

      for (String text : this.blocksSetting.ids()) {
         Identifier id = Identifier.tryParse(text);
         if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
            Block block = (Block)BuiltInRegistries.BLOCK.getValue(id);
            int i = BuiltInRegistries.BLOCK.getId(block);
            if (i >= 0 && i < flags.length) {
               flags[i] = true;
            }
         }
      }

      this.wantedBlocks = flags;
      this.blockSetVersion = this.blocksSetting.version();
   }

   private boolean isWanted(BlockState arg) {
      int i = BuiltInRegistries.BLOCK.getId(arg.getBlock());
      return i >= 0 && i < this.wantedBlocks.length && this.wantedBlocks[i];
   }

   @Override
   public void onEndTick(Minecraft arg) {
      PacketChannelHook.ensure(arg);
      if (arg.level != this.lastWorld) {
         this.lastWorld = arg.level;
         this.resetCaches();
      }

      if (this.blockSetVersion != this.blocksSetting.version()) {
         this.resetCaches();
         this.rebuildBlockFilter();
      }

      int i = arg.player.getBlockX() >> 4;
      int i2 = arg.player.getBlockZ() >> 4;
      int i3 = (int)Math.ceil(this.rangeSetting.get() / 16.0) + 1;
      LongIterator longIterator = this.chunkBoxes.keySet().iterator();

      while (longIterator.hasNext()) {
         long l = longIterator.nextLong();
         if (Math.abs(ChunkPos.getX(l) - i) > i3 + 1 || Math.abs(ChunkPos.getZ(l) - i2) > i3 + 1) {
            longIterator.remove();
         }
      }

      LongListIterator longListIterator = this.scannedChunks.iterator();

      while (longListIterator.hasNext()) {
         long l4 = longListIterator.nextLong();
         if (Math.abs(ChunkPos.getX(l4) - i) > i3 + 1 || Math.abs(ChunkPos.getZ(l4) - i2) > i3 + 1) {
            longListIterator.remove();
         }
      }

      for (Long num : dirtyChunks) {
         dirtyChunks.remove(num);
         if (this.scannedChunks.remove(num)) {
            this.pendingChunks.add(num);
         }
      }

      for (int i4 = -i3; i4 <= i3; i4++) {
         for (int i5 = -i3; i5 <= i3; i5++) {
            long l2 = ChunkPos.asLong(i + i5, i2 + i4);
            if (!this.scannedChunks.contains(l2)) {
               this.pendingChunks.add(l2);
            }
         }
      }

      long l3 = System.nanoTime();
      this.resultsDirty = false;

      while (!this.pendingChunks.isEmpty() && System.nanoTime() - l3 < 1500000L) {
         long l5 = this.pendingChunks.removeFirstLong();
         if (Math.abs(ChunkPos.getX(l5) - i) <= i3 && Math.abs(ChunkPos.getZ(l5) - i2) <= i3) {
            LevelChunk worldChunk = arg.level
               .getChunkSource()
               .getChunk(ChunkPos.getX(l5), ChunkPos.getZ(l5), ChunkStatus.FULL, false);
            if (worldChunk != null) {
               this.scanChunk(arg.level, worldChunk, l5);
               this.scannedChunks.add(l5);
            }
         }
      }

      if (--this.rebuildCountdown <= 0 || this.resultsDirty) {
         this.rebuildCountdown = 10;
         this.rebuildVisible(arg);
      }
   }

   private void scanChunk(ClientLevel arg, LevelChunk arg2, long l) {
      ArrayList list = null;
      LevelChunkSection[] chunkSections = arg2.getSections();
      int i = arg2.getMinSectionY();
      int i2 = ChunkPos.getX(l) << 4;
      int i3 = ChunkPos.getZ(l) << 4;
      MutableBlockPos obj = new MutableBlockPos();

      for (int i4 = 0; i4 < chunkSections.length; i4++) {
         LevelChunkSection chunkSection = chunkSections[i4];
         if (chunkSection != null && !chunkSection.hasOnlyAir() && chunkSection.maybeHas(this::isWanted)) {
            int i5 = i + i4 << 4;

            for (int i6 = 0; i6 < 16; i6++) {
               for (int i7 = 0; i7 < 16; i7++) {
                  for (int i8 = 0; i8 < 16; i8++) {
                     BlockState state = chunkSection.getBlockState(i8, i6, i7);
                     if (this.isWanted(state)) {
                        obj.set(i2 + i8, i5 + i6, i3 + i7);
                        if (list == null) {
                           list = new ArrayList();
                        }

                        list.add(this.makeBox(arg, obj, state));
                     }
                  }
               }
            }
         }
      }

      if (list == null) {
         this.resultsDirty = this.resultsDirty | this.chunkBoxes.remove(l) != null;
      } else {
         this.chunkBoxes.put(l, list);
         this.resultsDirty = true;
      }
   }

   private BlockEspBox makeBox(ClientLevel arg, BlockPos arg2, BlockState arg3) {
      AABB box = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);

      try {
         VoxelShape voxelShape = arg3.getShape(arg, arg2);
         if (!voxelShape.isEmpty()) {
            box = voxelShape.bounds();
         }
      } catch (RuntimeException runtimeException) {
      }

      return new BlockEspBox(
         arg2.asLong(),
         this.blockColor(arg3),
         (float)box.minX,
         (float)box.minY,
         (float)box.minZ,
         (float)box.maxX,
         (float)box.maxY,
         (float)box.maxZ
      );
   }

   private void rebuildVisible(Minecraft arg) {
      this.visibleBoxes.clear();
      double d = this.rangeSetting.get();
      double d2 = d * d;
      Vec3 vec = arg.player.getEyePosition();
      ArrayList list = new ArrayList();
      ObjectIterator objectIterator = this.chunkBoxes.values().iterator();

      while (objectIterator.hasNext()) {
         List list2 = (List)objectIterator.next();

         for (BlockEspBox qzt2 : (Iterable<BlockEspBox>)(list2)) {
            double d3 = BlockPos.getX(qzt2.qzu) + 0.5 - vec.x;
            double d5 = BlockPos.getY(qzt2.qzu) + 0.5 - vec.y;
            double d7 = BlockPos.getZ(qzt2.qzu) + 0.5 - vec.z;
            if (d3 * d3 + d5 * d5 + d7 * d7 <= d2) {
               list.add(qzt2);
            }
         }
      }

      int i = this.limitSetting.getInt();
      if (list.size() > i) {
         double[] ds = new double[list.size()];
         Integer[] nums = new Integer[list.size()];

         for (int i2 = 0; i2 < list.size(); i2++) {
            BlockEspBox qzt4 = (BlockEspBox)list.get(i2);
            double d4 = BlockPos.getX(qzt4.qzu) - vec.x;
            double d6 = BlockPos.getY(qzt4.qzu) - vec.y;
            double d8 = BlockPos.getZ(qzt4.qzu) - vec.z;
            ds[i2] = d4 * d4 + d6 * d6 + d8 * d8;
            nums[i2] = i2;
         }

         Arrays.sort(nums, (integer, integer2) -> Double.compare(ds[integer], ds[integer2]));

         for (int i3 = 0; i3 < i; i3++) {
            this.visibleBoxes.add((BlockEspBox)list.get(nums[i3]));
         }
      } else {
         this.visibleBoxes.addAll(list);
      }

      this.fullCubeColors.clear();

      for (BlockEspBox qzt3 : this.visibleBoxes) {
         if (qzt3.fullCube()) {
            this.fullCubeColors.put(qzt3.qzu, qzt3.qzv);
         }
      }
   }

   private boolean hasMatchingNeighbor(long l, int i, int j, int k, int m, boolean bl) {
      long l2 = BlockPos.offset(l, i, j, k);
      return this.fullCubeColors.containsKey(l2) && (bl || this.fullCubeColors.get(l2) == m);
   }

   private int blockColor(BlockState arg) {
      Block block = arg.getBlock();
      if (block instanceof ShulkerBoxBlock shulkerBoxBlock) {
         DyeColor dyeColor = shulkerBoxBlock.getColor();
         return dyeColor != null ? 0xFF000000 | dyeColor.getTextureDiffuseColor() : -4944682;
      } else {
         String text = BuiltInRegistries.BLOCK.getKey(block).getPath();
         if (text.contains("diamond")) {
            return -11541505;
         } else if (text.contains("emerald")) {
            return -12723068;
         } else if (text.contains("gold") || text.equals("gilded_blackstone")) {
            return -11443;
         } else if (text.contains("ancient_debris") || text.contains("netherite")) {
            return -4158870;
         } else if (text.contains("iron")) {
            return -1521234;
         } else if (text.contains("redstone")) {
            return -45747;
         } else if (text.contains("lapis")) {
            return -11699201;
         } else if (text.contains("copper")) {
            return -26022;
         } else if (text.contains("coal")) {
            return -7697770;
         } else if (text.contains("quartz")) {
            return -856604;
         } else if (text.contains("spawner")) {
            return -41334;
         } else if (text.equals("ender_chest")) {
            return -5018625;
         } else if (text.contains("chest") || text.contains("barrel")) {
            return -1529776;
         } else if (!text.contains("beacon") && !text.contains("conduit")) {
            int i = block.defaultMapColor().col;
            int i2 = 0xFF000000 | i;
            return Colors.luminance(i2) < 0.4F ? Colors.lerp(i2, -1, 0.45F) : i2;
         } else {
            return -8587265;
         }
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      BlockESP blockESP = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (blockESP != null
         && blockESP.isEnabled()
         && !blockESP.visibleBoxes.isEmpty()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != blockESP.lastFrame) {
            blockESP.lastFrame = FrameClock.frame();

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            Vec3 vec = usn2.camera();
            int i = blockESP.colorSetting.color() | 0xFF000000;
            boolean flag = blockESP.modeSetting.is("Fill");
            boolean flag2 = blockESP.modeSetting.is("Corners");
            float f = (float)blockESP.fillSetting.get();
            float f2 = (float)blockESP.widthSetting.get();
            boolean flag3 = !blockESP.blockColorsSetting.get();
            float f3 = usn2.width();
            float f4 = usn2.height();
            float[] fs = blockESP.scratchPoint;
            Draw2D.beginBatch();

            try {
               for (BlockEspBox qzt2 : blockESP.visibleBoxes) {
                  double d = BlockPos.getX(qzt2.qzu);
                  double d2 = BlockPos.getY(qzt2.qzu);
                  double d3 = BlockPos.getZ(qzt2.qzu);
                  double d4 = d + (qzt2.qzw + qzt2.qzz) * 0.5;
                  double d5 = d2 + (qzt2.qzx + qzt2.raa) * 0.5;
                  double d6 = d3 + (qzt2.qzy + qzt2.rab) * 0.5;
                  float f5 = usn2.depth(d4, d5, d6);
                  if (!(f5 < -1.0F)) {
                     if (f5 > 2.0F && usn2.project(d4, d5, d6, fs)) {
                        float f6 = usn2.unitsPerBlock(d4, d5, d6) * 0.9F;
                        if (fs[0] < -f6 || fs[1] < -f6 || fs[0] > f3 + f6 || fs[1] > f4 + f6) {
                           continue;
                        }
                     }

                     int i2 = flag3 ? i : qzt2.qzv;
                     blockESP.drawBox(arg, usn2, vec, qzt2, d, d2, d3, i2, flag, flag2, f, f2, flag3);
                  }
               }
            } finally {
               Draw2D.endBatch();
            }
         }
      }
   }

   private void drawBox(
      GuiGraphics arg, CameraProjection arg2, Vec3 arg3, BlockEspBox arg4, double d, double e, double f, int i, boolean bl, boolean bl2, float g, float h, boolean bl3
   ) {
      boolean flag = arg4.fullCube();
      int i2 = 0;
      if (flag) {
         for (int i3 = 0; i3 < 6; i3++) {
            int[] is = NEIGHBOR_OFFSETS[i3];
            if (this.hasMatchingNeighbor(arg4.qzu, is[0], is[1], is[2], arg4.qzv, bl3)) {
               i2 |= 1 << i3;
            }
         }
      }

      double d8 = 0.003;
      double d2 = d + arg4.qzw - d8;
      double d3 = e + arg4.qzx - d8;
      double d4 = f + arg4.qzy - d8;
      double d5 = d + arg4.qzz + d8;
      double d6 = e + arg4.raa + d8;
      double d7 = f + arg4.rab + d8;

      for (int i4 = 0; i4 < 8; i4++) {
         this.cornerPositions[i4][0] = (i4 & 1) == 0 ? d2 : d5;
         this.cornerPositions[i4][1] = (i4 & 2) == 0 ? d3 : d6;
         this.cornerPositions[i4][2] = (i4 & 4) == 0 ? d4 : d7;
         this.cornerVisible[i4] = arg2.depth(this.cornerPositions[i4][0], this.cornerPositions[i4][1], this.cornerPositions[i4][2]) > 0.05F
            && arg2.project(this.cornerPositions[i4][0], this.cornerPositions[i4][1], this.cornerPositions[i4][2], this.cornerScreen[i4]);
      }

      this.faceVisible[0] = arg3.y < d3;
      this.faceVisible[1] = arg3.y > d6;
      this.faceVisible[2] = arg3.z < d4;
      this.faceVisible[3] = arg3.z > d7;
      this.faceVisible[4] = arg3.x < d2;
      this.faceVisible[5] = arg3.x > d5;
      if ((bl || !bl2) && g > 0.005F) {
         int i6 = Colors.withAlpha(i, Math.round(255.0F * g));

         for (int i5 = 0; i5 < 6; i5++) {
            int[] is2 = CUBE_FACES[i5];
            if (this.faceVisible[i5] && (i2 & 1 << i5) == 0 && this.cornerVisible[is2[0]] && this.cornerVisible[is2[1]] && this.cornerVisible[is2[2]] && this.cornerVisible[is2[3]]) {
               Draw2D.quad(
                  arg,
                  this.cornerScreen[is2[0]][0],
                  this.cornerScreen[is2[0]][1],
                  i6,
                  this.cornerScreen[is2[1]][0],
                  this.cornerScreen[is2[1]][1],
                  i6,
                  this.cornerScreen[is2[2]][0],
                  this.cornerScreen[is2[2]][1],
                  i6,
                  this.cornerScreen[is2[3]][0],
                  this.cornerScreen[is2[3]][1],
                  i6
               );
            }
         }
      }

      if (!bl) {
         int i7 = Colors.withAlpha(i, 230);

         for (int[] is3 : CUBE_EDGES) {
            if (flag && i2 != 0 ? this.shouldDrawEdge(arg4, is3[2], is3[3], i2, bl3) : this.faceVisible[is3[2]] || this.faceVisible[is3[3]]) {
               double[] ds = this.cornerPositions[is3[0]];
               double[] ds2 = this.cornerPositions[is3[1]];
               if (bl2) {
                  this.drawSegment(arg, arg2, ds, ds2, 0.0, 0.25, h, i7);
                  this.drawSegment(arg, arg2, ds, ds2, 0.75, 1.0, h, i7);
               } else if (this.cornerVisible[is3[0]] && this.cornerVisible[is3[1]]) {
                  Draw2D.line(arg, this.cornerScreen[is3[0]][0], this.cornerScreen[is3[0]][1], this.cornerScreen[is3[1]][0], this.cornerScreen[is3[1]][1], h, i7);
               } else {
                  this.drawSegment(arg, arg2, ds, ds2, 0.0, 1.0, h, i7);
               }
            }
         }
      }
   }

   private boolean shouldDrawEdge(BlockEspBox arg, int i, int j, int k, boolean bl) {
      boolean flag = (k & 1 << i) != 0;
      boolean flag2 = (k & 1 << j) != 0;
      int[] is = NEIGHBOR_OFFSETS[i];
      int[] is2 = NEIGHBOR_OFFSETS[j];
      boolean flag3 = this.hasMatchingNeighbor(arg.qzu, is[0] + is2[0], is[1] + is2[1], is[2] + is2[2], arg.qzv, bl);
      if (!flag && !flag2 && !flag3) {
         return this.faceVisible[i] || this.faceVisible[j];
      } else if ((flag == flag2 || flag3) && (!flag || !flag2 || !flag3)) {
         long l = arg.qzu;
         if (flag) {
            l = Math.min(l, BlockPos.offset(arg.qzu, is[0], is[1], is[2]));
         }

         if (flag2) {
            l = Math.min(l, BlockPos.offset(arg.qzu, is2[0], is2[1], is2[2]));
         }

         if (flag3) {
            l = Math.min(l, BlockPos.offset(arg.qzu, is[0] + is2[0], is[1] + is2[1], is[2] + is2[2]));
         }

         return l == arg.qzu;
      } else {
         return false;
      }
   }

   private void drawSegment(GuiGraphics arg, CameraProjection arg2, double[] ds, double[] es, double d, double e, float f, int i) {
      if (arg2.projectSegment(
         ds[0] + (es[0] - ds[0]) * d,
         ds[1] + (es[1] - ds[1]) * d,
         ds[2] + (es[2] - ds[2]) * d,
         ds[0] + (es[0] - ds[0]) * e,
         ds[1] + (es[1] - ds[1]) * e,
         ds[2] + (es[2] - ds[2]) * e,
         0.05F,
         this.scratchSegment,
         this.scratchPoint
      )) {
         Draw2D.line(arg, this.scratchSegment[0], this.scratchSegment[1], this.scratchSegment[2], this.scratchSegment[3], f, i);
      }
   }
}
