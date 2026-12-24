package jldlc.internal;

import java.nio.file.Path;

public final class SoundFileVariants {
   private final String title;
   private final Path bothPath;
   private final Path onPath;
   private final Path offPath;

   public SoundFileVariants(String name, Path both, Path on, Path off) {
      this.title = name;
      this.bothPath = both;
      this.onPath = on;
      this.offPath = off;
   }

   SoundFileVariants with(Boolean boolean_, Path path) {
      if (boolean_ == null) {
         return this.bothPath != null ? this : new SoundFileVariants(this.title, path, this.onPath, this.offPath);
      } else if (boolean_) {
         return this.onPath != null ? this : new SoundFileVariants(this.title, this.bothPath, path, this.offPath);
      } else {
         return this.offPath != null ? this : new SoundFileVariants(this.title, this.bothPath, this.onPath, path);
      }
   }

   public String name() {
      return this.title;
   }

   public Path both() {
      return this.bothPath;
   }

   public Path on() {
      return this.onPath;
   }

   public Path off() {
      return this.offPath;
   }
}
