package jldlc.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jldlc.internal.Lifecycle;
import jldlc.internal.LyricParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Online lyrics lookup for the Now Playing integration.
 *
 * <p>LRCLIB is queried first (both /api/get and /api/search), with NetEase
 * Cloud Music used as a fallback source for synced LRC lyrics. Lookups run
 * asynchronously on daemon worker threads so the render thread never blocks:
 * {@link #get} returns a cached result immediately and starts a background
 * fetch when the track is not cached yet.
 */
public final class LyricsRepository {
   private static final String CLIENT_USER_AGENT = "JLClient/2.0 (+https://github.com/JemmaperXD/jlclientmod)";
   private static final String BROWSER_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";
   private static final String NETEASE_REFERER = "https://music.163.com/";
   private static final int MAX_CACHE_ENTRIES = 128;
   private static final int MAX_RESPONSE_CHARS = 2_000_000;
   private static final int CONNECT_TIMEOUT_MS = 4_000;
   private static final int READ_TIMEOUT_MS = 8_000;
   private static final long SUCCESS_TTL_MS = TimeUnit.HOURS.toMillis(6);
   private static final long FAILURE_TTL_MS = TimeUnit.SECONDS.toMillis(45);

   private static final Object LOCK = new Object();
   private static final Map<String, CacheEntry> CACHE = new LinkedHashMap<>(32, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
         return this.size() > MAX_CACHE_ENTRIES;
      }
   };
   private static final Set<String> IN_FLIGHT = new HashSet<>();
   private static final ExecutorService WORKER = Lifecycle.newFixedThreadPool("jldlc Lyrics lookup", 2);

   private LyricsRepository() {
   }

   public static synchronized void shutdown() {
      WORKER.shutdownNow();
      synchronized (LOCK) {
         CACHE.clear();
         IN_FLIGHT.clear();
      }
   }

   /**
    * Returns the lyrics for the given track when they are already cached.
    * A cache miss schedules a background lookup and returns {@code null}.
    */
   public static LyricParser get(String title, String artist, long durationMs) {
      String cleanTitle = title == null ? "" : title.trim();
      if (cleanTitle.isEmpty()) {
         return null;
      }

      String cleanArtist = artist == null ? "" : artist.trim();
      String key = normalize(cleanTitle) + '\u0001' + normalize(cleanArtist) + '\u0001' + Math.max(0L, Math.round(durationMs / 1000.0));
      long now = System.currentTimeMillis();

      synchronized (LOCK) {
         CacheEntry cached = CACHE.get(key);
         if (cached != null && now < cached.expiresAt) {
            return cached.parser;
         }

         if (!IN_FLIGHT.add(key)) {
            return null;
         }
      }

      try {
         WORKER.execute(() -> {
            LyricParser parser = null;
            try {
               parser = fetch(cleanTitle, cleanArtist, durationMs);
            } catch (Throwable ignored) {
               // Network failures are treated as a cache miss and retried later.
            }

            synchronized (LOCK) {
               boolean found = parser != null && !parser.isEmpty();
               long expiresAt = System.currentTimeMillis() + (found ? SUCCESS_TTL_MS : FAILURE_TTL_MS);
               CACHE.put(key, new CacheEntry(found ? parser : null, expiresAt));
               IN_FLIGHT.remove(key);
            }
         });
      } catch (RejectedExecutionException rejectedExecutionException) {
         synchronized (LOCK) {
            IN_FLIGHT.remove(key);
         }
      }

      return null;
   }

   private static LyricParser fetch(String title, String artist, long durationMs) {
      LyricParser parser = lookupLrclib(title, artist, durationMs);
      if (parser != null && !parser.isEmpty()) {
         return parser;
      }

      parser = lookupNetEase(title, artist, durationMs);
      if (parser != null && !parser.isEmpty()) {
         return parser;
      }

      return null;
   }

   private static LyricParser lookupLrclib(String title, String artist, long durationMs) {
      long seconds = durationMs > 0L ? Math.round(durationMs / 1000.0) : 0L;
      StringBuilder url = new StringBuilder("https://lrclib.net/api/get?track_name=").append(encode(title));
      if (!artist.isEmpty()) {
         url.append("&artist_name=").append(encode(artist));
      }
      if (seconds > 0L) {
         url.append("&duration=").append(seconds);
      }

      LyricParser fallback = null;
      Response response = httpGet(url.toString(), CLIENT_USER_AGENT, "application/json", null);
      if (response.status == 200) {
         LyricParser parser = parseLrclibEntry(JsonParser.parseString(response.body), durationMs);
         if (parser != null && !parser.isEmpty()) {
            if (parser.hasWordTimings()) {
               return parser;
            }
            fallback = parser;
         }
      }

      StringBuilder search = new StringBuilder("https://lrclib.net/api/search?track_name=").append(encode(title));
      if (!artist.isEmpty()) {
         search.append("&artist_name=").append(encode(artist));
      }

      response = httpGet(search.toString(), CLIENT_USER_AGENT, "application/json", null);
      if (response.status != 200) {
         return fallback;
      }

      JsonElement root = JsonParser.parseString(response.body);
      if (!root.isJsonArray()) {
         return fallback;
      }

      JsonArray results = root.getAsJsonArray();
      JsonObject best = null;
      double bestScore = Double.NEGATIVE_INFINITY;
      String normalizedTitle = normalize(title);
      String normalizedArtist = normalize(artist);

      for (JsonElement element : results) {
         if (!element.isJsonObject()) {
            continue;
         }

         JsonObject candidate = element.getAsJsonObject();
         if (getBoolean(candidate, "instrumental")) {
            continue;
         }

         String synced = getString(candidate, "syncedLyrics");
         String plain = getString(candidate, "plainLyrics");
         String wordFile = getString(candidate, "lyricsfile");
         boolean wordSync = getBoolean(candidate, "hasWordSync") || (wordFile != null && !wordFile.isBlank());
         boolean hasSynced = wordSync || (synced != null && !synced.isBlank());
         boolean hasPlain = plain != null && !plain.isBlank();
         if (!hasSynced && !hasPlain) {
            continue;
         }

         double score = wordSync ? 140.0 : (hasSynced ? 100.0 : 10.0);
         String candidateTitle = normalize(getString(candidate, "trackName"));
         if (!normalizedTitle.isEmpty() && !candidateTitle.isEmpty()) {
            if (candidateTitle.equals(normalizedTitle)) {
               score += 30.0;
            } else if (candidateTitle.contains(normalizedTitle) || normalizedTitle.contains(candidateTitle)) {
               score += 15.0;
            }
         }
         String candidateArtist = normalize(getString(candidate, "artistName"));
         if (!normalizedArtist.isEmpty()
            && !candidateArtist.isEmpty()
            && (candidateArtist.contains(normalizedArtist) || normalizedArtist.contains(candidateArtist))) {
            score += 20.0;
         }
         double candidateDuration = getDouble(candidate, "duration");
         if (durationMs > 0L && candidateDuration > 0.0) {
            double diff = Math.abs(candidateDuration - durationMs / 1000.0);
            score -= Math.min(diff, 60.0);
            if (diff <= 3.0) {
               score += 30.0;
            } else if (diff <= 8.0) {
               score += 10.0;
            }
         }

         if (score > bestScore) {
            bestScore = score;
            best = candidate;
         }
      }

      LyricParser searched = best == null ? null : parseLrclibEntry(best, durationMs);
      if (searched != null && !searched.isEmpty()) {
         if (searched.hasWordTimings()) {
            return searched;
         }
         if (fallback == null) {
            fallback = searched;
         }
      }
      return fallback;
   }

   private static LyricParser parseLrclibEntry(JsonElement element, long durationMs) {
      if (element == null || !element.isJsonObject()) {
         return null;
      }

      JsonObject object = element.getAsJsonObject();
      if (getBoolean(object, "instrumental")) {
         return null;
      }

      String wordFile = getString(object, "lyricsfile");
      if (wordFile != null && !wordFile.isBlank()) {
         LyricParser parser = LyricParser.parseWordSyncFile(wordFile);
         if (!parser.isEmpty() && parser.hasWordTimings()) {
            return parser;
         }
      }

      String synced = getString(object, "syncedLyrics");
      if (synced != null && !synced.isBlank()) {
         LyricParser parser = LyricParser.parse(synced);
         if (!parser.isEmpty()) {
            return parser;
         }
      }

      String plain = getString(object, "plainLyrics");
      if (plain != null && !plain.isBlank()) {
         LyricParser parser = LyricParser.parsePlain(plain, durationMs);
         if (!parser.isEmpty()) {
            return parser;
         }
      }

      return null;
   }

   private static LyricParser lookupNetEase(String title, String artist, long durationMs) {
      String query = artist.isEmpty() ? title : title + ' ' + artist;
      String url = "https://music.163.com/api/search/get?s=" + encode(query) + "&type=1&limit=10&offset=0";
      Response response = httpGet(url, BROWSER_USER_AGENT, "application/json", NETEASE_REFERER);
      if (response.status != 200) {
         return null;
      }

      JsonElement root = JsonParser.parseString(response.body);
      if (!root.isJsonObject()) {
         return null;
      }

      JsonElement resultElement = root.getAsJsonObject().get("result");
      if (resultElement == null || !resultElement.isJsonObject()) {
         return null;
      }

      JsonElement songsElement = resultElement.getAsJsonObject().get("songs");
      if (songsElement == null || !songsElement.isJsonArray()) {
         return null;
      }

      String normalizedTitle = normalize(title);
      String normalizedArtist = normalize(artist);
      long bestId = -1L;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (JsonElement element : songsElement.getAsJsonArray()) {
         if (!element.isJsonObject()) {
            continue;
         }

         JsonObject song = element.getAsJsonObject();
         long id = getLong(song, "id");
         if (id <= 0L) {
            continue;
         }

         String songName = normalize(getString(song, "name"));
         StringBuilder artists = new StringBuilder();
         JsonElement artistsElement = song.get("artists");
         if (artistsElement != null && artistsElement.isJsonArray()) {
            for (JsonElement artistElement : artistsElement.getAsJsonArray()) {
               if (artistElement.isJsonObject()) {
                  String name = getString(artistElement.getAsJsonObject(), "name");
                  if (name != null && !name.isBlank()) {
                     if (artists.length() > 0) {
                        artists.append(' ');
                     }
                     artists.append(normalize(name));
                  }
               }
            }
         }

         double score = 0.0;
         if (!normalizedTitle.isEmpty() && songName.equals(normalizedTitle)) {
            score += 80.0;
         } else if (!normalizedTitle.isEmpty() && (songName.contains(normalizedTitle) || normalizedTitle.contains(songName))) {
            score += 40.0;
         }

         if (!normalizedArtist.isEmpty()) {
            if (artists.toString().contains(normalizedArtist) || normalizedArtist.contains(artists.toString())) {
               score += 40.0;
            } else {
               score -= 20.0;
            }
         }

         long songDuration = getLong(song, "duration");
         if (durationMs > 0L && songDuration > 0L) {
            double diff = Math.abs(songDuration / 1000.0 - durationMs / 1000.0);
            score -= Math.min(diff, 60.0);
            if (diff <= 3.0) {
               score += 20.0;
            }
         }

         if (score > bestScore) {
            bestScore = score;
            bestId = id;
         }
      }

      if (bestId <= 0L || bestScore < 30.0) {
         return null;
      }

      String lyricUrl = "https://music.163.com/api/song/lyric?id=" + bestId + "&lv=1&kv=1&tv=-1";
      response = httpGet(lyricUrl, BROWSER_USER_AGENT, "application/json", NETEASE_REFERER);
      if (response.status != 200) {
         return null;
      }

      JsonElement lyricRoot = JsonParser.parseString(response.body);
      if (!lyricRoot.isJsonObject()) {
         return null;
      }

      JsonElement lrcElement = lyricRoot.getAsJsonObject().get("lrc");
      if (lrcElement == null || !lrcElement.isJsonObject()) {
         return null;
      }

      String lyric = getString(lrcElement.getAsJsonObject(), "lyric");
      if (lyric == null || lyric.isBlank()) {
         return null;
      }

      LyricParser parser = LyricParser.parse(lyric);
      return parser.isEmpty() ? null : parser;
   }

   private static Response httpGet(String url, String userAgent, String accept, String referer) {
      HttpURLConnection connection = null;
      try {
         URL target = URI.create(url).toURL();
         connection = (HttpURLConnection)target.openConnection();
         connection.setRequestMethod("GET");
         connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
         connection.setReadTimeout(READ_TIMEOUT_MS);
         connection.setInstanceFollowRedirects(true);
         connection.setRequestProperty("User-Agent", userAgent);
         connection.setRequestProperty("Accept", accept);
         connection.setRequestProperty("Accept-Encoding", "identity");
         if (referer != null) {
            connection.setRequestProperty("Referer", referer);
         }

         int status = connection.getResponseCode();
         InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
         if (stream == null) {
            return new Response(status, "");
         }

         StringBuilder body = new StringBuilder();
         try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) >= 0) {
               if (body.length() + read > MAX_RESPONSE_CHARS) {
                  break;
               }
               body.append(buffer, 0, read);
            }
         }
         return new Response(status, body.toString());
      } catch (Throwable throwable) {
         return new Response(-1, "");
      } finally {
         if (connection != null) {
            connection.disconnect();
         }
      }
   }

   private static String encode(String value) {
      return URLEncoder.encode(value, StandardCharsets.UTF_8);
   }

   private static String normalize(String value) {
      if (value == null) {
         return "";
      }
      return value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
   }

   private static String getString(JsonObject object, String name) {
      JsonElement element = object.get(name);
      if (element == null || element.isJsonNull()) {
         return null;
      }
      try {
         return element.getAsString();
      } catch (RuntimeException runtimeException) {
         return null;
      }
   }

   private static boolean getBoolean(JsonObject object, String name) {
      JsonElement element = object.get(name);
      if (element == null || element.isJsonNull()) {
         return false;
      }
      try {
         return element.getAsBoolean();
      } catch (RuntimeException runtimeException) {
         return false;
      }
   }

   private static long getLong(JsonObject object, String name) {
      JsonElement element = object.get(name);
      if (element == null || element.isJsonNull()) {
         return 0L;
      }
      try {
         return element.getAsLong();
      } catch (RuntimeException runtimeException) {
         return 0L;
      }
   }

   private static double getDouble(JsonObject object, String name) {
      JsonElement element = object.get(name);
      if (element == null || element.isJsonNull()) {
         return 0.0;
      }
      try {
         return element.getAsDouble();
      } catch (RuntimeException runtimeException) {
         return 0.0;
      }
   }

   private static final class CacheEntry {
      private final LyricParser parser;
      private final long expiresAt;

      private CacheEntry(LyricParser parser, long expiresAt) {
         this.parser = parser;
         this.expiresAt = expiresAt;
      }
   }

   private static final class Response {
      private final int status;
      private final String body;

      private Response(int status, String body) {
         this.status = status;
         this.body = body;
      }
   }
}
