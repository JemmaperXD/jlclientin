package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.Screen;

public final class SkinnedSelectionList implements Renderable {
   private final Screen parentScreen;
   private final AbstractSelectionList<?> selectionList;

   public SkinnedSelectionList(Screen screen, AbstractSelectionList<?> list) {
      this.parentScreen = screen;
      this.selectionList = list;
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void render(GuiGraphics arg, int i, int j, float f) {
      if (this.parentScreen.children().contains(this.selectionList)) {
         ArrayList list = new ArrayList();
         List list2 = this.selectionList.children();

         for (int i2 = 0; i2 < list2.size(); i2++) {
            if (list2.get(i2) instanceof ContainerEventHandler parentElement
               && this.selectionList.getRowBottom(i2) >= this.selectionList.getY()
               && this.selectionList.getRowTop(i2) <= this.selectionList.getBottom()) {
               for (GuiEventListener element : parentElement.children()) {
                  if (element instanceof AbstractWidget clickableWidget && VanillaButtonSkin.isSkinnableWidget(clickableWidget)) {
                     list.add(clickableWidget);
                  }
               }
            }
         }

         float[] fs = new float[list.size()];

         for (int i4 = 0; i4 < fs.length; i4++) {
            fs[i4] = ((AbstractWidget)list.get(i4)).getAlpha();
            ((AbstractWidget)list.get(i4)).setAlpha(0.0F);
         }

         boolean flag = false /* VF: Semaphore variable */;

         try {
            flag = true;
            this.selectionList.render(arg, i, j, f);
            flag = false;
         } finally {
            if (flag) {
               for (int i3 = 0; i3 < fs.length; i3++) {
                  ((AbstractWidget)list.get(i3)).setAlpha(fs[i3]);
               }
            }
         }

         for (int i5 = 0; i5 < fs.length; i5++) {
            ((AbstractWidget)list.get(i5)).setAlpha(fs[i5]);
         }

         Draw2D.pushScissor(arg, this.selectionList.getX(), this.selectionList.getY(), this.selectionList.getWidth(), this.selectionList.getHeight());

         try {
            for (int i6 = 0; i6 < fs.length; i6++) {
               AbstractWidget clickableWidget2 = (AbstractWidget)list.get(i6);
               if (clickableWidget2.visible) {
                  VanillaButtonSkin.drawSkin(arg, clickableWidget2, i, j, fs[i6], Math.min(i6, 14) * 0.012F);
               }
            }
         } finally {
            Draw2D.popScissor(arg);
         }
      }
   }

   public Screen screen() {
      return this.parentScreen;
   }

   public AbstractSelectionList<?> list() {
      return this.selectionList;
   }
}
