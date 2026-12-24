package jldlc.internal;

import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public interface LookCallback {
   void lookAt(Minecraft arg, LocalPlayer arg2, Object object, Vec3 arg3);
}
