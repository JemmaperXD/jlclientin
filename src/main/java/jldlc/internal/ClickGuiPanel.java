package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import net.minecraft.client.gui.GuiGraphics;

public abstract class ClickGuiPanel {
   ClickGuiPanel() {
   }

   public abstract TextFieldWidget field();

   public abstract boolean gone();

   public abstract boolean closing();

   abstract void close();

   public abstract void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h, float i, float j);

   public abstract boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i);

   public abstract void scrolled(double d);

   public abstract boolean keyPressed(ClickGuiScreen clickGuiScreen, int i, int j);
}
