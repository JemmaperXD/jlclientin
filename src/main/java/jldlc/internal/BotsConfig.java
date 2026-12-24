package jldlc.internal;

import java.util.List;

public final class BotsConfig {
   private final int viewDistance;
   private final List<ServerAccount> bots;

   BotsConfig(int viewDistance, List<ServerAccount> bots) {
      this.viewDistance = viewDistance;
      this.bots = bots;
   }

   public int viewDistance() {
      return this.viewDistance;
   }

   public List<ServerAccount> bots() {
      return this.bots;
   }
}
