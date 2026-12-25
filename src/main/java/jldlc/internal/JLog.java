package jldlc.internal;

import java.io.BufferedOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Runtime diagnostics sink for the injected client.
 *
 * <p>Minecraft captures {@code System.out}/{@code System.err} into
 * {@code logs/latest.log}; keeping payload output there clutters the game log
 * and pins the dynamically injected classes in crash reports. Client
 * diagnostics are redirected to {@code ~/.config/jldlc/runtime.log} instead.
 * Set {@code -Djldlc.log=stdout} to opt back into the game log while debugging.
 */
public final class JLog {
   public static final PrintStream out = open();
   public static final PrintStream err = out;

   private JLog() {
   }

   private static PrintStream open() {
      try {
         if ("stdout".equalsIgnoreCase(System.getProperty("jldlc.log"))) {
            return System.out;
         }
         Path directory = Path.of(System.getProperty("user.home", "/tmp"), ".config", "jldlc");
         Files.createDirectories(directory);
         OutputStream stream = Files.newOutputStream(
            directory.resolve("runtime.log"),
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE,
            StandardOpenOption.TRUNCATE_EXISTING
         );
         return new PrintStream(new BufferedOutputStream(stream, 8192), true, StandardCharsets.UTF_8);
      } catch (Throwable ignored) {
         return new PrintStream(OutputStream.nullOutputStream(), true, StandardCharsets.UTF_8);
      }
   }

   public static void flush() {
      try {
         out.flush();
      } catch (Throwable ignored) {
      }
   }
}
