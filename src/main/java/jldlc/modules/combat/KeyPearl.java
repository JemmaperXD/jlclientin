package jldlc.modules.combat;

import jldlc.config.settings.KeybindSetting;
import jldlc.internal.ItemUseTask;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;

public class KeyPearl extends Module {
   private static KeyPearl kwa;
   private final KeybindSetting kwb = this.add(new KeybindSetting("Кнопка броска"));
   private final ItemUseTask kwc = new ItemUseTask(Items.ENDER_PEARL, true);

   public KeyPearl() {
      super("KeyPearl", "Throws an ender pearl on a key", Category.COMBAT);
      kwa = this;
   }

   public static boolean busy() {
      return kwa != null && kwa.kwc.busy();
   }

   @Override
   protected void onEnable() {
      this.kwc.reset(this.mc);
   }

   @Override
   protected void onDisable() {
      this.kwc.reset(this.mc);
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (i == this.kwb.get()) {
         this.kwc.press(arg, i, this.getName(), Localization.s("No pearls", "Нет жемчуга"));
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.kwc.startTick(arg);
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.kwc.endTick(arg);
   }
}
