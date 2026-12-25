package jldlc.modules.misc;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.HudManager;
import jldlc.internal.CappedChatList;
import jldlc.internal.MergingChatList;
import jldlc.internal.Icons;
import jldlc.internal.Localization;
import jldlc.internal.ChatCoordinateLinker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import net.minecraft.network.chat.Style;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.GuiMessage.Line;

public class ChatTweaks extends Module {
   public static ChatTweaks instance;
   private final BoolSetting longHistory = this.add(new BoolSetting("Long history", true));
   private final NumberSetting history = this.add(new NumberSetting("History", 1000.0, 200.0, 5000.0, 100.0));
   public final BoolSetting keepChat = this.add(new BoolSetting("Keep chat", true));
   public final BoolSetting mergeRepeats = this.add(new BoolSetting("Merge repeats", true));
   private final BoolSetting copyOnRightClick = this.add(new BoolSetting("Copy on right click", true));
   private static final int DEFAULT_HISTORY = 100;
   private static Field messagesField;
   public static Field linesField;
   private static Field scrollField;
   private static boolean failed;
   private static ChatComponent patchedChat;
   private static List<GuiMessage> originalMessages;
   private static List<Line> originalLines;
   public static GuiMessage lastMergedMessage;
   public static String lastMergedText;
   public static int lastRepeatCount;

   public ChatTweaks() {
      super(
         "ChatTweaks",
         "Longer chat, merged repeats, copy on click",
         Category.MISC
      );
      instance = this;
      this.history.visibleWhen(this.longHistory::get);

      try {
         ClientPlayConnectionEvents.JOIN.register((Join)(arg, packetSender, arg2) -> arg2.execute(() -> {
            if (active() && instance.keepChat.get() && arg2.gui != null) {
               arg2.gui.getChat().rescaleChat();
            }
         }));
      } catch (Throwable throwable) {
         JLog.out.println("join event unavailable, kept chat shows on the next message: " + throwable);
      }
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   @Override
   public boolean ticksWhenOff() {
      return true;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (!failed && arg.gui != null && arg.gui.getChat() != patchedChat) {
         patchChat(arg.gui.getChat());
      }
   }

   private static void patchChat(ChatComponent arg) {
      try {
         if (messagesField == null) {
            for (Field field : ChatComponent.class.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers())) {
                  if (field.getType() == int.class && scrollField == null) {
                     field.setAccessible(true);
                     scrollField = field;
                  }

                  if (field.getType() == List.class && field.getGenericType() instanceof ParameterizedType parameterizedType && parameterizedType.getActualTypeArguments().length == 1) {
                     Type type = parameterizedType.getActualTypeArguments()[0];
                     if (type == GuiMessage.class) {
                        field.setAccessible(true);
                        messagesField = field;
                     } else if (type == Line.class) {
                        field.setAccessible(true);
                        linesField = field;
                     }
                  }
               }
            }

            if (messagesField == null || linesField == null) {
               throw new IllegalStateException("chat lists not found");
            }
         }

         List list = (List)messagesField.get(arg);
         List list2 = (List)linesField.get(arg);
         if (!(list instanceof MergingChatList)) {
            originalMessages = list;
            messagesField.set(arg, new MergingChatList(list, arg));
         }

         if (!(list2 instanceof CappedChatList)) {
            originalLines = list2;
            linesField.set(arg, new CappedChatList(list2));
         }

         patchedChat = arg;
      } catch (Throwable throwable) {
         failed = true;
         JLog.out.println("chat tweaks unavailable: " + throwable);
      }
   }

   public static int historyLimit() {
      return active() && instance.longHistory.get() ? instance.history.getInt() : 100;
   }

   public static void addLines(List<Line> list, GuiMessage arg) {
      Minecraft client = Minecraft.getInstance();
      double d = (Double)client.options.chatScale().get();
      int i = Mth.floor(ChatComponent.getWidth((Double)client.options.chatWidth().get()) / d);
      List list2 = arg.splitLines(client.font, i);

      for (int i2 = 0; i2 < list2.size(); i2++) {
         list.addFirst(new Line(arg.addedTime(), (FormattedCharSequence)list2.get(i2), arg.tag(), i2 == list2.size() - 1));
      }
   }

   public static String plainText(List<Line> list, int i) {
      StringBuilder stringBuilder = new StringBuilder();

      for (int i2 = i - 1; i2 >= 0; i2--) {
         ((Line)list.get(i2)).content().accept((ix, arg, j) -> {
            stringBuilder.appendCodePoint(j);
            return true;
         });
      }

      return normalize(stringBuilder.toString());
   }

   public static String normalize(String string) {
      return string.replaceAll("§.|\\s+", "");
   }

   public static int entryLineCount(List<Line> list, int i) {
      if (i < list.size() && ((Line)list.get(i)).endOfEntry()) {
         int i2 = 1;

         while (i + i2 < list.size() && !((Line)list.get(i + i2)).endOfEntry()) {
            i2++;
         }

         return i2;
      } else {
         return -1;
      }
   }

   public static void attach(Screen arg) {
      if (arg instanceof ChatScreen) {
         ScreenMouseEvents.allowMouseClick(arg)
            .register(
               (AllowMouseClick)(argx, arg2) -> {
                  if (arg2.button() == 0) {
                     return !ChatCoordinateLinker.click(styleAt(arg2.x(), arg2.y()));
                  } else if (arg2.button() == 1 && active() && instance.copyOnRightClick.get()) {
                     String text = messageAt(arg2.x(), arg2.y());
                     if (text == null) {
                        return true;
                     } else {
                        Minecraft.getInstance().keyboardHandler.setClipboard(text);
                        HudManager.alert(
                           instance.getName(),
                           Localization.s("Copied", "Скопировано"),
                           Icons.CHECK,
                           true
                        );
                        return false;
                     }
                  } else {
                     return true;
                  }
               }
            );
      }
   }

   private static int lineIndexAt(List<Line> list, ChatComponent arg, double d, double e) throws IllegalAccessException {
      Minecraft client = Minecraft.getInstance();
      int i = scrollField.getInt(arg);
      double d2 = (Double)client.options.chatScale().get();
      double d3 = (Double)client.options.chatLineSpacing().get();
      int i2 = (int)(9.0 * (d3 + 1.0));
      int i3 = Mth.floor((client.getWindow().getGuiScaledHeight() - 40) / d2);
      double d4 = d / d2 - 4.0;
      double d5 = e / d2;
      int i4 = Mth.ceil(ChatComponent.getWidth((Double)client.options.chatWidth().get()) / d2);
      if (!(d4 < -4.0) && !(d4 > i4 + 8.0) && !(d5 > i3)) {
         int i5 = (int)Math.floor((i3 - d5) / i2);
         if (i5 >= 0 && i5 < arg.getLinesPerPage()) {
            int i6 = i5 + i;
            return i6 < list.size() ? i6 : -1;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private static Style styleAt(double d, double e) {
      Minecraft client = Minecraft.getInstance();
      if (linesField != null && scrollField != null) {
         try {
            ChatComponent chatHud = client.gui.getChat();
            List list = (List)linesField.get(chatHud);
            int i2 = lineIndexAt(list, chatHud, d, e);
            double d2 = d / (Double)client.options.chatScale().get() - 4.0;
            if (i2 >= 0 && !(d2 < 0.0)) {
               float[] fs = new float[]{0.0F};
               Style[] styles = new Style[]{null};
               ((Line)list.get(i2)).content().accept((i, arg2, j) -> {
                  float var8x = client.font.width(FormattedCharSequence.codepoint(j, arg2));
                  if (d2 < fs[0] + var8x) {
                     styles[0] = arg2;
                     return false;
                  } else {
                     fs[0] += var8x;
                     return true;
                  }
               });
               return styles[0];
            } else {
               return null;
            }
         } catch (Throwable throwable) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static String messageAt(double d, double e) {
      Minecraft client = Minecraft.getInstance();
      ChatComponent chatHud = client.gui.getChat();
      if (linesField != null && scrollField != null) {
         try {
            List list = (List)linesField.get(chatHud);
            int i2 = lineIndexAt(list, chatHud, d, e);
            if (i2 < 0) {
               return null;
            } else {
               int i3 = i2;

               while (i3 > 0 && !((Line)list.get(i3)).endOfEntry()) {
                  i3--;
               }

               int i4 = entryLineCount(list, i3);
               if (i4 <= 0) {
                  return null;
               } else {
                  StringBuilder stringBuilder = new StringBuilder();

                  for (int i5 = i3 + i4 - 1; i5 >= i3; i5--) {
                     ((Line)list.get(i5)).content().accept((i, arg, j) -> {
                        stringBuilder.appendCodePoint(j);
                        return true;
                     });
                  }

                  String text = stringBuilder.toString().trim();
                  return text.isEmpty() ? null : text;
               }
            }
         } catch (Throwable throwable) {
            return null;
         }
      } else {
         return null;
      }
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   public static void restore() {
      try {
         if (patchedChat != null) {
            if (messagesField != null && originalMessages != null) {
               Object current = messagesField.get(patchedChat);
               if (current instanceof MergingChatList) {
                  List copy = new java.util.ArrayList((List)current);
                  originalMessages.clear();
                  originalMessages.addAll(copy);
                  messagesField.set(patchedChat, originalMessages);
               }
            }
            if (linesField != null && originalLines != null) {
               Object current = linesField.get(patchedChat);
               if (current instanceof CappedChatList) {
                  List copy = new java.util.ArrayList((List)current);
                  originalLines.clear();
                  originalLines.addAll(copy);
                  linesField.set(patchedChat, originalLines);
               }
            }
         }
      } catch (Throwable ignored) {
      }
      patchedChat = null;
      originalMessages = null;
      originalLines = null;
      lastMergedMessage = null;
      lastMergedText = null;
   }
}
