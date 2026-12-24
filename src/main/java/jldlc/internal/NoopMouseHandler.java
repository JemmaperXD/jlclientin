package jldlc.internal;

import net.minecraft.client.MouseHandler;

public final class NoopMouseHandler extends MouseHandler {
   private NoopMouseHandler() {
      super(null);
   }

   public boolean isMouseGrabbed() {
      return true;
   }

   public void grabMouse() {
   }

   public void releaseMouse() {
   }

   public void handleAccumulatedMovement() {
   }
}
