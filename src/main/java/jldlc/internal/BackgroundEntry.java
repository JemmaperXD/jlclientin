package jldlc.internal;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public final class BackgroundEntry {
   final String key;
   final String name;
   final String resource;
   final Path file;
   final SkyPreset sky;
   final String video;
   CompletableFuture<BufferedImage> thumbLoad;
   GpuImage thumb;
   boolean failed;
   int fill = -1;

   BackgroundEntry(String string, String string2, String string3, Path path) {
      this(string, string2, string3, path, null);
   }

   BackgroundEntry(String string, String string2, String string3, Path path, SkyPreset arg) {
      this(string, string2, string3, path, arg, null);
   }

   BackgroundEntry(String string, String string2, String string3, Path path, SkyPreset arg, String string4) {
      this.key = string;
      this.name = string2;
      this.resource = string3;
      this.file = path;
      this.sky = arg;
      this.video = string4;
   }

   boolean isWorld() {
      return this.resource == null && this.file == null && this.sky == null;
   }

   boolean isLive() {
      return this.sky != null;
   }

   boolean isUser() {
      return this.file != null;
   }

   boolean isVideo() {
      return this.video != null;
   }
}
