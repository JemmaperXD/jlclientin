package jldlc.internal;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix3x2f;

public final class GuiItemRenderCache {
   private static final Map<ItemStack, ItemRenderEntry> stackStates = new IdentityHashMap<>();
   private static final Map<Item, String> itemNames = new IdentityHashMap<>();
   private static long lastPruneFrame;

   private GuiItemRenderCache() {
   }

   public static void draw(GuiGraphics arg, ItemStack arg2, int i, int j) {
      if (!arg2.isEmpty()) {
         Minecraft client = Minecraft.getInstance();
         GuiRenderState guiRenderState = Draw2D.state(arg);
         if (guiRenderState != null && client.level != null && Draw2D.scissor() == null) {
            FrameClock.observe(arg);
            long l = FrameClock.frame();
            long l2 = client.level.getGameTime();
            ItemRenderEntry uoo2 = stackStates.get(arg2);
            if (uoo2 == null) {
               uoo2 = new ItemRenderEntry();
               stackStates.put(arg2, uoo2);
            }

            if (uoo2.tick != l2) {
               uoo2.tick = l2;
               client.getItemModelResolver().updateForTopItem(uoo2.state, arg2, ItemDisplayContext.GUI, client.level, client.player, 0);
            }

            uoo2.frame = l;
            guiRenderState.submitItem(new GuiItemRenderState(nameFor(arg2.getItem()), new Matrix3x2f(arg.pose()), uoo2.state, i, j, null));
            if (l - lastPruneFrame > 120L) {
               lastPruneFrame = l;
               Iterator iter = stackStates.values().iterator();

               while (iter.hasNext()) {
                  if (l - ((ItemRenderEntry)iter.next()).frame > 120L) {
                     iter.remove();
                  }
               }
            }
         } else {
            arg.renderItem(arg2, i, j);
         }
      }
   }

   private static String nameFor(Item arg) {
      return itemNames.computeIfAbsent(arg, argx -> argx.getName().toString());
   }
}
