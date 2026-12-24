package jldlc.modules.movement;

import jldlc.config.settings.BoolSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.WheelScreen;
import jldlc.internal.PacketGateManager;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.InputHold;
import jldlc.internal.KeyCodes;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.AllowKeyPress;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;

public class GuiMove extends Module {
   private static final Field recipeBookField = MappedFieldAccess.find(
      AbstractRecipeBookScreen.class,
      "net.minecraft.class_10260",
      "field_54474",
      "Lnet/minecraft/class_507;"
   );
   private static final Field searchBoxField = MappedFieldAccess.find(
      RecipeBookComponent.class,
      "net.minecraft.class_507",
      "field_3089",
      "Lnet/minecraft/class_342;"
   );
   private static GuiMove INSTANCE;
   private final BoolSetting sprintOnCtrlSetting = this.add(new BoolSetting("Sprint on Ctrl", true));
   private final BoolSetting jumpSetting = this.add(new BoolSetting("Jump", true));
   private final BoolSetting inClientMenuSetting = this.add(new BoolSetting("In client menu", true));
   private final BoolSetting antiMultiActionsSetting = this.add(new BoolSetting("Anti MultiActions", true));
   private final InputHold inputHold = new InputHold();
   private boolean active;

   public GuiMove() {
      super("GuiMove", "Move with the inventory or menu open", Category.MOVEMENT);
      INSTANCE = this;
   }

   public static void attach(Screen arg) {
      GuiMove guiMove = INSTANCE;
      if (guiMove != null) {
         if (arg instanceof AbstractContainerScreen) {
            ScreenKeyboardEvents.allowKeyPress(arg)
               .register((AllowKeyPress)(argx, arg2) -> !guiMove.isEnabled() || !guiMove.jumpSetting.get() || !guiMove.mc.options.keyJump.matches(arg2) || isTyping(argx));
         }

         if (guiMove.isEnabled() && guiMove.isMovementScreen(arg) && !guiMove.inputHold.isHeld()) {
            guiMove.holdMovementKeys(guiMove.mc);
            guiMove.active = true;
         }
      }
   }

   @Override
   protected void onDisable() {
      PacketGateManager.setActive(false);
      this.inputHold.release(this.mc);
      if (this.mc.screen != null && this.mc.options != null) {
         releaseKeys(this.mc);
      }

      this.active = false;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      PacketGateManager.setActive(this.antiMultiActionsSetting.get());
      if (this.antiMultiActionsSetting.get()) {
         PacketGateManager.ensure(arg);
         if (PacketGateManager.waiting()) {
            this.inputHold.hold(arg);
            return;
         }
      }

      boolean flag = this.inputHold.isHeld();
      this.inputHold.release(arg);
      Screen screen = arg.screen;
      if (screen == null) {
         if (this.active) {
            restoreKeys(arg);
         }

         this.active = false;
      } else if (this.isMovementScreen(screen)) {
         this.holdMovementKeys(arg);
         this.active = true;
      } else if (this.active || flag) {
         releaseKeys(arg);
         this.active = false;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (this.antiMultiActionsSetting.get() && PacketGateManager.waiting()) {
         PacketGateManager.poke(false);
      }
   }

   private boolean isMovementScreen(Screen arg) {
      if (arg instanceof ClickGuiScreen clickGuiScreen) {
         return this.inClientMenuSetting.get() && !clickGuiScreen.typing();
      } else {
         return arg instanceof WheelScreen ? true : arg instanceof AbstractContainerScreen && !isTyping(arg);
      }
   }

   private static boolean isTyping(Screen arg) {
      for (GuiEventListener element : arg.children()) {
         if (element instanceof EditBox textFieldWidget && textFieldWidget.isFocused() && textFieldWidget.isVisible()) {
            return true;
         }
      }

      if (arg instanceof AbstractRecipeBookScreen && recipeBookField != null && searchBoxField != null) {
         try {
            return recipeBookField.get(arg) instanceof RecipeBookComponent recipeBookWidget && recipeBookWidget.isVisible() && searchBoxField.get(recipeBookWidget) instanceof EditBox textFieldWidget2 && textFieldWidget2.isFocused();
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
         }
      }

      return false;
   }

   private void holdMovementKeys(Minecraft arg) {
      Options options = arg.options;
      applyKey(arg, options.keyUp, true);
      applyKey(arg, options.keyDown, true);
      applyKey(arg, options.keyLeft, true);
      applyKey(arg, options.keyRight, true);
      applyKey(arg, options.keyJump, this.jumpSetting.get());
      if (!(Boolean)options.toggleSprint().get()) {
         applyKey(arg, options.keySprint, this.sprintOnCtrlSetting.get());
      }

      if (!(Boolean)options.toggleCrouch().get()) {
         options.keyShift.setDown(false);
      }

      options.keyUse.setDown(false);
   }

   private static void releaseKeys(Minecraft arg) {
      Options options = arg.options;

      for (KeyMapping keyBinding : new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump, options.keyUse}) {
         keyBinding.setDown(false);
      }

      if (!(Boolean)options.toggleSprint().get()) {
         options.keySprint.setDown(false);
      }

      if (!(Boolean)options.toggleCrouch().get()) {
         options.keyShift.setDown(false);
      }
   }

   private static void restoreKeys(Minecraft arg) {
      Options options = arg.options;

      for (KeyMapping keyBinding : new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump}) {
         applyKey(arg, keyBinding, true);
      }

      if (!(Boolean)options.toggleSprint().get()) {
         applyKey(arg, options.keySprint, true);
      }

      if (!(Boolean)options.toggleCrouch().get()) {
         applyKey(arg, options.keyShift, true);
      }
   }

   private static void applyKey(Minecraft arg, KeyMapping arg2, boolean bl) {
      arg2.setDown(bl && KeyCodes.isPhysicallyDown(arg, arg2));
   }
}
