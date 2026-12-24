package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LyricParser {
   public static final LyricParser NONE = new LyricParser(List.of());
   private static final Pattern LINE_TIME_PATTERN = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
   private static final Pattern WORD_TIME_PATTERN = Pattern.compile("<(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?>");
   private static final Pattern OFFSET_PATTERN = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\s*]", 2);
   private static final long LAST_LINE_MS = 7000L;
   private final List<LyricLine> slj;

   private LyricParser(List<LyricLine> list) {
      this.slj = list;
   }

   public List<LyricLine> lines() {
      return this.slj;
   }

   public boolean isEmpty() {
      return this.slj.isEmpty();
   }

   public int indexAt(long l) {
      int i = 0;
      int i2 = this.slj.size() - 1;
      int i3 = -1;

      while (i <= i2) {
         int i4 = i + i2 >>> 1;
         if (this.slj.get(i4).start() <= l) {
            i3 = i4;
            i = i4 + 1;
         } else {
            i2 = i4 - 1;
         }
      }

      return i3;
   }

   public static LyricParser parse(String string) {
      if (string != null && !string.isBlank()) {
         long l = 0L;
         Matcher matcher2 = OFFSET_PATTERN.matcher(string);
         if (matcher2.find()) {
            try {
               l = Long.parseLong(matcher2.group(1));
            } catch (NumberFormatException numberFormatException) {
            }
         }

         ArrayList list = new ArrayList();

         final class Raw{
            private final long sks;
            private final String skt;
            private final long[] sku;
            private final boolean skv;

            Raw(long start, String text, long[] words, boolean pauseBefore) {
               this.sks = start;
               this.skt = text;
               this.sku = words;
               this.skv = pauseBefore;
            }

            public long start() {
               return this.sks;
            }

            public String text() {
               return this.skt;
            }

            public long[] words() {
               return this.sku;
            }

            public boolean pauseBefore() {
               return this.skv;
            }
         }

         boolean pauseNext = false;
         for (String text2 : string.split("\r?\n")) {
            Matcher matcher3 = LINE_TIME_PATTERN.matcher(text2);
            ArrayList list2 = new ArrayList();

            int i;
            for (i = 0; matcher3.find() && matcher3.start() == i; i = matcher3.end()) {
               list2.add(parseTimestamp(matcher3) - l);
            }

            if (!list2.isEmpty()) {
               String text3 = text2.substring(i);
               ArrayList list3 = new ArrayList();
               Matcher matcher4 = WORD_TIME_PATTERN.matcher(text3);

               while (matcher4.find()) {
                  list3.add(parseTimestamp(matcher4) - l);
               }

               String text4 = cleanText(WORD_TIME_PATTERN.matcher(text3).replaceAll(" "));
               long[] ls = null;
               if (!list3.isEmpty() && !text4.isEmpty()) {
                  int i2 = text4.split(" ").length;
                  if (list3.size() >= i2) {
                     ls = new long[i2];

                     for (int i3 = 0; i3 < i2; i3++) {
                        ls[i3] = (Long)list3.get(i3);
                     }
                  }
               }

               boolean first = true;
               for (long l3 : (Iterable<Long>)(list2)) {
                  list.add(new Raw(Math.max(0L, l3), text4, ls == null ? null : shiftWords(ls, l3 - (Long)list2.get(0)), first && pauseNext));
                  first = false;
               }

               pauseNext = false;
            } else if (!list.isEmpty() && text2.trim().isEmpty()) {
               pauseNext = true;
            }
         }

         if (list.isEmpty()) {
            return NONE;
         } else {
            ((List<Raw>)list).sort((Raw arg, Raw arg2) -> Long.compare(arg.sks, arg2.sks));
            ArrayList list4 = new ArrayList(list.size());

            for (int i4 = 0; i4 < list.size(); i4++) {
               Raw raw = (Raw)list.get(i4);
               long l2 = i4 + 1 < list.size() ? ((Raw)list.get(i4 + 1)).sks : raw.sks + 7000L;
               list4.add(new LyricLine(raw.sks, Math.max(raw.sks + 1L, l2), raw.skt, raw.sku, raw.skv));
            }

            boolean flag = false;

            for (LyricLine skx2 : (Iterable<LyricLine>)(list4)) {
               flag |= !skx2.blank();
            }

            return flag ? new LyricParser(List.copyOf(list4)) : NONE;
         }
      } else {
         return NONE;
      }
   }

   public static LyricParser parsePlain(String string, long durationMs) {
      if (string == null || string.isBlank()) {
         return NONE;
      }

      ArrayList<String> texts = new ArrayList<>();
      for (String line : string.split("\r?\n")) {
         String text = line.trim();
         if (!text.isEmpty()) {
            texts.add(text);
         }
      }

      if (texts.isEmpty()) {
         return NONE;
      }

      long step = durationMs > 0L ? Math.max(1000L, durationMs / texts.size()) : 4000L;
      ArrayList<LyricLine> lines = new ArrayList<>(texts.size());
      for (int i = 0; i < texts.size(); i++) {
         long start = i * step;
         long end = i + 1 < texts.size() ? (i + 1) * step : start + Math.max(2000L, step);
         lines.add(new LyricLine(start, end, texts.get(i), null));
      }

      return new LyricParser(List.copyOf(lines));
   }

   private static long[] shiftWords(long[] ls, long l) {
      if (l == 0L) {
         return ls;
      } else {
         long[] ls2 = Arrays.copyOf(ls, ls.length);

         for (int i = 0; i < ls2.length; i++) {
            ls2[i] += l;
         }

         return ls2;
      }
   }

   private static long parseTimestamp(Matcher matcher) {
      long l = Long.parseLong(matcher.group(1));
      long l2 = Long.parseLong(matcher.group(2));
      String text = matcher.group(3);
      long l3 = 0L;
      if (text != null) {
         l3 = Long.parseLong(text);

         l3 = switch (text.length()) {
            case 1 -> l3 * 100L;
            case 2 -> l3 * 10L;
            default -> l3;
         };
      }

      return l * 60000L + l2 * 1000L + l3;
   }

   private static String cleanText(String string) {
      String text = string.replace(' ', ' ').replaceAll("\\s+", " ").trim();
      int i = 0;

      while (i < text.length()) {
         int i2 = text.codePointAt(i);
         if (Character.isLetterOrDigit(i2)) {
            return text;
         }

         i += Character.charCount(i2);
      }

      return "";
   }
}
