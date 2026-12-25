package jldlc.internal;

import jldlc.net.CloudFiles;
import jldlc.net.CloudStore;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class NeuroProfile {
   public static final String[] STAND_MODES = new String[]{
      "Mix",
      "Duel",
      "Strafe",
      "Jumpy",
      "Walk",
      "Still"
   };
   public static final String[] QUALITIES = new String[]{"Fast", "Normal", "Max"};
   public static final String[] SIZES = new String[]{"Small", "Medium", "Large"};
   public static final String[] PURPOSES = new String[]{
      "Aim", "Aura", "Mine", "Walk"
   };
   public static final int[] BOOSTS = new int[]{0, 10, 20};
   public static final String AIM = "aim";
   public static final String AURA = "aura";
   public static final String MINE = "mine";
   public static final String WALK = "walk";
   private static final String INDEX_KEY = "neuro.index";
   private static final String PROFILE_PREFIX = "neuro.p.";
   private static final String[] LEGACY_KEYS = new String[]{"data.stamp"};
   private static final Map<String, NeuroProfile> PROFILES = new LinkedHashMap<>();
   private static boolean indexLoaded;
   public final String name;
   private final Properties props = new Properties();
   private final Map<String, ReplayTape> replayTapes = new LinkedHashMap<>();
   private final Map<String, MineRecording> mineTapesById = new LinkedHashMap<>();
   private final Map<String, WalkTape> walkTapesById = new LinkedHashMap<>();
   private final Map<String, StudioModelSlot> models = new LinkedHashMap<>();
   private final Set<String> seenKeys = new HashSet<>();
   private volatile List<CloudFileEntry> cloudVersions = List.of();
   private volatile long versionsFetchedAt;
   private volatile boolean versionsBusy;
   private volatile int totalRecordings = -1;
   private volatile int loadedRecordings;
   private volatile boolean loadingRecordings;
   private volatile CompletableFuture<Void> loadFuture;

   private NeuroProfile(String string, String string2) {
      this.name = string;
      if (string2 != null && !string2.isEmpty()) {
         try {
            this.props.load(new StringReader(string2));
         } catch (IOException iOException) {
         }
      }

      for (String text : LEGACY_KEYS) {
         this.props.remove(text);
      }

      this.models.put("aim", new StudioModelSlot());
      this.models.put("aura", new StudioModelSlot());
      this.models.put("mine", new StudioModelSlot());
      this.models.put("walk", new StudioModelSlot());
   }

   public static synchronized List<NeuroProfile> list() {
      tjl();
      ArrayList list2 = new ArrayList<>(PROFILES.values());
      list2.sort(Comparator.<NeuroProfile>comparingLong(arg -> arg.getLong("created", 0L)).thenComparing(arg -> arg.name));
      return list2;
   }

   public static synchronized NeuroProfile open(String string) {
      if (string != null && !string.isBlank()) {
         tjl();
         return PROFILES.get(string);
      } else {
         return null;
      }
   }

   private static void tjl() {
      if (!indexLoaded) {
         indexLoaded = true;
         String text = CloudStore.get("neuro.index");
         if (text != null) {
            for (String text2 : text.split("\n")) {
               String text3 = text2.trim();
               if (!text3.isEmpty() && !PROFILES.containsKey(text3)) {
                  String text4 = CloudStore.get("neuro.p." + text3);
                  if (text4 != null && !text4.isEmpty()) {
                     PROFILES.put(text3, new NeuroProfile(text3, text4));
                  }
               }
            }
         }
      }
   }

   private static void tjm() {
      CloudStore.put("neuro.index", String.join("\n", PROFILES.keySet()));
   }

   public static String clean(String string) {
      StringBuilder stringBuilder = new StringBuilder();

      for (char ch : string.trim().toCharArray()) {
         if (Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_') {
            stringBuilder.append(ch);
         }
      }

      String text = stringBuilder.toString().trim();
      return text.length() > 24 ? text.substring(0, 24).trim() : text;
   }

   public static synchronized NeuroProfile create(String string) throws IOException {
      String text = clean(string);
      if (text.isEmpty()) {
         throw new IOException("empty");
      } else {
         tjl();
         if (PROFILES.containsKey(text)) {
            throw new IOException("exists");
         } else {
            NeuroProfile tiq2 = new NeuroProfile(text, null);
            tiq2.set("created", System.currentTimeMillis());
            tiq2.id();
            PROFILES.put(text, tiq2);
            tjm();
            tiq2.saveNow();
            return tiq2;
         }
      }
   }

   public static synchronized void delete(NeuroProfile arg) throws IOException {
      if (arg != null && PROFILES.remove(arg.name) != null) {
         tjm();
         CloudStore.put("neuro.p." + arg.name, "");
         String text = arg.id();
         CloudFiles.delete(null, "p/" + text + "/").exceptionally(throwable -> false);
         CloudFiles.delete(null, "r/" + text + "/").exceptionally(throwable -> false);
         synchronized (arg) {
            arg.replayTapes.clear();
            arg.mineTapesById.clear();
            arg.walkTapesById.clear();
         }
      }
   }

   public synchronized String id() {
      String text = this.props.getProperty("id");
      if (text == null || !text.matches("[0-9a-f]{12}")) {
         text = String.format(Locale.ROOT, "%012x", new SecureRandom().nextLong() & 281474976710655L);
         this.props.setProperty("id", text);
         this.save();
      }

      return text;
   }

   public String purpose() {
      String text = this.get("purpose", "Aim");
      return text.equalsIgnoreCase("Aura")
         ? "Aura"
         : (
            text.equalsIgnoreCase("Mine")
               ? "Mine"
               : (text.equalsIgnoreCase("Walk") ? "Walk" : "Aim")
         );
   }

   public boolean aura() {
      return this.purpose().equals("Aura");
   }

   public boolean mine() {
      return this.purpose().equals("Mine");
   }

   public boolean walk() {
      return this.purpose().equals("Walk");
   }

   public String kind() {
      return this.aura()
         ? "aura"
         : (this.mine() ? "mine" : (this.walk() ? "walk" : "aim"));
   }

   public synchronized List<WalkTape> walkTapes() {
      return new ArrayList<>(this.walkTapesById.values());
   }

   public synchronized void putWalkTape(String string, WalkTape arg) {
      this.walkTapesById.put(string, arg);
   }

   public void uploadWalkTape(String string, WalkTape arg) {
      LinkedHashMap map = new LinkedHashMap();
      map.put("kind", "walk");
      map.put("profile", this.name);
      map.put("ticks", String.valueOf(arg.ticks.size()));
      map.put("lanes", String.valueOf(arg.lanes.size()));
      this.uploadRecording("r/" + this.id() + "/" + string, arg::bytes, map);
   }

   public synchronized List<MineRecording> mineTapes() {
      return new ArrayList<>(this.mineTapesById.values());
   }

   public synchronized void putMineTape(String string, MineRecording arg) {
      this.mineTapesById.put(string, arg);
   }

   public synchronized List<ReplayTape> tapes() {
      return new ArrayList<>(this.replayTapes.values());
   }

   public synchronized void putTape(String string, ReplayTape arg) {
      this.replayTapes.put(string, arg);
   }

   public void uploadTape(String string, ReplayTape arg) {
      LinkedHashMap map = new LinkedHashMap();
      map.put("kind", "tape");
      map.put("profile", this.name);
      map.put("ticks", String.valueOf(arg.ticks.size()));
      this.uploadRecording("r/" + this.id() + "/" + string, arg::bytes, map);
   }

   public void uploadMineTape(String string, MineRecording arg) {
      LinkedHashMap map = new LinkedHashMap();
      map.put("kind", "mine");
      map.put("profile", this.name);
      map.put("ticks", String.valueOf(arg.ticks.size()));
      map.put("hits", String.valueOf(arg.hits.size()));
      this.uploadRecording("r/" + this.id() + "/" + string, arg::bytes, map);
   }

   private void uploadRecording(String string, UploadBytesSource arg, Map<String, String> map) {
      if (CloudFiles.online() && !Lifecycle.isStopping()) {
         Lifecycle.startThread("jldlc neuro upload", () -> {
            try {
               byte[] bs = arg.get();
               CloudFiles.put(string, bs, map).exceptionally(throwable -> false);
            } catch (IOException iOException) {
            }
         }, 1);
      }
   }

   public void prefetch() {
      this.loadRecordings(false);
      this.refreshVersions(false);
   }

   public int recordingsTotal() {
      return this.totalRecordings;
   }

   public int recordingsLoaded() {
      return this.loadedRecordings;
   }

   public boolean recordingsLoading() {
      return this.loadingRecordings;
   }

   public void loadRecordings(boolean bl) {
      CompletableFuture completableFuture;
      synchronized (this) {
         if (this.loadFuture == null || this.loadFuture.isCompletedExceptionally()) {
            if (!CloudFiles.online()) {
               return;
            }

            this.loadingRecordings = true;
            String text = "r/" + this.id() + "/";
            this.loadFuture = CloudFiles.list(text).thenCompose(list -> {
               this.totalRecordings = list.size();
               ArrayList list2 = new ArrayList();

               for (CloudFileEntry eyg2 : list) {
                  String var6x = eyg2.key().substring(text.length());
                  synchronized (this) {
                     if (this.replayTapes.containsKey(var6x) || this.mineTapesById.containsKey(var6x) || this.walkTapesById.containsKey(var6x) || !this.seenKeys.add(var6x)) {
                        this.loadedRecordings++;
                        continue;
                     }
                  }

                  boolean flag = "mine".equals(eyg2.meta().get("kind"));
                  boolean flag2 = "walk".equals(eyg2.meta().get("kind"));
                  list2.add(CloudFiles.get(eyg2.key()).thenAccept(bs -> {
                     try {
                        if (flag) {
                           MineRecording var5x = MineRecording.read(new ByteArrayInputStream(bs));
                           synchronized (this) {
                              this.mineTapesById.putIfAbsent(var6x, var5x);
                           }
                        } else if (flag2) {
                           WalkTape tzs2 = WalkTape.read(new ByteArrayInputStream(bs));
                           synchronized (this) {
                              this.walkTapesById.putIfAbsent(var6x, tzs2);
                           }
                        } else {
                           ReplayTape tmh2 = ReplayTape.read(new ByteArrayInputStream(bs));
                           synchronized (this) {
                              this.replayTapes.putIfAbsent(var6x, tmh2);
                           }
                        }
                     } catch (RuntimeException | IOException iOException) {
                     }

                     this.loadedRecordings++;
                  }).exceptionally(throwable -> null));
               }

               return CompletableFuture.allOf((CompletableFuture[])list2.toArray(new CompletableFuture[0]));
            }).whenComplete((void_, throwable) -> this.loadingRecordings = false);
         }

         completableFuture = this.loadFuture;
      }

      if (bl) {
         try {
            completableFuture.get(180L, TimeUnit.SECONDS);
         } catch (Exception exception) {
         }
      }
   }

   public List<CloudFileEntry> versions() {
      return this.cloudVersions;
   }

   public boolean versionsLoading() {
      return this.versionsBusy;
   }

   public void refreshVersions(boolean bl) {
      long l = System.currentTimeMillis();
      if (!this.versionsBusy && (bl || l - this.versionsFetchedAt >= 30000L) && CloudFiles.online()) {
         this.versionsBusy = true;
         this.versionsFetchedAt = l;
         CloudFiles.list("p/").whenComplete((list, throwable) -> {
            if (list != null) {
               ArrayList list2 = new ArrayList<>(list);
               list2.sort(Comparator.comparingLong(CloudFileEntry::uploaded).reversed());
               this.cloudVersions = list2;
            }

            this.versionsBusy = false;
         });
      }
   }

   public boolean ownVersion(CloudFileEntry arg) {
      return arg.key().startsWith("p/" + this.id() + "/");
   }

   public String activeKey(String string) {
      return this.get("model." + string, "");
   }

   public synchronized CloudSaveState cloud(String string) {
      return this.models.get(string).cloud;
   }

   public void useVersion(CloudFileEntry arg) {
      String text = arg.meta().getOrDefault("kind", this.kind());
      if (this.ownVersion(arg)) {
         this.set("model." + text, arg.key());
         this.save();
         synchronized (this) {
            StudioModelSlot tin2 = this.models.get(text);
            if (tin2 != null) {
               tin2.key = null;
               tin2.cloud = CloudSaveState.SAVED;
            }
         }
      } else {
         CloudFiles.get(arg.key())
            .thenAccept(
               bs -> {
                  String var4x = "p/"
                     + this.id()
                     + "/"
                     + text
                     + "/"
                     + System.currentTimeMillis();
                  LinkedHashMap map = new LinkedHashMap<>(arg.meta());
                  map.put("profile", this.name);
                  map.put("from", arg.meta().getOrDefault("profile", ""));
                  CloudFiles.put(var4x, bs, map).thenAccept(boolean_ -> {
                     this.set("model." + text, var4x);
                     this.save();
                     synchronized (this) {
                        StudioModelSlot var5x = this.models.get(text);
                        if (var5x != null) {
                           var5x.key = null;
                           var5x.cloud = CloudSaveState.SAVED;
                        }
                     }

                     this.refreshVersions(true);
                  });
               }
            )
            .exceptionally(throwable -> null);
      }
   }

   public void deleteVersion(CloudFileEntry arg) {
      if (this.ownVersion(arg)) {
         String text = arg.meta().getOrDefault("kind", this.kind());
         if (arg.key().equals(this.activeKey(text))) {
            this.set("model." + text, "");
            this.save();
            synchronized (this) {
               StudioModelSlot tin2 = this.models.get(text);
               if (tin2 != null) {
                  tin2.model = null;
                  tin2.key = null;
                  tin2.cloud = CloudSaveState.NONE;
               }
            }
         }

         ArrayList<CloudFileEntry> list = new ArrayList<>(this.cloudVersions);
         list.removeIf(arg2 -> arg2.key().equals(arg.key()));
         this.cloudVersions = list;
         CloudFiles.delete(List.of(arg.key()), null).whenComplete((boolean_, throwable) -> this.refreshVersions(true));
      }
   }

   public void clearRecordings() throws IOException {
      synchronized (this) {
         this.replayTapes.clear();
         this.mineTapesById.clear();
         this.walkTapesById.clear();
         this.seenKeys.clear();
         this.loadFuture = null;
         this.totalRecordings = 0;
         this.loadedRecordings = 0;
      }

      CloudFiles.delete(null, "r/" + this.id() + "/").exceptionally(throwable -> false);
      this.set("hits", 0);
      this.set("filtered", 0);
      this.set("ticks", 0);
      this.set("sessions", 0);
      this.set("mine.blocks", 0);
      this.set("mine.decisions", 0);
      this.set("mine.ticks", 0);
      this.set("mine.diamonds", 0);
      this.set("mine.farmed", 0);
      this.set("walk.ticks", 0);
      this.set("walk.meters", 0);
      this.set("walk.routes", 0);
      this.set("walk.jumps", 0);
      this.save();
   }

   public int mineBoost() {
      int i = this.getInt("mine.boost", 10);
      return i >= 20 ? 20 : (i >= 10 ? 10 : 0);
   }

   public AimModel model() {
      return (AimModel)this.tjo("aim");
   }

   public AimModel auraModel() {
      return (AimModel)this.tjo("aura");
   }

   public AimModel model(boolean bl) {
      return bl ? this.auraModel() : this.model();
   }

   public MineModel mineModel() {
      return (MineModel)this.tjo("mine");
   }

   public WalkModel walkModel() {
      return (WalkModel)this.tjo("walk");
   }

   public synchronized String walkIssue() {
      this.tjo("walk");
      return this.models.get("walk").issue;
   }

   public synchronized String modelIssue(boolean bl) {
      this.tjo(bl ? "aura" : "aim");
      return this.models.get(bl ? "aura" : "aim").issue;
   }

   public synchronized String mineIssue() {
      this.tjo("mine");
      return this.models.get("mine").issue;
   }

   public synchronized boolean modelLoading(String string) {
      return this.models.get(string).loading;
   }

   private synchronized Object tjo(String string) {
      StudioModelSlot tin2 = this.models.get(string);
      String text = this.activeKey(string);
      if (text.isEmpty() || text.equals(tin2.key) || tin2.loading || System.currentTimeMillis() < tin2.retryAt) {
         return tin2.model;
      } else if (!CloudFiles.online()) {
         return tin2.model;
      } else {
         tin2.loading = true;
         CloudFiles.get(text)
            .whenComplete(
               (bs, throwable) -> {
                  Object obj = null;
                  String text2 = "";
                  if (bs != null) {
                     try {
                        obj = "mine".equals(string)
                           ? MineModel.read(new ByteArrayInputStream(bs))
                           : ("walk".equals(string) ? WalkModel.read(new ByteArrayInputStream(bs)) : AimModel.read(new ByteArrayInputStream(bs)));
                     } catch (RuntimeException | IOException iOException) {
                        text2 = String.valueOf(iOException.getMessage()).startsWith("old model")
                           ? "old"
                           : "broken";
                     }
                  } else {
                     text2 = "missing";
                  }

                  synchronized (this) {
                     tin2.loading = false;
                     if (bs == null) {
                        tin2.retryAt = System.currentTimeMillis() + 30000L;
                        tin2.issue = text2;
                     } else if (text.equals(this.activeKey(string))) {
                        tin2.key = text;
                        tin2.issue = text2;
                        if (obj != null) {
                           tin2.model = obj;
                           tin2.cloud = CloudSaveState.SAVED;
                        }
                     }
                  }
               }
            );
         return tin2.model;
      }
   }

   public String dataStamp() {
      long l = 0L;
      List list = this.tapes();

      for (ReplayTape tmh2 : (Iterable<ReplayTape>)(list)) {
         l += tmh2.ticks.size();
      }

      return list.size()
         + ":"
         + l
         + ":"
         + this.clean()
         + ":"
         + 60
         + ":"
         + this.purpose();
   }

   public int needSamples() {
      String text = this.size();

      return switch (text) {
         case "Small" -> 3000;
         case "Large" -> 10000;
         default -> 6000;
      };
   }

   public int needFlicks() {
      String text = this.size();

      return switch (text) {
         case "Small" -> 60;
         case "Large" -> 200;
         default -> 120;
      };
   }

   public int needTracking() {
      String text = this.size();

      return switch (text) {
         case "Small" -> 1000;
         case "Large" -> 3500;
         default -> 2000;
      };
   }

   public void saveModel(AimModel arg, boolean bl) throws IOException {
      LinkedHashMap map = new LinkedHashMap();
      map.put("similarity", String.valueOf(Math.round(arg.similarity)));
      this.publishModel(bl ? "aura" : "aim", arg, arg.bytes(), map, arg.created);
   }

   public void saveMineModel(MineModel arg) throws IOException {
      LinkedHashMap map = new LinkedHashMap();
      map.put("top1", String.valueOf(Math.round(arg.top1)));
      map.put("hand", String.valueOf(Math.round(arg.hand.similarity)));
      map.put("legs", arg.legs == null ? "" : String.valueOf(Math.round(arg.legsAcc)));
      map.put("boost", String.valueOf(arg.boost));
      this.publishModel("mine", arg, arg.bytes(), map, arg.created);
   }

   public void saveWalkModel(WalkModel arg) throws IOException {
      LinkedHashMap map = new LinkedHashMap();
      map.put("keys", String.valueOf(Math.round(arg.keysAcc)));
      map.put("turn", String.valueOf(Math.round(arg.yawSim)));
      map.put("samples", String.valueOf(arg.samples));
      this.publishModel("walk", arg, arg.bytes(), map, arg.created);
   }

   private void publishModel(String string, Object object, byte[] bs, Map<String, String> map, long l) {
      String text = "p/" + this.id() + "/" + string + "/" + l;
      map.put("kind", string);
      map.put("profile", this.name);
      map.put("created", String.valueOf(l));
      synchronized (this) {
         StudioModelSlot tin2 = this.models.get(string);
         tin2.model = object;
         tin2.key = text;
         tin2.issue = "";
         tin2.loading = false;
         tin2.cloud = CloudFiles.online() ? CloudSaveState.SAVING : CloudSaveState.NONE;
      }

      if (CloudFiles.online()) {
         CloudFiles.put(text, bs, map).whenComplete((boolean_, throwable) -> {
            boolean flag = boolean_ != null && boolean_;
            if (flag) {
               this.set("model." + string, text);
               this.save();
            }

            synchronized (this) {
               StudioModelSlot var7x = this.models.get(string);
               if (text.equals(var7x.key)) {
                  var7x.cloud = flag ? CloudSaveState.SAVED : CloudSaveState.FAILED;
               }
            }

            this.refreshVersions(true);
         });
      }
   }

   public String get(String string, String string2) {
      String text = this.props.getProperty(string);
      return text == null ? string2 : text;
   }

   public int getInt(String string, int i) {
      try {
         return Integer.parseInt(this.props.getProperty(string, String.valueOf(i)).trim());
      } catch (NumberFormatException numberFormatException) {
         return i;
      }
   }

   public long getLong(String string, long l) {
      try {
         return Long.parseLong(this.props.getProperty(string, String.valueOf(l)).trim());
      } catch (NumberFormatException numberFormatException) {
         return l;
      }
   }

   public double getDouble(String string, double d) {
      try {
         return Double.parseDouble(this.props.getProperty(string, String.valueOf(d)).trim());
      } catch (NumberFormatException numberFormatException) {
         return d;
      }
   }

   public boolean getBool(String string, boolean bl) {
      String text = this.props.getProperty(string);
      return text == null ? bl : Boolean.parseBoolean(text.trim());
   }

   public synchronized void set(String string, Object object) {
      this.props.setProperty(string, String.valueOf(object));
   }

   public void add(String string, long l) {
      this.set(string, this.getLong(string, 0L) + l);
   }

   public int standCount() {
      return Math.max(1, Math.min(4, this.getInt("stands.count", 2)));
   }

   public String standMode() {
      String text = this.get("stands.mode", "Mix");

      for (String text2 : STAND_MODES) {
         if (text2.equalsIgnoreCase(text)) {
            return text2;
         }
      }

      return "Mix";
   }

   public double standNear() {
      return Math.max(2.0, Math.min(6.0, this.getDouble("stands.near", 2.3)));
   }

   public double standFar() {
      return Math.max(this.standNear(), Math.min(7.0, this.getDouble("stands.far", 3.5)));
   }

   public double standSpeed() {
      return Math.max(0.3, Math.min(1.6, this.getDouble("stands.speed", 1.0)));
   }

   public String quality() {
      String text = this.get("trainer.quality", "Normal");

      for (String text2 : QUALITIES) {
         if (text2.equalsIgnoreCase(text)) {
            return text2;
         }
      }

      return "Normal";
   }

   public String size() {
      String text = this.get("trainer.size", "Medium");

      for (String text2 : SIZES) {
         if (text2.equalsIgnoreCase(text)) {
            return text2;
         }
      }

      return "Medium";
   }

   public boolean mirror() {
      return this.getBool("trainer.mirror", true);
   }

   public boolean clean() {
      return this.getBool("trainer.clean", true);
   }

   public boolean fights() {
      return this.getBool("fights", false);
   }

   public AimTrainConfig trainerConfig() {
      AimTrainConfig tmk2 = new AimTrainConfig();
      String text = this.quality();

      tmk2.epochs = switch (text) {
         case "Fast" -> 20;
         case "Max" -> 70;
         default -> 40;
      };
      text = this.quality();

      tmk2.members = switch (text) {
         case "Fast" -> 1;
         case "Max" -> 3;
         default -> 2;
      };
      text = this.size();

      tmk2.hidden = switch (text) {
         case "Small" -> 32;
         case "Large" -> 80;
         default -> 48;
      };
      tmk2.mirror = this.mirror();
      tmk2.track = this.aura();
      tmk2.dropOvershoot = !tmk2.track && this.clean();
      tmk2.threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 2));
      return tmk2;
   }

   public void save() {
      String text = this.serializeProps();
      AsyncFileWriter.later("neuro profile " + this.name, () -> this.persistProps(text));
   }

   public void saveNow() throws IOException {
      this.persistProps(this.serializeProps());
   }

   private void persistProps(String string) {
      synchronized (NeuroProfile.class) {
         if (PROFILES.get(this.name) == this) {
            CloudStore.put("neuro.p." + this.name, string);
         }
      }
   }

   private synchronized String serializeProps() {
      StringBuilder stringBuilder = new StringBuilder();
      this.props
         .stringPropertyNames()
         .stream()
         .sorted()
         .forEach(
            string -> stringBuilder.append(string)
               .append('=')
               .append(this.props.getProperty(string).replace("\\", "\\\\"))
               .append('\n')
         );
      return stringBuilder.toString();
   }

   public String newTapeName() {
      return String.format(Locale.ROOT, "%d-%d", System.currentTimeMillis(), System.nanoTime() & 65535L);
   }
}
