package jldlc.internal;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Now Playing backend for Windows via the WinRT
 * GlobalSystemMediaTransportControlsSessionManager API, driven from a
 * persistent PowerShell process. This is the bridge the client originally
 * shipped with; it watches whatever app owns the media session (Spotify,
 * browsers, Media Player, ...) and forwards play/pause, next and previous.
 *
 * <p>State polling uses one long-lived powershell.exe; commands spawn a
 * short-lived one-shot process so they never block the render thread.
 * If the poller exits, it is restarted with a short backoff.
 */
public final class WindowsMediaBackend implements NowPlayingBackend {
   private static final long POLL_INTERVAL_MS = 800L;
   private static final long RECONNECT_DELAY_MS = 3000L;
   private final Object lifecycle = new Object();
   private volatile boolean running;
   private volatile Process poller;
   private volatile Listener listener;
   private Thread reader;
   private ExecutorService commands;

   @Override
   public void start(Listener listener) {
      this.listener = listener;
      synchronized (this.lifecycle) {
         if (this.reader != null) {
            return;
         }

         this.running = true;
         this.commands = Lifecycle.newSingleThreadExecutor("jldlc NowPlaying command");
         this.reader = Lifecycle.newThread("jldlc NowPlaying WinRT", this::readLoop);
         this.reader.start();
      }
   }

   private void readLoop() {
      while (this.running) {
         Process process = null;
         boolean failed = false;

         try {
            process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                  "-EncodedCommand", encoded(pollerScript()))
               .redirectErrorStream(false)
               .start();
            this.poller = process;

            BufferedReader stdout = new BufferedReader(
               new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
            );

            String line;
            while (this.running && (line = stdout.readLine()) != null) {
               handleLine(line.trim());
            }
         } catch (Throwable throwable) {
            if (!this.running) {
               return;
            }

            failed = true;
         } finally {
            if (process != null) {
               process.destroyForcibly();
            }

            if (this.poller == process) {
               this.poller = null;
            }
         }

         sleepQuietly(failed ? RECONNECT_DELAY_MS : POLL_INTERVAL_MS);
      }
   }

   private void handleLine(String line) {
      Listener listener = this.listener;
      if (listener == null || line.isEmpty()) {
         return;
      }

      if (line.equals("N")) {
         listener.onTrack(null);
         listener.onArtwork(null);
         return;
      }

      String[] parts = line.split("\\|", -1);
      if (parts.length != 7 || !parts[0].equals("T")) {
         return;
      }

      String app = parts[1];
      String title = parts[2];
      String artist = parts[3];
      boolean playing = parts[4].equals("1");

      long position;
      long duration;
      try {
         position = Long.parseLong(parts[5]);
         duration = Long.parseLong(parts[6]);
      } catch (NumberFormatException numberformatexception) {
         return;
      }

      if (title.isEmpty() && !playing) {
         listener.onTrack(null);
         listener.onArtwork(null);
         return;
      }

      listener.onTrack(
         new MusicTrack(app, title.isEmpty() ? app : title, artist, playing, position, duration, System.currentTimeMillis())
      );
      listener.onArtwork(null);
   }

   @Override
   public void command(String action) {
      String member = switch (action == null ? "" : action.toLowerCase(Locale.ROOT)) {
         case ACTION_TOGGLE -> "toggle";
         case ACTION_NEXT -> "next";
         case ACTION_PREV -> "prev";
         default -> null;
      };

      if (member == null) {
         return;
      }

      ExecutorService executor = this.commands;
      if (executor == null) {
         return;
      }

      executor.execute(() -> {
         try {
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                  "-EncodedCommand", encoded(commandScript(member)))
               .redirectErrorStream(true)
               .start();
            if (!process.waitFor(8L, TimeUnit.SECONDS)) {
               process.destroyForcibly();
            }
         } catch (Throwable ignored) {
         }
      });
   }

   private static String encoded(String script) {
      return Base64.getEncoder()
         .encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
   }

   private static String pollerScript() {
      return String.join("\n", new String[]{
         "$ErrorActionPreference='SilentlyContinue'",
         "[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]",
         "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
         "$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
         "function Await($op, $resultType) {",
         "  $task = $asTaskGeneric.MakeGenericMethod($resultType).Invoke($null, @($op))",
         "  [void]$task.Wait(5000)",
         "  return $task.Result",
         "}",
         "$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])",
         "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8",
         "while ($true) {",
         "  $session = $manager.GetCurrentSession()",
         "  if (-not $session) {",
         "    $session = @($manager.GetSessions()) | Where-Object { $_.GetPlaybackInfo().PlaybackStatus -eq 'Playing' } | Select-Object -First 1",
         "  }",
         "  if ($session) {",
         "    $props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])",
         "    $info = $session.GetPlaybackInfo()",
         "    $timeline = $session.GetTimelineProperties()",
         "    $duration = [int64](($timeline.EndTime.Ticks - $timeline.StartTime.Ticks) / 10000)",
         "    $position = [int64]($timeline.Position.Ticks / 10000)",
         "    $playing = 0",
         "    if ($info.PlaybackStatus -eq 'Playing') { $playing = 1 }",
         "    $title = @($props.Title)[0] -replace '\\|',' '",
         "    $artist = @($props.Artist)[0] -replace '\\|',' '",
         "    if (-not $artist) { $artist = @($props.AlbumArtist)[0] -replace '\\|',' ' }",
         "    $app = @($session.SourceAppUserModelId)[0] -replace '\\|',' '",
         "    Write-Output ('T|' + $app + '|' + $title + '|' + $artist + '|' + $playing + '|' + $position + '|' + $duration)",
         "  } else {",
         "    Write-Output 'N'",
         "  }",
         "  Start-Sleep -Milliseconds 700",
         "}"
      });
   }

   private static String commandScript(String action) {
      return String.join("\n", new String[]{
         "$ErrorActionPreference='SilentlyContinue'",
         "[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]",
         "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
         "$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
         "function Await($op, $resultType) {",
         "  $task = $asTaskGeneric.MakeGenericMethod($resultType).Invoke($null, @($op))",
         "  [void]$task.Wait(5000)",
         "  return $task.Result",
         "}",
         "$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])",
         "$session = $manager.GetCurrentSession()",
         "if (-not $session) {",
         "  $session = @($manager.GetSessions()) | Select-Object -First 1",
         "}",
         "if ($session) {",
         "  if ('toggle' -eq '" + action + "') { [void]Await ($session.TryPlayPauseAsync()) ([bool]) }",
         "  elseif ('next' -eq '" + action + "') { [void]Await ($session.TrySkipNextAsync()) ([bool]) }",
         "  elseif ('prev' -eq '" + action + "') { [void]Await ($session.TrySkipPreviousAsync()) ([bool]) }",
         "}"
      });
   }

   private static void sleepQuietly(long millis) {
      try {
         Thread.sleep(millis);
      } catch (InterruptedException interruptedexception) {
         Thread.currentThread().interrupt();
      }
   }

   @Override
   public void close() {
      this.running = false;
      synchronized (this.lifecycle) {
         Process process = this.poller;
         if (process != null) {
            process.destroyForcibly();
         }

         if (this.commands != null) {
            this.commands.shutdownNow();
            this.commands = null;
         }
         if (this.reader != null) {
            this.reader.interrupt();
            this.reader = null;
         }
      }
   }
}
