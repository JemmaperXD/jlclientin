package jldlc.internal;


public final class MusicTrack {
   private final String appId;
   private final String trackTitle;
   private final String artistName;
   private final boolean isPlaying;
   private final long posMs;
   private final long durationMs;
   private final long updatedAt;

   public MusicTrack(String app, String title, String artist, boolean playing, long pos, long duration, long stamp) {
      this.appId = app;
      this.trackTitle = title;
      this.artistName = artist;
      this.isPlaying = playing;
      this.posMs = pos;
      this.durationMs = duration;
      this.updatedAt = stamp;
   }

   public long position() {
      long l = this.isPlaying ? this.posMs + (System.currentTimeMillis() - this.updatedAt) : this.posMs;
      return this.durationMs > 0L ? Math.min(this.durationMs, l) : l;
   }

   public float progress() {
      return this.durationMs > 0L ? Math.min(1.0F, (float)this.position() / (float)this.durationMs) : -1.0F;
   }

   String key() {
      return this.appId + '|' + this.trackTitle + '|' + this.artistName;
   }

   public String source() {
      String text = this.appId.toLowerCase();
      if (text.contains("spotify")) {
         return "Spotify";
      } else if (text.contains("yandex")) {
         return "Yandex Music";
      } else if (text.contains("msedge")) {
         return "Edge";
      } else if (text.contains("chromium") || text.contains("chrome")) {
         return "Chrome";
      } else if (text.contains("firefox")) {
         return "Firefox";
      } else if (text.contains("opera")) {
         return "Opera";
      } else if (text.contains("zunemusic") || text.contains("media")) {
         return "Media Player";
      } else if (text.contains("vlc")) {
         return "VLC";
      } else if (!text.contains("apple") && !text.contains("itunes")) {
         String text2 = this.appId;
         int i = text2.indexOf(33);
         if (i >= 0) {
            text2 = text2.substring(0, i);
         }

         if (text2.endsWith(".exe")) {
            text2 = text2.substring(0, text2.length() - 4);
         }

         return text2.isEmpty() ? "Player" : text2;
      } else {
         return "Apple Music";
      }
   }

   public String app() {
      return this.appId;
   }

   public String title() {
      return this.trackTitle;
   }

   public String artist() {
      return this.artistName;
   }

   public boolean playing() {
      return this.isPlaying;
   }

   public long pos() {
      return this.posMs;
   }

   public long duration() {
      return this.durationMs;
   }

   public long stamp() {
      return this.updatedAt;
   }
}
