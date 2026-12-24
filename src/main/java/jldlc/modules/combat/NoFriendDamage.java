package jldlc.modules.combat;

import jldlc.internal.FriendList;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class NoFriendDamage extends Module {
   private static NoFriendDamage lfv;

   public NoFriendDamage() {
      super("NoFriendDamage", "Your hits never land on friends", Category.COMBAT);
      lfv = this;
   }

   public static boolean blocks(Entity arg) {
      return lfv != null && lfv.isEnabled() && arg instanceof Player && FriendList.isFriend(arg);
   }
}
