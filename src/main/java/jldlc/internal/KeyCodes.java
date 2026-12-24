package jldlc.internal;

import java.util.function.IntPredicate;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import org.lwjgl.glfw.GLFW;

public final class KeyCodes {
   private static final int mouseCodeBase = -100;
   private static final int mouseButtonCount = 8;
   private static final int modifierShift = 16;
   private static final int modifierMask = 7;
   public static volatile IntPredicate simulated;

   private KeyCodes() {
   }

   public static int mouse(int i) {
      return -100 - i;
   }

   public static boolean isMouse(int i) {
      return i <= -100 && i > -108;
   }

   public static int mouseButton(int i) {
      return -100 - i;
   }

   public static int combo(int i, int j) {
      j &= 7;
      return i > 0 && j != 0 && !isModifier(i) ? i | j << 16 : i;
   }

   public static int baseKey(int i) {
      return i > 0 ? i & 65535 : i;
   }

   public static int mods(int i) {
      return i > 0 ? i >>> 16 & 7 : 0;
   }

   public static boolean isModifier(int i) {
      return i == 340 || i == 344 || i == 341 || i == 345 || i == 342 || i == 346;
   }

   public static boolean isDown(Minecraft arg, int i) {
      if (i == -1 || arg.getWindow() == null) {
         return false;
      } else if (isMouse(i)) {
         return GLFW.glfwGetMouseButton(arg.getWindow().handle(), mouseButton(i)) == 1;
      } else {
         int i2 = mods(i);
         if (((i2 & 1) == 0 || eitherKeyDown(arg, 340, 344)) && ((i2 & 2) == 0 || eitherKeyDown(arg, 341, 345)) && ((i2 & 4) == 0 || eitherKeyDown(arg, 342, 346))) {
            int i3 = baseKey(i);
            IntPredicate intPredicate = simulated;
            return intPredicate != null && i3 > 0 && intPredicate.test(i3) ? true : i3 > 0 && InputConstants.isKeyDown(arg.getWindow(), i3);
         } else {
            return false;
         }
      }
   }

   public static int heldMods(Minecraft arg) {
      return arg.getWindow() == null ? 0 : (eitherKeyDown(arg, 340, 344) ? 1 : 0) | (eitherKeyDown(arg, 341, 345) ? 2 : 0) | (eitherKeyDown(arg, 342, 346) ? 4 : 0);
   }

   private static boolean eitherKeyDown(Minecraft arg, int i, int j) {
      return InputConstants.isKeyDown(arg.getWindow(), i) || InputConstants.isKeyDown(arg.getWindow(), j);
   }

   public static boolean isPhysicallyDown(Minecraft arg, KeyMapping arg2) {
      BotClient dtv2 = BotSessionState.current();
      if (dtv2 != null) {
         return dtv2.heldByHuman(arg2);
      } else {
         Key obj = KeyBindingHelper.getBoundKeyOf(arg2);
         if (obj.equals(InputConstants.UNKNOWN)) {
            return false;
         } else {
            IntPredicate intPredicate = simulated;
            if (intPredicate != null && obj.getType() == Type.KEYSYM && intPredicate.test(obj.getValue())) {
               return true;
            } else {
               return obj.getType() == Type.MOUSE
                  ? GLFW.glfwGetMouseButton(arg.getWindow().handle(), obj.getValue()) == 1
                  : InputConstants.isKeyDown(arg.getWindow(), obj.getValue());
            }
         }
      }
   }
}
