package jldlc.internal;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.Camera;
import net.minecraft.client.sounds.SoundEngine.PlayResult;
import org.jspecify.annotations.Nullable;

public final class MutedSoundManager extends SoundManager {
   private MutedSoundManager() {
      super(null);
   }

   public void queueTickingSound(TickableSoundInstance arg) {
   }

   public PlayResult play(SoundInstance arg) {
      return PlayResult.NOT_STARTED;
   }

   public void playDelayed(SoundInstance arg, int i) {
   }

   public void updateSource(Camera arg) {
   }

   public void pauseAllExcept(SoundSource... args) {
   }

   public void stop() {
   }

   public void tick(boolean bl) {
   }

   public void resume() {
   }

   public void refreshCategoryVolume(SoundSource arg) {
   }

   public void stop(SoundInstance arg) {
   }

   public void updateCategoryVolume(SoundSource arg, float f) {
   }

   public boolean isActive(SoundInstance arg) {
      return false;
   }

   public void addListener(SoundEventListener arg) {
   }

   public void removeListener(SoundEventListener arg) {
   }

   public void stop(@Nullable Identifier arg, @Nullable SoundSource arg2) {
   }
}
