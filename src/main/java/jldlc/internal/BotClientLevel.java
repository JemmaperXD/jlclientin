package jldlc.internal;

import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.client.multiplayer.ClientLevel.ClientLevelData;
import org.jspecify.annotations.Nullable;

public final class BotClientLevel extends ClientLevel {
   private final BotClient botClient;

   BotClientLevel(
      ClientPacketListener arg,
      ClientLevelData arg2,
      ResourceKey<Level> arg3,
      Holder<DimensionType> arg4,
      int i,
      int j,
      LevelRenderer arg5,
      boolean bl,
      long l,
      int k,
      BotClient arg6
   ) {
      super(arg, arg2, arg3, arg4, i, j, arg5, bl, l, k);
      this.botClient = arg6;
   }

   BotClient bot() {
      return this.botClient;
   }

   Map<MapId, MapItemSavedData> maps() {
      return this.getAllMapData();
   }

   void copyMaps(Map<MapId, MapItemSavedData> map) {
      this.addMapData(map);
   }

   public void sendBlockUpdated(BlockPos arg, BlockState arg2, BlockState arg3, int i) {
   }

   public void setBlocksDirty(BlockPos arg, BlockState arg2, BlockState arg3) {
   }

   public void setSectionDirtyWithNeighbors(int i, int j, int k) {
   }

   public void setSectionRangeDirty(int i, int j, int k, int l, int m, int n) {
   }

   public void destroyBlockProgress(int i, BlockPos arg, int j) {
   }

   public void onSectionBecomingNonEmpty(long l) {
   }

   public void globalLevelEvent(int i, BlockPos arg, int j) {
   }

   public void levelEvent(@Nullable Entity arg, int i, BlockPos arg2, int j) {
   }

   public void addParticle(ParticleOptions arg, double d, double e, double f, double g, double h, double i) {
   }

   public void addParticle(ParticleOptions arg, boolean bl, boolean bl2, double d, double e, double f, double g, double h, double i) {
   }

   public void addAlwaysVisibleParticle(ParticleOptions arg, double d, double e, double f, double g, double h, double i) {
   }

   public void addAlwaysVisibleParticle(ParticleOptions arg, boolean bl, double d, double e, double f, double g, double h, double i) {
   }

   public void createFireworks(double d, double e, double f, double g, double h, double i, List<FireworkExplosion> list) {
   }

   public void addDestroyBlockEffect(BlockPos arg, BlockState arg2) {
   }

   public void addBreakingBlockEffect(BlockPos arg, Direction arg2) {
   }

   public void trackExplosionEffects(Vec3 arg, float f, int i, WeightedList<ExplosionParticleInfo> arg2) {
   }

   public void playSeededSound(@Nullable Entity arg, double d, double e, double f, Holder<SoundEvent> arg2, SoundSource arg3, float g, float h, long l) {
   }

   public void playSeededSound(@Nullable Entity arg, Entity arg2, Holder<SoundEvent> arg3, SoundSource arg4, float f, float g, long l) {
   }

   public void playLocalSound(Entity arg, SoundEvent arg2, SoundSource arg3, float f, float g) {
   }

   public void playPlayerSound(SoundEvent arg, SoundSource arg2, float f, float g) {
   }

   public void playLocalSound(double d, double e, double f, SoundEvent arg, SoundSource arg2, float g, float h, boolean bl) {
   }
}
