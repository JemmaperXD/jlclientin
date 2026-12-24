package jldlc.internal;

import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.LevelRenderer;

public final class McDummyInstances {
   static final SoundManager SOUND = UnsafeAccess.allocate(MutedSoundManager.class);
   static final ParticleEngine PARTICLES = UnsafeAccess.allocate(NoopParticleEngine.class);
   static final MouseHandler MOUSE = UnsafeAccess.allocate(NoopMouseHandler.class);
   static final LevelRenderer WORLD_RENDERER = UnsafeAccess.allocate(NoopLevelRenderer.class);
   static final SessionSearchTrees SEARCH = UnsafeAccess.allocate(NoopSearchTrees.class);

   private McDummyInstances() {
   }
}
