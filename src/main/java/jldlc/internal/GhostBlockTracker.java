package jldlc.internal;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.BundlePacket;

public final class GhostBlockTracker {
   private final Long2ObjectOpenHashMap<GhostBlockEntry> ghosts = new Long2ObjectOpenHashMap();
   private final Set<Long> ghostPositions = ConcurrentHashMap.newKeySet();
   private final ConcurrentLinkedQueue<Long> pendingBlockUpdates = new ConcurrentLinkedQueue<>();
   private final ConcurrentLinkedQueue<Long> pendingChunkUpdates = new ConcurrentLinkedQueue<>();
   private Level level;
   private int predictedCount;
   private int restoredCount;

   GhostBlockTracker() {
   }

   void echo(Packet<?> arg) {
      if (!this.ghostPositions.isEmpty()) {
         if (arg instanceof ClientboundBlockUpdatePacket blockUpdateS2CPacket) {
            this.queueIfGhost(blockUpdateS2CPacket.getPos().asLong());
         } else if (arg instanceof ClientboundSectionBlocksUpdatePacket chunkDeltaUpdateS2CPacket) {
            chunkDeltaUpdateS2CPacket.runUpdates((argx, arg2) -> this.queueIfGhost(argx.asLong()));
         } else if (arg instanceof ClientboundLevelChunkWithLightPacket chunkDataS2CPacket) {
            this.pendingChunkUpdates.add(ChunkPos.asLong(chunkDataS2CPacket.getX(), chunkDataS2CPacket.getZ()));
         } else if (arg instanceof BundlePacket bundlePacket) {
            for (Packet packet : (Iterable<Packet>)(bundlePacket.subPackets())) {
               this.echo(packet);
            }
         }
      }
   }

   private void queueIfGhost(long l) {
      if (this.ghostPositions.contains(l)) {
         this.pendingBlockUpdates.add(l);
      }
   }

   boolean isGhost(long l) {
      return this.ghosts.containsKey(l);
   }

   String describe() {
      return this.predictedCount + " predicted, " + this.restoredCount + " back";
   }

   void ghost(Level arg, BlockPos arg2, int i) {
      if (this.level != arg) {
         this.clearAll();
         this.level = arg;
      }

      long l = arg2.asLong();
      BlockState state = arg.getBlockState(arg2);
      if (!state.isAir() && !this.ghosts.containsKey(l)) {
         BlockState state2 = arg.getFluidState(arg2).createLegacyBlock();
         this.ghosts.put(l, new GhostBlockEntry(state, i));
         this.ghostPositions.add(l);
         arg.setBlock(arg2, state2, 11);
         this.predictedCount++;
      }
   }

   void tick(Level arg, int i) {
      if (this.level != arg) {
         this.clearAll();
         this.level = arg;
      } else {
         this.drainPending();
         if (!this.ghosts.isEmpty()) {
            ObjectIterator objectIterator = this.ghosts.long2ObjectEntrySet().fastIterator();

            while (objectIterator.hasNext()) {
               Entry entry = (Entry)objectIterator.next();
               if (((GhostBlockEntry)entry.getValue()).until() <= i) {
                  BlockPos pos = BlockPos.of(entry.getLongKey());
                  if (arg.getBlockState(pos).isAir() && arg.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                     arg.setBlock(pos, ((GhostBlockEntry)entry.getValue()).was(), 11);
                     this.restoredCount++;
                  }

                  objectIterator.remove();
                  this.ghostPositions.remove(pos.asLong());
               }
            }
         }
      }
   }

   private void drainPending() {
      Long num;
      while ((num = this.pendingBlockUpdates.poll()) != null) {
         if (this.ghosts.remove(num) != null) {
            this.ghostPositions.remove(num);
         }
      }

      while ((num = this.pendingChunkUpdates.poll()) != null) {
         long l = num;
         ObjectIterator objectIterator = this.ghosts.long2ObjectEntrySet().fastIterator();

         while (objectIterator.hasNext()) {
            long l2 = ((Entry)objectIterator.next()).getLongKey();
            if (ChunkPos.asLong(BlockPos.getX(l2) >> 4, BlockPos.getZ(l2) >> 4) == l) {
               objectIterator.remove();
               this.ghostPositions.remove(l2);
            }
         }
      }
   }

   void restore(Level arg) {
      if (this.level == arg && arg != null) {
         this.drainPending();
         ObjectIterator objectIterator = this.ghosts.long2ObjectEntrySet().iterator();

         while (objectIterator.hasNext()) {
            Entry entry = (Entry)objectIterator.next();
            BlockPos pos = BlockPos.of(entry.getLongKey());
            if (arg.getBlockState(pos).isAir() && arg.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
               arg.setBlock(pos, ((GhostBlockEntry)entry.getValue()).was(), 11);
            }
         }
      }

      this.clearAll();
   }

   private void clearAll() {
      this.ghosts.clear();
      this.ghostPositions.clear();
      this.pendingBlockUpdates.clear();
      this.pendingChunkUpdates.clear();
   }
}
