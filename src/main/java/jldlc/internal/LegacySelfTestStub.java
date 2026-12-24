package jldlc.internal;

import net.minecraft.client.Minecraft;

/**
 * Legacy in-game self-test harness (disabled in this build).
 */
public final class LegacySelfTestStub {
   private LegacySelfTestStub() {
   }

   static boolean tick(Minecraft mc, int step) {
      return false;
   }
}
