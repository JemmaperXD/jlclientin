package jldlc.internal;

import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.Particle;
import org.jspecify.annotations.Nullable;

public final class NoopParticleEngine extends ParticleEngine {
   private NoopParticleEngine() {
      super(null, null);
   }

   public void createTrackingEmitter(Entity arg, ParticleOptions arg2) {
   }

   public void createTrackingEmitter(Entity arg, ParticleOptions arg2, int i) {
   }

   @Nullable
   public Particle createParticle(ParticleOptions arg, double d, double e, double f, double g, double h, double i) {
      return null;
   }

   public void add(Particle arg) {
   }

   public void tick() {
   }

   public void setLevel(@Nullable ClientLevel arg) {
   }

   public void clearParticles() {
   }
}
