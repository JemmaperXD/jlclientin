package jldlc.internal;

import net.minecraft.client.player.LocalPlayer;

public interface HandFxState {
   boolean active();

   float time();

   float fill();

   float glow();

   float rim();

   int[] colors(LocalPlayer arg);
}
