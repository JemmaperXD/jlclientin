package jldlc.modules.player;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.FriendList;
import jldlc.internal.HudManager;
import jldlc.internal.Icons;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;

public class AutoAccept extends Module {
   private static AutoAccept instance;
   private final EnumSetting fromSetting = this.add(
      new EnumSetting(
         "From", "Friends", "Friends", "Everyone"
      )
   );
   private final StringSetting commandSetting = this.add(new StringSetting("Command", "/tpaccept", 64));
   private final NumberSetting delaySetting = this.add(new NumberSetting("Delay", 0.6, 0.0, 3.0, 0.1).suffix("s"));
   private static final int PATTERN_FLAGS = 322;
   private static final Pattern TPA_WORDS_PATTERN = Pattern.compile("(tpa|tpahere|teleport|телепорт|\\bтп\\b)", 322);
   private static final Pattern REQUEST_WORDS_PATTERN = Pattern.compile(
      "(request|запрос|wants|хочет|просит|asks|asked|to you|к вам|к себе|tpaccept|tpyes|/tpa\\b|принять|accept)",
      322
   );
   private static final Pattern SENT_WORDS_PATTERN = Pattern.compile(
      "(вы отправили|вы запросили|запрос[а-я ]{0,24}отправлен(?! вам)|отправлен игроку|you sent|you have sent|you've sent|request sent|sent (a |your )?(teleport |tpa )?request to|request to \\w+ (was |has been )?sent)",
      322
   );
   private static final Pattern RESOLVED_WORDS_PATTERN = Pattern.compile(
      "\\b(принят|принята|принял|приняли|accepted|denied|отклонен\\w*|отклонил\\w*|expired|истек|истекл[аои]|отменен\\w*|отменил\\w*|cancell?ed|timed out)\\b",
      322
   );
   private static final Pattern USERNAME_PATTERN = Pattern.compile(
      "(?<![A-Za-z0-9_])[A-Za-z0-9_]{3,16}(?![A-Za-z0-9_])"
   );
   private static final Pattern ACCEPT_COMMAND_PATTERN = Pattern.compile(
      "^/?(\\S*(tpaccept|tpyes|tpaaccept|accept)\\S*)\\s+([A-Za-z0-9_]{3,16})",
      2
   );
   private static final Random random = new Random();
   private String requesterName;
   private long acceptAtTime;
   private long lastAcceptTime;

   public AutoAccept() {
      super(
         "AutoAccept", "Accepts teleport requests by itself", Category.PLAYER
      );
      instance = this;
   }

   public static void onMessage(Component arg) {
      AutoAccept autoAccept = instance;
      if (autoAccept != null && autoAccept.isEnabled() && arg != null) {
         autoAccept.onChatMessage(arg);
      }
   }

   private void onChatMessage(Component arg) {
      String text = arg.getString().replace('ё', 'е').replace('Ё', 'Е');
      if (!text.isEmpty() && looksLikeRequest(text)) {
         String text2 = extractRequester(arg, text);
         if (this.fromSetting.is("Friends")) {
            if (text2 == null || !FriendList.isFriend(text2)) {
               return;
            }
         } else if (text2 == null && this.commandSetting.get().contains("{name}")) {
            return;
         }

         this.requesterName = text2 == null ? "" : text2;
         this.acceptAtTime = System.currentTimeMillis() + Math.round(this.delaySetting.get() * 1000.0) + random.nextInt(250);
      }
   }

   static boolean looksLikeRequest(String string) {
      return TPA_WORDS_PATTERN.matcher(string).find() && REQUEST_WORDS_PATTERN.matcher(string).find() && !SENT_WORDS_PATTERN.matcher(string).find() && !RESOLVED_WORDS_PATTERN.matcher(string).find();
   }

   private static String extractRequester(Component arg, String string) {
      Minecraft client = Minecraft.getInstance();
      ClientPacketListener PlayNetwork = client.getConnection();
      if (PlayNetwork != null && client.player != null) {
         String text = client.player.getName().getString();
         String[] texts = new String[1];
         arg.visit(
            (argx, string2) -> {
               String var4x = argx.getClickEvent() instanceof RunCommand var6x
                  ? var6x.command()
                  : (argx.getClickEvent() instanceof SuggestCommand var5x ? var5x.command() : null);
               if (var4x != null) {
                  Matcher var8x = ACCEPT_COMMAND_PATTERN.matcher(var4x.trim());
                  if (var8x.find() && !var8x.group(3).equalsIgnoreCase(text)) {
                     texts[0] = var8x.group(3);
                     return Optional.of(Boolean.TRUE);
                  }
               }

               return Optional.empty();
            },
            Style.EMPTY
         );
         if (texts[0] != null) {
            PlayerInfo playerListEntry2 = PlayNetwork.getPlayerInfoIgnoreCase(texts[0]);
            return playerListEntry2 != null ? playerListEntry2.getProfile().name() : texts[0];
         } else {
            Matcher matcher2 = USERNAME_PATTERN.matcher(string);

            while (matcher2.find()) {
               String text2 = matcher2.group();
               if (!text2.equalsIgnoreCase(text)) {
                  if (FriendList.isFriend(text2)) {
                     return text2;
                  }

                  PlayerInfo playerListEntry = PlayNetwork.getPlayerInfoIgnoreCase(text2);
                  if (playerListEntry != null) {
                     return playerListEntry.getProfile().name();
                  }
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (this.requesterName != null && System.currentTimeMillis() >= this.acceptAtTime) {
         String text = this.requesterName;
         this.requesterName = null;
         if (System.currentTimeMillis() - this.lastAcceptTime >= 1500L && arg.getConnection() != null) {
            String text2 = this.commandSetting.get().trim().replace("{name}", text);
            if (!text2.isEmpty()) {
               this.lastAcceptTime = System.currentTimeMillis();
               if (text2.startsWith("/")) {
                  arg.getConnection().sendCommand(text2.substring(1));
               } else {
                  arg.getConnection().sendChat(text2);
               }

               HudManager.alert(
                  text.isEmpty() ? this.getName() : text,
                  Localization.s("Teleport accepted", "Телепорт принят"),
                  Icons.FRIENDS,
                  true
               );
            }
         }
      }
   }
}
