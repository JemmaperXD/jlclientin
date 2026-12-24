package jldlc.internal;

import net.minecraft.client.KeyMapping;

public interface BotDriver {
   void look(float f, float g);

   double mouseStep();

   boolean heldByHuman(KeyMapping arg);

   String getName();

   default void report(String string, boolean bl) {
   }

   default int pendingPackets() {
      return 0;
   }

   default void halted() {
   }
}
