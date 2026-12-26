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
   private static final long WORD_SYNC_PAUSE_MIN_GAP_MS = 1000L;
   private final List<LyricLine> slj;
   private final boolean wordTimed;

   private LyricParser(List<LyricLine> list) {
      this.slj = list;
      boolean timed = false;
      for (LyricLine line : list) {
         if (!line.blank() && line.words() != null && line.words().length > 0) {
            timed = true;
            break;
         }
      }
      this.wordTimed = timed;
   }

   public List<LyricLine> lines() {
      return this.slj;
   }

   public boolean isEmpty() {
      return this.slj.isEmpty();
   }

   public boolean hasWordTimings() {
      return this.wordTimed;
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

   public static LyricParser parseWordSyncFile(String source) {
      if (source == null || source.isBlank()) {
         return NONE;
      }

      ArrayList<LyricLine> out = new ArrayList<>();
      boolean inLines = false;
      int linesIndent = -1;
      int currentLineIndent = -1;
      boolean activeWord = false;
      String lineText = null;
      long lineStart = 0L;
      long lineEnd = 0L;
      String wordText = null;
      long wordStart = 0L;
      ArrayList<String> wordTexts = new ArrayList<>();
      ArrayList<Long> wordStarts = new ArrayList<>();

      for (String raw : source.split("\r?\n")) {
         if (raw.isEmpty()) {
            continue;
         }

         int indent = 0;
         while (indent < raw.length() && raw.charAt(indent) == ' ') {
            indent++;
         }
         String trimmed = raw.substring(indent);
         if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            continue;
         }

         if (!inLines) {
            if (indent == 0 && trimmed.startsWith("lines:")) {
               inLines = true;
               linesIndent = indent;
            }
            continue;
         }

         if (indent <= linesIndent && !trimmed.startsWith("-")) {
            break;
         }

         if (trimmed.startsWith("- ")) {
            String content = trimmed.substring(2).trim();
            if (currentLineIndent < 0 || indent <= currentLineIndent) {
               if (activeWord && wordText != null) {
                  wordTexts.add(wordText);
                  wordStarts.add(wordStart);
               }
               if (lineText != null) {
                  addWordSyncLine(out, lineText, lineStart, lineEnd, wordTexts, wordStarts);
               }
               lineText = null;
               lineStart = 0L;
               lineEnd = 0L;
               wordText = null;
               wordStart = 0L;
               wordTexts = new ArrayList<>();
               wordStarts = new ArrayList<>();
               activeWord = false;
               currentLineIndent = indent;
               String value = fieldValue(content, "text");
               if (value != null) {
                  lineText = parseYamlScalar(value);
               }
            } else {
               if (activeWord && wordText != null) {
                  wordTexts.add(wordText);
                  wordStarts.add(wordStart);
               }
               wordText = null;
               wordStart = 0L;
               activeWord = true;
               String value = fieldValue(content, "text");
               if (value != null) {
                  wordText = parseYamlScalar(value);
               }
            }
            continue;
         }

         int colon = trimmed.indexOf(':');
         if (colon < 0) {
            continue;
         }
         String key = trimmed.substring(0, colon).trim();
         String value = trimmed.substring(colon + 1).trim();
         if (activeWord && indent > currentLineIndent) {
            if ("text".equals(key)) {
               wordText = parseYamlScalar(value);
            } else if ("start_ms".equals(key)) {
               wordStart = parseYamlLong(value, 0L);
            }
         } else if ("text".equals(key)) {
            lineText = parseYamlScalar(value);
         } else if ("start_ms".equals(key)) {
            lineStart = parseYamlLong(value, 0L);
         } else if ("end_ms".equals(key)) {
            lineEnd = parseYamlLong(value, 0L);
         }
      }

      if (activeWord && wordText != null) {
         wordTexts.add(wordText);
         wordStarts.add(wordStart);
      }
      if (lineText != null) {
         addWordSyncLine(out, lineText, lineStart, lineEnd, wordTexts, wordStarts);
      }

      if (out.isEmpty()) {
         return NONE;
      }

      out.sort((a, b) -> Long.compare(a.start(), b.start()));
      ArrayList<LyricLine> withPauses = new ArrayList<>(out.size());
      for (int i = 0; i < out.size(); i++) {
         LyricLine line = out.get(i);
         withPauses.add(line);
         if (!line.blank() && i + 1 < out.size()) {
            LyricLine next = out.get(i + 1);
            long gap = next.start() - line.end();
            if (!next.blank() && gap >= WORD_SYNC_PAUSE_MIN_GAP_MS) {
               withPauses.add(new LyricLine(line.end(), next.start(), "", null));
            }
         }
      }
      return new LyricParser(List.copyOf(withPauses));
   }

   private static void addWordSyncLine(
      List<LyricLine> out,
      String rawText,
      long startMs,
      long endMs,
      List<String> wordTexts,
      List<Long> wordStarts
   ) {
      long start = Math.max(0L, startMs);
      long end = Math.max(start + 1L, endMs);
      String text = cleanText(rawText);
      if (text.isEmpty()) {
         out.add(new LyricLine(start, end, "", null));
         return;
      }

      out.add(new LyricLine(start, end, text, alignWordTimings(text, wordTexts, wordStarts)));
   }

   private static long[] alignWordTimings(String text, List<String> wordTexts, List<Long> wordStarts) {
      if (text.isEmpty() || wordTexts.isEmpty() || wordTexts.size() != wordStarts.size()) {
         return null;
      }

      StringBuilder normalized = new StringBuilder();
      ArrayList<Integer> offsets = new ArrayList<>(wordTexts.size());
      boolean pendingSpace = false;
      for (String part : wordTexts) {
         int firstOffset = -1;
         if (part != null) {
            for (int i = 0; i < part.length(); ) {
               int cp = part.codePointAt(i);
               i += Character.charCount(cp);
               boolean whitespace = cp == ' ' || cp == '\u00A0' || Character.isWhitespace(cp);
               if (whitespace) {
                  if (normalized.length() > 0) {
                     pendingSpace = true;
                  }
               } else {
                  if (pendingSpace) {
                     normalized.append(' ');
                     pendingSpace = false;
                  }
                  if (firstOffset < 0) {
                     firstOffset = normalized.length();
                  }
                  normalized.appendCodePoint(cp);
               }
            }
         }
         offsets.add(firstOffset);
      }

      if (!normalized.toString().equals(text)) {
         return null;
      }

      String[] tokens = text.split(" ");
      int[] tokenStarts = new int[tokens.length];
      int position = 0;
      for (int i = 0; i < tokens.length; i++) {
         tokenStarts[i] = position;
         position += tokens[i].length() + 1;
      }

      long[] result = new long[tokens.length];
      Arrays.fill(result, Long.MIN_VALUE);
      int token = 0;
      for (int i = 0; i < offsets.size(); i++) {
         int offset = offsets.get(i);
         if (offset < 0) {
            continue;
         }
         while (token < tokens.length - 1 && offset >= tokenStarts[token + 1]) {
            token++;
         }
         if (offset >= tokenStarts[token] && offset < tokenStarts[token] + tokens[token].length()) {
            if (result[token] == Long.MIN_VALUE) {
               result[token] = wordStarts.get(i);
            }
         }
      }

      for (long value : result) {
         if (value == Long.MIN_VALUE) {
            return null;
         }
      }
      for (int i = 1; i < result.length; i++) {
         result[i] = Math.max(result[i], result[i - 1]);
      }
      return result;
   }

   private static String fieldValue(String content, String field) {
      if (content.startsWith(field + ":")) {
         return content.substring(field.length() + 1).trim();
      }
      return null;
   }

   private static String parseYamlScalar(String raw) {
      String value = raw.trim();
      if (value.length() >= 2 && value.charAt(0) == '\'' && value.charAt(value.length() - 1) == '\'') {
         return value.substring(1, value.length() - 1).replace("''", "'");
      }
      if (value.length() >= 2 && value.charAt(0) == '"' && value.charAt(value.length() - 1) == '"') {
         String inner = value.substring(1, value.length() - 1);
         StringBuilder result = new StringBuilder(inner.length());
         for (int i = 0; i < inner.length(); i++) {
            char ch = inner.charAt(i);
            if (ch == '\\' && i + 1 < inner.length()) {
               char next = inner.charAt(++i);
               switch (next) {
                  case 'n' -> result.append('\n');
                  case 'r' -> result.append('\r');
                  case 't' -> result.append('\t');
                  case '"' -> result.append('"');
                  case '\\' -> result.append('\\');
                  default -> result.append('\\').append(next);
               }
            } else {
               result.append(ch);
            }
         }
         return result.toString();
      }
      return value;
   }

   private static long parseYamlLong(String raw, long fallback) {
      try {
         return Long.parseLong(parseYamlScalar(raw).trim());
      } catch (NumberFormatException numberFormatException) {
         return fallback;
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
