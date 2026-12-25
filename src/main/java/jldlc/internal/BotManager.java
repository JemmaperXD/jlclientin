package jldlc.internal;

import jldlc.Jldlc;
import jldlc.modules.ModuleManager;
import jldlc.modules.player.Bots;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class BotManager {
   private static final BotManager instance = new BotManager();
   private static final Pattern namePattern = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Minecraft mc = Minecraft.getInstance();
   private static final long frameBudgetNanos = 10000000L;
   private static final long joinThrottleMs = 2500L;
   private static final long joinTimeoutMs = 20000L;
   private final List<BotClient> bots = new CopyOnWriteArrayList<>();
   private final Random random = new Random();
   private final Set<BotClient> lastBroadcastTargets = Collections.newSetFromMap(new IdentityHashMap<>());
   private int viewDistance = 4;
   private boolean ticking;
   private int botCursor;
   private volatile boolean loaded;
   private long lastJoinAttemptMs;
   private long lastBroadcastMs;

   private BotManager() {
   }

   public static BotManager get() {
      return instance;
   }

   public List<BotClient> getBots() {
      this.ensureLoaded();
      return this.bots;
   }

   public static boolean isValidName(String string) {
      return string != null && namePattern.matcher(string).matches();
   }

   public BotClient find(String string) {
      this.ensureLoaded();

      for (BotClient dtv2 : this.bots) {
         if (dtv2.getName().equalsIgnoreCase(string)) {
            return dtv2;
         }
      }

      return null;
   }

   public BotClient add(String string, String string2) {
      if (isValidName(string) && string2 != null && !string2.isBlank()) {
         BotClient dtv2 = this.find(string);
         if (dtv2 != null) {
            return dtv2;
         } else {
            BotClient dtv3 = new BotClient(string, string2.trim());
            this.bots.add(dtv3);
            BotSessionState.any = true;
            this.staggerAll();
            this.persist();
            dtv3.connect();
            return dtv3;
         }
      } else {
         return null;
      }
   }

   public void remove(BotClient arg) {
      if (arg != null && this.bots.remove(arg)) {
         this.lastBroadcastTargets.remove(arg);
         arg.release();
         BotSessionState.any = !this.bots.isEmpty();
         this.staggerAll();
         this.persist();
      }
   }

   private static ModuleManager getModuleManager() {
      Jldlc client = Jldlc.getInstance();
      return client == null ? null : client.getModuleManager();
   }

   private void ensureLoaded() {
      if (!this.loaded && mc.isSameThread() && mc.gameDirectory != null && getModuleManager() != null) {
         this.loaded = true;
         BotsConfig ejz2 = BotStoreCodec.load();
         if (ejz2.viewDistance() > 0) {
            this.viewDistance = Math.max(2, Math.min(12, ejz2.viewDistance()));
         }

         for (ServerAccount ejs2 : ejz2.bots()) {
            if (isValidName(ejs2.name()) && ejs2.address() != null && !ejs2.address().isBlank() && this.find(ejs2.name()) == null) {
               try {
                  BotClient dtv2 = new BotClient(ejs2.name(), ejs2.address().trim());
                  dtv2.restore(ejs2.password(), ejs2.autoReconnect());
                  this.bots.add(dtv2);
               } catch (Throwable throwable2) {
               }
            }
         }

         BotSessionState.any = !this.bots.isEmpty();
         this.staggerAll();

         Lifecycle.addShutdownHook("jldlc bots", this::persist);
      }
   }

   public void persist() {
      if (this.loaded) {
         BotStoreCodec.save(this.bots, this.viewDistance);
      }
   }

   public void shutdown() {
      try {
         this.persist();
      } catch (Throwable ignored) {
      }
      for (BotClient bot : new ArrayList<>(this.bots)) {
         try {
            bot.release();
         } catch (Throwable ignored) {
         }
      }
      this.bots.clear();
      this.lastBroadcastTargets.clear();
      this.loaded = false;
      BotSessionState.any = false;
   }

   public int connectAll() {
      int i = 0;

      for (BotClient dtv2 : this.bots) {
         if (dtv2.getStatus() == BotConnectionState.OFFLINE || dtv2.getStatus() == BotConnectionState.FAILED) {
            dtv2.connect();
            i++;
         }
      }

      return i;
   }

   private void staggerAll() {
      long l = System.nanoTime();
      int i = this.bots.size();

      for (int i2 = 0; i2 < i; i2++) {
         this.bots.get(i2).stagger(l, i2, i);
      }
   }

   boolean tryStartJoin(BotClient arg) {
      long l = System.currentTimeMillis();
      if (l - this.lastJoinAttemptMs < 2500L) {
         return false;
      } else {
         for (BotClient dtv2 : this.bots) {
            if (dtv2 != arg && dtv2.isJoining() && l - dtv2.getStatusTime() < 20000L) {
               return false;
            }
         }

         this.lastJoinAttemptMs = l;
         return true;
      }
   }

   private List<BotClient> onlineBotsShuffled() {
      ArrayList list = new ArrayList();

      for (BotClient dtv2 : this.bots) {
         if (dtv2.getStatus() == BotConnectionState.ONLINE && dtv2.getPlayer() != null) {
            list.add(dtv2);
         }
      }

      Collections.shuffle(list, this.random);
      return list;
   }

   public int broadcast(String string) {
      String text = string == null ? "" : string.trim();
      if (text.isEmpty()) {
         return 0;
      } else {
         List list = this.onlineBotsShuffled();
         long l = 0L;

         for (BotClient dtv2 : (Iterable<BotClient>)(list)) {
            dtv2.schedule(l, () -> dtv2.sendChat(text));
            l += 400L + this.random.nextInt(900);
         }

         this.lastBroadcastMs = System.currentTimeMillis();
         this.lastBroadcastTargets.clear();
         this.lastBroadcastTargets.addAll(list);
         return list.size();
      }
   }

   public long getLastBroadcast() {
      return this.lastBroadcastMs;
   }

   public boolean wasBroadcastTarget(BotClient arg) {
      return this.lastBroadcastTargets.contains(arg);
   }

   public int setF0All(boolean bl) {
      List list = this.onlineBotsShuffled();
      long l = 0L;
      int i = 0;

      for (BotClient dtv2 : (Iterable<BotClient>)(list)) {
         if (dtv2.f0Run() != bl || dtv2.f0Want() != bl) {
            dtv2.schedule(l, () -> dtv2.setF0(bl));
            l += bl ? 1500L + this.random.nextInt(2500) : 150L + this.random.nextInt(450);
            i++;
         }
      }

      return i;
   }

   public int setF1All(boolean bl) {
      List list = this.onlineBotsShuffled();
      long l = 0L;
      int i = 0;
      int i2 = 0;

      for (BotClient dtv2 : (Iterable<BotClient>)(list)) {
         if (dtv2.f1Run() != bl || dtv2.f1Want() != bl) {
            if (bl) {
               dtv2.f1ref().setLootStart(i2++);
            }

            dtv2.schedule(l, () -> dtv2.setF1(bl));
            l += bl ? 1500L + this.random.nextInt(2500) : 150L + this.random.nextInt(450);
            i++;
         }
      }

      return i;
   }

   public int setF2All(boolean bl) {
      List list = this.onlineBotsShuffled();
      long l = 0L;
      int i = 0;

      for (BotClient dtv2 : (Iterable<BotClient>)(list)) {
         if (dtv2.f2Run() != bl || dtv2.f2Want() != bl) {
            dtv2.schedule(l, () -> dtv2.setF2(bl));
            l += bl ? 1500L + this.random.nextInt(2500) : 150L + this.random.nextInt(450);
            i++;
         }
      }

      return i;
   }

   public int setF3All(boolean bl) {
      List list = this.onlineBotsShuffled();
      long l = 0L;
      int i = 0;

      for (BotClient dtv2 : (Iterable<BotClient>)(list)) {
         if ((dtv2.f3Run() != bl || dtv2.f3Want() != bl) && (!bl || !dtv2.f3ref().isLocked())) {
            dtv2.schedule(l, () -> dtv2.setF3(bl));
            l += bl ? 1500L + this.random.nextInt(2500) : 150L + this.random.nextInt(450);
            i++;
         }
      }

      return i;
   }

   public int stopAll() {
      int i = 0;
      long l = 0L;

      for (BotClient dtv2 : this.bots) {
         if (dtv2.isActive() || dtv2.f0Want() || dtv2.f1Want() || dtv2.f2Want() || dtv2.f3Want()) {
            dtv2.schedule(l, dtv2::stopAutomation);
            l += 150L + this.random.nextInt(450);
            i++;
         }
      }

      return i;
   }

   public void resetFarmStats() {
      for (BotClient dtv2 : this.bots) {
         dtv2.f0ref().resetFarmStats();
         dtv2.f1ref().resetFarmStats();
      }
   }

   public int getViewDistance() {
      return this.viewDistance;
   }

   public void setViewDistance(int i) {
      int i2 = Math.max(2, Math.min(12, i));
      if (i2 != this.viewDistance) {
         this.viewDistance = i2;
         this.persist();
      }
   }

   public boolean isSolvingCaptcha() {
      ModuleManager module = getModuleManager();
      Bots bots = module == null ? null : module.get(Bots.class);
      return bots == null || bots.solvesCaptcha();
   }

   public String suggestAddress() {
      ServerData serverInfo = mc.getCurrentServer();
      if (serverInfo != null && serverInfo.ip != null && !serverInfo.ip.isBlank()) {
         return serverInfo.ip;
      } else {
         return this.bots.isEmpty() ? "" : this.bots.get(this.bots.size() - 1).getAddress();
      }
   }

   public static void onFrame() {
      instance.tick();
   }

   private void tick() {
      this.ensureLoaded();
      BotCameraRenderer.awaitAll();
      if (!this.ticking && !this.bots.isEmpty() && !BotSessionState.isActive()) {
         this.ticking = true;

         try {
            long l = System.nanoTime();
            int i = this.bots.size();
            int i2 = this.botCursor++ % Math.max(1, i);

            for (int i3 = 0; i3 < i && (i3 <= 0 || System.nanoTime() - l <= 10000000L); i3++) {
               try {
                  this.bots.get((i2 + i3) % i).frame(l);
               } catch (Throwable throwable) {
               }
            }
         } finally {
            this.ticking = false;
         }
      }
   }
}
