package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.internal.Colors;
import jldlc.internal.CustomHandRenderer;
import jldlc.internal.HandFxState;
import jldlc.internal.HandFxRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;

public class ShaderHands extends Module implements HandFxState {
   private final ThemeSetting color = this.add(new ThemeSetting("Color", "Aurora"));
   private final BoolSetting itemColor = this.add(new BoolSetting("Item color", false));
   private final NumberSetting fillAmount = this.add(new NumberSetting("Fill", 0.4, 0.0, 1.0, 0.05).percent());
   private final NumberSetting glowAmount = this.add(new NumberSetting("Glow", 0.6, 0.0, 1.0, 0.05).percent());
   private final NumberSetting edgeAmount = this.add(new NumberSetting("Edge", 0.7, 0.0, 1.0, 0.05).percent());
   private final NumberSetting speed = this.add(new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1).unit("x"));
   private float animTime;
   private long lastNanoTime;

   public ShaderHands() {
      super("ShaderHands", "A soft glow around your hands", Category.RENDER);
      HandFxRenderer.register(this);
      this.color.visibleWhen(() -> !this.itemColor.get());
   }

   @Override
   public void onEndTick(Minecraft arg) {
      CustomHandRenderer.ensureInstalled(arg);
   }

   @Override
   public boolean active() {
      return this.isEnabled();
   }

   @Override
   public float time() {
      long l = System.nanoTime();
      if (this.lastNanoTime != 0L) {
         this.animTime = this.animTime + Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F) * (float)this.speed.get();
      }

      this.lastNanoTime = l;
      return this.animTime % 3600.0F;
   }

   @Override
   public float fill() {
      return (float)this.fillAmount.get();
   }

   @Override
   public float glow() {
      return (float)this.glowAmount.get();
   }

   @Override
   public float rim() {
      return (float)this.edgeAmount.get();
   }

   @Override
   public int[] colors(LocalPlayer arg) {
      if (this.itemColor.get()) {
         int i = resolveItemColor(arg.getMainHandItem().isEmpty() ? arg.getOffhandItem() : arg.getMainHandItem());
         if (i != 0) {
            return new int[]{i, Colors.lerp(i, -1, 0.45F)};
         }
      }

      return new int[]{this.color.color() | 0xFF000000, this.color.color2() | 0xFF000000};
   }

   private static int resolveItemColor(ItemStack arg) {
      if (arg.isEmpty()) {
         return 0;
      } else {
         String text = BuiltInRegistries.ITEM.getKey(arg.getItem()).getPath();
         if (text.contains("netherite")) {
            return -7573584;
         } else if (text.contains("diamond")) {
            return -11149328;
         } else if (text.contains("gold")) {
            return -11443;
         } else if (text.contains("iron")) {
            return -2564890;
         } else if (text.contains("emerald")) {
            return -12723068;
         } else if (text.contains("mace") || text.contains("wind")) {
            return -4601601;
         } else if (text.contains("trident")) {
            return -10559288;
         } else {
            return text.contains("totem") ? -8090 : 0;
         }
      }
   }
}
