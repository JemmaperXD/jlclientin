package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

public final class ArmorHud extends HudElement {
   public static final EnumSetting LAYOUT = new EnumSetting(
      "Layout", "Row", "Row", "Column"
   );
   public static final EnumSetting DURABILITY = new EnumSetting(
      "Durability",
      "Percent",
      "Percent",
      "Bar",
      "Both"
   );
   public static final BoolSetting HANDS = new BoolSetting("Hands", false);
   public static final List<Setting> OPTIONS = List.of(LAYOUT, DURABILITY, HANDS);
   private static final float ixv = 5.0F;
   private static final float ixw = 12.0F;
   private static final float ixx = 21.0F;
   private static final float ixy = 1.5F;
   private static final float ixz = 16.0F;
   private static final int iya = -12595334;
   private static final int iyb = -865972;
   private static final int iyc = -1092784;
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
   };
   private final ItemStack[] stacks = new ItemStack[SLOTS.length];
   private final int[] lastDamage = new int[SLOTS.length];
   private final SmoothDamp[] damageFlash = new SmoothDamp[SLOTS.length];
   private final SmoothDamp widthDamp = new SmoothDamp(13.0F, 60.0F);
   private final SmoothDamp heightDamp = new SmoothDamp(13.0F, 30.0F);
   private int slotCount;
   private boolean hasArmor;
   private boolean sampleMode;
   private static ItemStack[] SAMPLE_STACKS;

   ArmorHud() {
      super("armor", "Armor", true, 1, 2, 152.0F, 3.0F);

      for (int i = 0; i < SLOTS.length; i++) {
         this.stacks[i] = ItemStack.EMPTY;
         this.damageFlash[i] = new SmoothDamp(5.0F);
      }
   }

   @Override
   public List<Setting> settings() {
      return OPTIONS;
   }

   @Override
   void update(float f, boolean bl) {
      this.slotCount = HANDS.get() ? 6 : 4;
      LocalPlayer player = Minecraft.getInstance().player;
      boolean flag = false;
      if (player != null) {
         for (int i = 0; i < 4; i++) {
            flag |= !player.getItemBySlot(SLOTS[i]).isEmpty();
         }
      }

      this.sampleMode = !flag && bl;

      for (int i3 = 0; i3 < SLOTS.length; i3++) {
         ItemStack stack = i3 >= this.slotCount
            ? ItemStack.EMPTY
            : (this.sampleMode ? sampleStack(i3) : (player != null ? player.getItemBySlot(SLOTS[i3]) : ItemStack.EMPTY));
         int i2 = stack.isDamageableItem() ? stack.getDamageValue() : 0;
         if (!this.sampleMode && stack.getItem() == this.stacks[i3].getItem() && i2 > this.lastDamage[i3]) {
            this.damageFlash[i3].set(1.0F);
         }

         this.stacks[i3] = stack;
         this.lastDamage[i3] = i2;
         this.damageFlash[i3].step(0.0F, f);
      }

      this.hasArmor = flag || this.sampleMode;
      this.widthDamp.step(isColumn() ? 27.0F + HudManager.VALUE.width("100%") : 10.0F + this.slotCount * 21.0F + (this.slotCount - 1) * 1.5F, f);
      this.heightDamp.step(isColumn() ? 10.0F + this.slotCount * 16.0F - 2.0F : 22.0F + (showPercent() ? (showBar() ? 10.5F : 8.5F) : 4.0F), f);
   }

   private static ItemStack sampleStack(int i) {
      if (SAMPLE_STACKS == null) {
         Item[] items = new Item[]{
            Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.NETHERITE_SWORD, Items.TOTEM_OF_UNDYING
         };
         float[] fs = new float[]{0.06F, 0.31F, 0.64F, 0.9F, 0.15F, 0.0F};
         SAMPLE_STACKS = new ItemStack[items.length];

         for (int i2 = 0; i2 < items.length; i2++) {
            ItemStack stack = new ItemStack(items[i2]);
            if (stack.isDamageableItem()) {
               stack.setDamageValue(Math.round(stack.getMaxDamage() * fs[i2]));
            }

            SAMPLE_STACKS[i2] = stack;
         }
      }

      return SAMPLE_STACKS[i];
   }

   private static boolean isColumn() {
      return LAYOUT.is("Column");
   }

   private static boolean showPercent() {
      return !DURABILITY.is("Bar");
   }

   private static boolean showBar() {
      return !DURABILITY.is("Percent");
   }

   @Override
   boolean hasContent(boolean bl) {
      return this.hasArmor;
   }

   @Override
   boolean canGhost() {
      return true;
   }

   @Override
   boolean isSample() {
      return this.sampleMode;
   }

   @Override
   float width() {
      return this.widthDamp.get();
   }

   @Override
   float height() {
      return this.heightDamp.get();
   }

   @Override
   void draw(GuiGraphics arg, float f, boolean bl) {
      float f2 = this.width();
      float f3 = this.height();
      HudManager.panel(arg, f2, f3, ThemeManager.r(7.0F));
      Draw2D.pushScissor(arg, 0.0F, 0.0F, f2, f3);

      for (int i = 0; i < this.slotCount; i++) {
         if (isColumn()) {
            this.drawColumnEntry(arg, i, 5.0F, 5.0F + i * 16.0F, f2 - 10.0F);
         } else {
            this.drawRowEntry(arg, i, 5.0F + i * 22.5F, 5.0F);
         }
      }

      Draw2D.popScissor(arg);
   }

   private void drawRowEntry(GuiGraphics arg, int i, float f, float g) {
      ItemStack stack = this.stacks[i];
      float f2 = f + 10.5F;
      if (i == 4) {
         Draw2D.rect(arg, f - 0.75F - 0.5F, g + 2.0F, 1.0F, this.height() - 10.0F - 4.0F, Colors.mulAlpha(ThemeManager.textMuted, 0.3F));
      }

      if (stack.isEmpty()) {
         Draw2D.circle(arg, f2, g + 6.0F, 1.3F, Colors.mulAlpha(ThemeManager.textMuted, 0.4F));
      } else {
         drawItemIcon(arg, stack, f2, g + 6.0F);
         float f3 = durability(stack);
         if (showPercent()) {
            String text = durabilityLabel(stack, f3);
            HudManager.SMALL.drawCentered(arg, text, f2, HudManager.SMALL.centerTop(g + 12.0F + 4.4F), this.durabilityColor(i, f3));
         }

         if (showBar() && f3 >= 0.0F) {
            float f5 = 14.0F;
            float f4 = g + 12.0F + (showPercent() ? 8.6F : 2.2F);
            drawBar(arg, f2 - f5 * 0.5F, f4, f5, f3);
         }
      }
   }

   private void drawColumnEntry(GuiGraphics arg, int i, float f, float g, float h) {
      ItemStack stack = this.stacks[i];
      float f2 = g + 6.0F + 0.5F;
      if (stack.isEmpty()) {
         Draw2D.circle(arg, f + 6.0F, f2, 1.3F, Colors.mulAlpha(ThemeManager.textMuted, 0.4F));
      } else {
         drawItemIcon(arg, stack, f + 6.0F, f2);
         float f3 = durability(stack);
         if (showPercent()) {
            HudManager.VALUE.drawRight(arg, durabilityLabel(stack, f3), f + h, HudManager.VALUE.centerTop(f2), this.durabilityColor(i, f3));
         }

         if (showBar() && f3 >= 0.0F) {
            float f4 = f + 12.0F + 4.0F;
            float f5 = showPercent() ? h - (f4 - f) - HudManager.VALUE.width("100%") - 4.0F : h - (f4 - f);
            drawBar(arg, f4, f2 - 0.65F, f5, f3);
         }
      }
   }

   private static void drawItemIcon(GuiGraphics arg, ItemStack arg2, float f, float g) {
      float f2 = 0.75F * Math.min(1.0F, Draw2D.alpha() * 2.5F);
      if (f2 > 0.02F) {
         arg.pose().pushMatrix();
         arg.pose().translate(f, g);
         arg.pose().scale(f2, f2);
         arg.renderItem(arg2, -8, -8);
         arg.pose().popMatrix();
      }
   }

   private static float durability(ItemStack arg) {
      return arg.isDamageableItem() && arg.getMaxDamage() > 0 ? Math.max(0.0F, 1.0F - (float)arg.getDamageValue() / arg.getMaxDamage()) : -1.0F;
   }

   private static String durabilityLabel(ItemStack arg, float f) {
      if (f < 0.0F) {
         return arg.getCount() > 1 ? "x" + arg.getCount() : "";
      } else {
         return Math.round(f * 100.0F) + "%";
      }
   }

   private int durabilityColor(int i, float f) {
      int i2 = ThemeManager.text;
      if (f >= 0.0F && f < 0.5F) {
         i2 = f < 0.2F ? -1092784 : Colors.lerp(ThemeManager.text, -865972, (0.5F - f) / 0.3F);
      }

      if (f >= 0.0F && f < 0.12F) {
         float f2 = 0.5F + 0.5F * (float)Math.cos(System.nanoTime() / 1.0E9 * Math.PI * 3.0);
         i2 = Colors.lerp(-1092784, -1, 0.35F * f2);
      }

      return Colors.lerp(i2, -1, this.damageFlash[i].get());
   }

   private static void drawBar(GuiGraphics arg, float f, float g, float h, float i) {
      float f2 = 1.3F;
      Draw2D.round(arg, f, g, h, f2, f2 * 0.5F, ThemeManager.track);
      Draw2D.round(arg, f, g, Math.max(f2, h * i), f2, f2 * 0.5F, barColor(i));
   }

   private static int barColor(float f) {
      return f > 0.5F ? Colors.lerp(-865972, -12595334, (f - 0.5F) * 2.0F) : Colors.lerp(-1092784, -865972, f * 2.0F);
   }
}
