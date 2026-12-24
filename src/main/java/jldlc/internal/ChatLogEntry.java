package jldlc.internal;

import net.minecraft.network.chat.Component;

public final class ChatLogEntry {
   public final Component text;
   public final long time;
   public final ChatSource kind;

   ChatLogEntry(Component arg, ChatSource arg2) {
      this.text = arg;
      this.time = System.currentTimeMillis();
      this.kind = arg2;
   }
}
