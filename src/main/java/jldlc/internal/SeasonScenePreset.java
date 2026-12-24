package jldlc.internal;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.resources.ResourceKey;

public final class SeasonScenePreset {
   public final String name;
   public final ResourceKey<Biome> biome;
   public final String season;
   public final String sky;
   public final long time;
   public final int lift;
   public final float pitch;

   public SeasonScenePreset(String name, ResourceKey<Biome> biome, String season, String sky, long time, int lift, float pitch) {
      this.name = name;
      this.biome = biome;
      this.season = season;
      this.sky = sky;
      this.time = time;
      this.lift = lift;
      this.pitch = pitch;
   }

   public String name() {
      return this.name;
   }

   public ResourceKey<Biome> biome() {
      return this.biome;
   }

   public String season() {
      return this.season;
   }

   public String sky() {
      return this.sky;
   }

   public long time() {
      return this.time;
   }

   public int lift() {
      return this.lift;
   }

   public float pitch() {
      return this.pitch;
   }
}
