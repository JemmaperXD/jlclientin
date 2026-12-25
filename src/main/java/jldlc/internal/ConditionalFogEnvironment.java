package jldlc.internal;

import java.util.function.BooleanSupplier;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.DeltaTracker;

public final class ConditionalFogEnvironment extends FogEnvironment {
   private final FogEnvironment delegate;
   private final BooleanSupplier active;

   public ConditionalFogEnvironment(FogEnvironment arg, BooleanSupplier booleanSupplier) {
      this.delegate = arg;
      this.active = booleanSupplier;
   }

   public void setupFog(FogData arg, Camera arg2, ClientLevel arg3, float f, DeltaTracker arg4) {
      if (this.active.getAsBoolean()) {
         arg.environmentalStart = f * 4.0F;
         arg.environmentalEnd = f * 8.0F;
      } else {
         this.delegate.setupFog(arg, arg2, arg3, f, arg4);
      }
   }

   public boolean providesColor() {
      return this.delegate.providesColor();
   }

   public int getBaseColor(ClientLevel arg, Camera arg2, int i, float f) {
      return this.delegate.getBaseColor(arg, arg2, i, f);
   }

   public boolean modifiesDarkness() {
      return !this.active.getAsBoolean() && this.delegate.modifiesDarkness();
   }

   public float getModifiedDarkness(LivingEntity arg, float f, float g) {
      return this.active.getAsBoolean() ? f : this.delegate.getModifiedDarkness(arg, f, g);
   }

   public boolean isApplicable(FogType arg, Entity arg2) {
      return this.delegate.isApplicable(arg, arg2);
   }

   public FogEnvironment delegate() {
      return this.delegate;
   }
}
