package jldlc.internal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class BotChatLog {
   private static final int MAX_LINES = 200;
   private final ArrayDeque<ChatLogEntry> entries = new ArrayDeque<>();
   private int revisionCounter;

   void server(Component arg, boolean bl) {
      this.append(new ChatLogEntry(arg, bl ? ChatSource.CHAT : ChatSource.SERVER));
   }

   void own(String string) {
      this.append(new ChatLogEntry(Component.literal(string).withStyle(ChatFormatting.WHITE), ChatSource.OWN));
   }

   void system(String string) {
      this.append(new ChatLogEntry(Component.literal(string).withStyle(ChatFormatting.GRAY), ChatSource.SYSTEM));
   }

   private void append(ChatLogEntry arg) {
      this.entries.addLast(arg);

      while (this.entries.size() > 200) {
         this.entries.removeFirst();
      }

      this.revisionCounter++;
   }

   public List<ChatLogEntry> lines() {
      return new ArrayList<>(this.entries);
   }

   ChatLogEntry firstServerAfter(long l, long m) {
      ChatLogEntry ech2 = null;
      Iterator iter = this.entries.descendingIterator();

      while (iter.hasNext()) {
         ChatLogEntry ech3 = (ChatLogEntry)iter.next();
         if (ech3.time < l) {
            break;
         }

         if (ech3.kind == ChatSource.SERVER && ech3.time <= l + m && !ech3.text.getString().isBlank()) {
            ech2 = ech3;
         }
      }

      return ech2;
   }

   public int revision() {
      return this.revisionCounter;
   }

   public int size() {
      return this.entries.size();
   }
}
