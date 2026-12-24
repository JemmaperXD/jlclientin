package jldlc.internal;

import java.nio.file.Path;

public final class FontFileRef {
   private final Path vpe;
   private final boolean vpf;

   FontFileRef(Path file, boolean own) {
      this.vpe = file;
      this.vpf = own;
   }

   public Path file() {
      return this.vpe;
   }

   public boolean own() {
      return this.vpf;
   }
}
