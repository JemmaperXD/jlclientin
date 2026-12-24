package jldlc.modules.misc;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.HudManager;
import jldlc.internal.DiamondOreRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.Icons;
import jldlc.internal.PacketChannelHook;
import jldlc.modules.Category;
import jldlc.modules.Module;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongListIterator;
import it.unimi.dsi.fastutil.longs.Long2IntMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.BlockPos.MutableBlockPos;

public class XRay extends Module {
   private static final int DEBRIS_COLOR = -23296;
   private static final double MAX_DISTANCE_SQR = 6400.0;
   private static final ConcurrentLinkedQueue<Long> pendingPositions = new ConcurrentLinkedQueue<>();
   private static XRay INSTANCE;
   private static boolean listenerAdded;
   private static volatile long[] foundSnapshot = new long[0];
   private static long lastFrame = -1L;
   private final LongLinkedOpenHashSet foundDebris = new LongLinkedOpenHashSet();
   private final Long2IntOpenHashMap foundTicks = new Long2IntOpenHashMap();
   private final Long2IntOpenHashMap candidateTicks = new Long2IntOpenHashMap();
   private boolean alertPending;
   private int alertCooldown;
   private int tick;

   public XRay() {
      super("XRay", "Highlights ancient debris revealed by TNT blasts", Category.MISC);
      INSTANCE = this;
      if (!listenerAdded) {
         listenerAdded = true;
         PacketChannelHook.listen(XRay::onPacket);
      }
   }

   public static XRay get() {
      return INSTANCE;
   }

   public LongLinkedOpenHashSet found() {
      return this.foundDebris;
   }

   private static void onPacket(Packet<?> arg) {
      XRay xRay = INSTANCE;
      if (xRay != null && xRay.isEnabled()) {
         if (arg instanceof ClientboundSectionBlocksUpdatePacket chunkDeltaUpdateS2CPacket) {
            chunkDeltaUpdateS2CPacket.runUpdates((argx, arg2) -> {
               if (arg2.is(Blocks.ANCIENT_DEBRIS)) {
                  pendingPositions.add(argx.asLong());
               }
            });
         } else if (arg instanceof ClientboundBlockUpdatePacket blockUpdateS2CPacket && blockUpdateS2CPacket.getBlockState().is(Blocks.ANCIENT_DEBRIS)) {
            pendingPositions.add(blockUpdateS2CPacket.getPos().asLong());
         }
      }
   }

   @Override
   protected void onEnable() {
      this.reset();
   }

   @Override
   protected void onDisable() {
      this.reset();
   }

   private void reset() {
      this.foundDebris.clear();
      this.foundTicks.clear();
      this.candidateTicks.clear();
      pendingPositions.clear();
      foundSnapshot = new long[0];
      this.alertPending = false;
      this.alertCooldown = 0;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.tick++;
      PacketChannelHook.ensure(arg);
      ClientLevel world = arg.level;
      LocalPlayer player = arg.player;
      if (world != null && player != null) {
         Long num;
         while ((num = pendingPositions.poll()) != null) {
            if (!this.foundDebris.contains(num) && !this.candidateTicks.containsKey(num)) {
               this.candidateTicks.put(((Long)num).longValue(), this.tick);
            }
         }

         MutableBlockPos obj = new MutableBlockPos();
         ObjectIterator objectIterator = this.candidateTicks.long2IntEntrySet().iterator();

         while (objectIterator.hasNext()) {
            Entry entry = (Entry)objectIterator.next();
            long l = entry.getLongKey();
            if (world.getBlockState(obj.set(l)).is(Blocks.ANCIENT_DEBRIS)) {
               objectIterator.remove();
               if (this.foundDebris.add(l)) {
                  this.foundTicks.put(l, this.tick);
                  this.alertPending = true;
                  this.alertCooldown = 0;
               }
            } else if (this.tick - entry.getIntValue() > 40) {
               objectIterator.remove();
            }
         }

         this.alertCooldown++;
         if (this.alertPending && this.alertCooldown >= 5) {
            this.alertPending = false;
            HudManager.alert(
               this.getName(),
               "Обнаружено " + this.foundDebris.size() + " древних обломков",
               Icons.INFO,
               true
            );
         }

         Vec3 vec = player.position();
         MutableBlockPos obj2 = new MutableBlockPos();
         LongListIterator longListIterator = this.foundDebris.iterator();

         while (longListIterator.hasNext()) {
            long l2 = longListIterator.nextLong();
            obj2.set(l2);
            BlockState state = world.getBlockState(obj2);
            boolean flag = !state.is(Blocks.ANCIENT_DEBRIS);
            if (flag || obj2.distToCenterSqr(vec) >= 6400.0 || !world.getChunkSource().hasChunk(obj2.getX() >> 4, obj2.getZ() >> 4)) {
               longListIterator.remove();
               this.foundTicks.remove(l2);
            }
         }

         foundSnapshot = this.foundDebris.toLongArray();
      } else {
         pendingPositions.clear();
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      XRay xRay = INSTANCE;
      long[] ls = xRay != null && xRay.isEnabled() ? foundSnapshot : new long[0];
      Minecraft client = Minecraft.getInstance();
      if (ls.length != 0 && client.level != null && client.player != null && !client.options.hideGui && !(client.screen instanceof ClickGuiScreen)
         )
       {
         FrameClock.observe(arg);
         if (FrameClock.frame() != lastFrame) {
            lastFrame = FrameClock.frame();

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            Vec3 vec = usn2.camera();
            Draw2D.beginBatch();

            try {
               for (long l : ls) {
                  double d = BlockPos.getX(l);
                  double d2 = BlockPos.getY(l);
                  double d3 = BlockPos.getZ(l);
                  if (!(usn2.depth(d + 0.5, d2 + 0.5, d3 + 0.5) < -1.0F)) {
                     DiamondOreRenderer.cube(arg, usn2, vec, d, d2, d3, -23296, 0, 1.0F, 0.16F);
                  }
               }
            } finally {
               Draw2D.endBatch();
            }
         }
      }
   }
}
