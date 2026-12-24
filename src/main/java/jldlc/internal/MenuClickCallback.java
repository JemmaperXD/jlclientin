package jldlc.internal;

import net.minecraft.world.inventory.ClickType;

@FunctionalInterface
public interface MenuClickCallback {
   void click(int i, int j, ClickType arg);
}
