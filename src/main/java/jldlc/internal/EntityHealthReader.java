package jldlc.internal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ReadOnlyScoreInfo;

public final class EntityHealthReader {
   public static final int HIDDEN = 1000;

   private EntityHealthReader() {
   }

   public static HealthSnapshot of(LivingEntity arg) {
      float f = Math.max(1.0F, arg.getMaxHealth());
      if (arg instanceof Player player) {
         Integer num = belowName(player);
         if (num != null) {
            if (num >= 1000) {
               return new HealthSnapshot(f, 0.0F, f, true);
            }

            return new HealthSnapshot(Math.max(0, num), 0.0F, f, false);
         }
      }

      float f2 = arg.getHealth();
      boolean flag = arg.isInvisible() || Float.isNaN(f2) || f2 > Math.max(f, 20.0F) * 1.5F;
      return new HealthSnapshot(f2, arg.getAbsorptionAmount(), f, flag);
   }

   public static Integer belowName(Player arg) {
      Minecraft client = Minecraft.getInstance();
      if (client.level == null) {
         return null;
      } else {
         Scoreboard scoreboard = client.level.getScoreboard();
         Objective scoreboardObjective = scoreboard.getDisplayObjective(DisplaySlot.BELOW_NAME);
         if (scoreboardObjective == null) {
            return null;
         } else {
            ReadOnlyScoreInfo readableScoreboardScore = scoreboard.getPlayerScoreInfo(arg, scoreboardObjective);
            return readableScoreboardScore != null ? readableScoreboardScore.value() : null;
         }
      }
   }
}
