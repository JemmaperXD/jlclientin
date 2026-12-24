package jldlc.internal;

import jldlc.modules.misc.ChatTweaks;
import java.util.Collection;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.MutableComponent;

public final class MergingChatList extends CappedChatList<GuiMessage> {
   private final ChatComponent chatHud;

   public MergingChatList(Collection<GuiMessage> collection, ChatComponent arg) {
      super(collection);
      this.chatHud = arg;
   }

   @Override
   public void clear() {
      if (!ChatTweaks.active() || !ChatTweaks.instance.keepChat.get()) {
         super.clear();
      }
   }

   public void addFirst(GuiMessage arg) {
      arg = this.rewriteLinks(arg);
      if (!ChatTweaks.active() || !ChatTweaks.instance.mergeRepeats.get() || this.isEmpty() || !this.tryMergeWithFirst(arg)) {
         ChatTweaks.lastMergedMessage = null;
         super.addFirst(arg);
      }
   }

   private boolean tryMergeWithFirst(GuiMessage arg) {
      String text = arg.content().getString();
      GuiMessage chatHudLine = this.getFirst();
      int i;
      if (chatHudLine == ChatTweaks.lastMergedMessage && text.equals(ChatTweaks.lastMergedText)) {
         i = ChatTweaks.lastRepeatCount + 1;
      } else {
         if (!chatHudLine.content().getString().equals(text)) {
            return false;
         }

         i = 2;
      }

      try {
         List list = (List)ChatTweaks.linesField.get(this.chatHud);
         int i2 = ChatTweaks.entryLineCount(list, 0);
         int i3 = ChatTweaks.entryLineCount(list, i2);
         if (i2 > 0 && i3 > 0 && i2 + i3 <= list.size()) {
            for (int i4 = 0; i4 < i2 + i3; i4++) {
               list.removeFirst();
            }

            MutableComponent message = Component.empty()
               .append(arg.content())
               .append(Component.literal(" (x" + i + ")").withStyle(ChatFormatting.GRAY));
            GuiMessage chatHudLine2 = new GuiMessage(arg.addedTime(), message, arg.signature(), arg.tag());
            ChatTweaks.addLines(list, chatHudLine2);
            this.set(0, chatHudLine2);
            ChatTweaks.lastMergedMessage = chatHudLine2;
            ChatTweaks.lastMergedText = text;
            ChatTweaks.lastRepeatCount = i;
            return true;
         } else {
            return false;
         }
      } catch (Throwable throwable) {
         return false;
      }
   }

   private GuiMessage rewriteLinks(GuiMessage arg) {
      Component message = ChatCoordinateLinker.link(arg.content());
      if (message == arg.content()) {
         return arg;
      } else {
         try {
            List list = (List)ChatTweaks.linesField.get(this.chatHud);
            int i = ChatTweaks.entryLineCount(list, 0);
            if (i > 0 && ChatTweaks.plainText(list, i).equals(ChatTweaks.normalize(arg.content().getString()))) {
               for (int i2 = 0; i2 < i; i2++) {
                  list.removeFirst();
               }

               GuiMessage chatHudLine = new GuiMessage(arg.addedTime(), message, arg.signature(), arg.tag());
               ChatTweaks.addLines(list, chatHudLine);
               return chatHudLine;
            } else {
               return arg;
            }
         } catch (Throwable throwable) {
            return arg;
         }
      }
   }
}
