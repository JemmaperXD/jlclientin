package jldlc.internal;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public final class AnarchySlotRegistry {
   public static final int LIMIT = 3;
   public static final Object MAIN = new Object();
   private static final long presenceTimeout = 60000L;
   private static final long queueTimeout = 10000L;
   private static final Map<Object, AnarchyPresence> presence = new IdentityHashMap<>();
   private static final List<PendingAnarchyEntry> waiting = new ArrayList<>();

   private AnarchySlotRegistry() {
   }

   public static String key(String string) {
      if (string == null) {
         return "";
      } else {
         String text = string.replaceAll("[^0-9]", "");
         return text.isEmpty() ? string.trim().toLowerCase(Locale.ROOT) : text;
      }
   }

   public static synchronized boolean enter(Object object, String string) {
      long l = System.currentTimeMillis();
      pruneStale(l);
      String text = key(string);
      if (object != null && !text.isEmpty()) {
         AnarchyPresence piv2 = presence.get(object);
         if (piv2 != null && piv2.piw.equals(text)) {
            presence.put(object, new AnarchyPresence(text, l));
            removeFromQueue(object);
            return true;
         } else {
            PendingAnarchyEntry pja2 = findWaiting(object);
            if (pja2 == null || !pja2.anarchy.equals(text)) {
               removeFromQueue(object);
               pja2 = new PendingAnarchyEntry(object, text, l);
               waiting.add(pja2);
            }

            pja2.seen = l;
            if (count(text, object) >= 3) {
               return false;
            } else {
               for (PendingAnarchyEntry pja3 : waiting) {
                  if (pja3.anarchy.equals(text)) {
                     if (pja3.owner != object) {
                        return false;
                     }
                     break;
                  }
               }

               removeFromQueue(object);
               presence.put(object, new AnarchyPresence(text, l));
               return true;
            }
         }
      } else {
         return true;
      }
   }

   public static synchronized boolean hasRoom(String string, Object object) {
      pruneStale(System.currentTimeMillis());
      String text = key(string);
      AnarchyPresence piv2 = presence.get(object);
      if (!text.isEmpty() && (piv2 == null || !piv2.piw.equals(text))) {
         if (count(text, object) >= 3) {
            return false;
         } else {
            for (PendingAnarchyEntry pja2 : waiting) {
               if (pja2.anarchy.equals(text)) {
                  return pja2.owner == object;
               }
            }

            return true;
         }
      } else {
         return true;
      }
   }

   public static synchronized int position(Object object) {
      PendingAnarchyEntry pja2 = findWaiting(object);
      if (pja2 == null) {
         return 0;
      } else {
         int i = 0;

         for (PendingAnarchyEntry pja3 : waiting) {
            if (pja3.anarchy.equals(pja2.anarchy)) {
               i++;
               if (pja3 == pja2) {
                  return i;
               }
            }
         }

         return 0;
      }
   }

   public static synchronized int count(String string, Object object) {
      String text = key(string);
      int i = 0;

      for (Entry entry : presence.entrySet()) {
         if (entry.getKey() != object && ((AnarchyPresence)entry.getValue()).piw.equals(text)) {
            i++;
         }
      }

      return i;
   }

   public static synchronized void at(Object object, String string) {
      String text = key(string);
      if (object != null && !text.isEmpty()) {
         removeFromQueue(object);
         presence.put(object, new AnarchyPresence(text, System.currentTimeMillis()));
      }
   }

   public static synchronized String where(Object object) {
      AnarchyPresence piv2 = presence.get(object);
      return piv2 == null ? "" : piv2.piw;
   }

   public static synchronized void keep(Object object) {
      AnarchyPresence piv2 = presence.get(object);
      if (piv2 != null) {
         presence.put(object, new AnarchyPresence(piv2.piw, System.currentTimeMillis()));
      }
   }

   public static synchronized void cancel(Object object) {
      removeFromQueue(object);
   }

   public static synchronized void leave(Object object) {
      removeFromQueue(object);
      presence.remove(object);
   }

   private static PendingAnarchyEntry findWaiting(Object object) {
      for (PendingAnarchyEntry pja2 : waiting) {
         if (pja2.owner == object) {
            return pja2;
         }
      }

      return null;
   }

   private static void removeFromQueue(Object object) {
      waiting.removeIf(arg -> arg.owner == object);
   }

   private static void pruneStale(long l) {
      presence.values().removeIf(arg -> l - arg.pix > 60000L);
      Iterator iter = waiting.iterator();

      while (iter.hasNext()) {
         if (l - ((PendingAnarchyEntry)iter.next()).seen > 10000L) {
            iter.remove();
         }
      }
   }
}
