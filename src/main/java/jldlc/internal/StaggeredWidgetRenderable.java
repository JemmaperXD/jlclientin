package jldlc.internal;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;

public final class StaggeredWidgetRenderable implements Renderable {
   private final Screen screen;
   private final AbstractWidget widget;
   private final float delay;

   public StaggeredWidgetRenderable(Screen screen, AbstractWidget widget, float delay) {
      this.screen = screen;
      this.widget = widget;
      this.delay = delay;
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      if (this.screen.children().contains(this.widget)) {
         VanillaButtonSkin.renderInvisible(arg, this.widget, i, j, f, this.delay);
      }
   }

   public Screen screen() {
      return this.screen;
   }

   public AbstractWidget widget() {
      return this.widget;
   }

   public float delay() {
      return this.delay;
   }
}
