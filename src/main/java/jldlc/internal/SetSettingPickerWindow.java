package jldlc.internal;

import jldlc.config.settings.SetSetting;
import jldlc.gui.screens.ClickGuiScreen;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;

public final class SetSettingPickerWindow extends ClickGuiPanel {
   static final float W = 430.0F;
   static final float H = 318.0F;
   private static final float ibg = 12.0F;
   private static final float ibh = 30.0F;
   private static final float ibi = 22.0F;
   private static final float ibj = 22.0F;
   private static final float ibk = 20.0F;
   private static final float ibl = 3.0F;
   private static final float ibm = 16.0F;
   private static final Map<ItemListKind, List<PickerEntry>> entriesCache = new EnumMap<>(ItemListKind.class);
   final SetSetting setting;
   public final TextFieldWidget search = new TextFieldWidget("Search", Icons.SEARCH, 32, TextFieldWidget.ANY);
   private final float x;
   private final float y;
   private final SmoothDamp openAnim = new SmoothDamp(16.0F);
   private final SmoothDamp scrollAnim = new SmoothDamp(18.0F);
   private final SmoothDamp[] hoverAnims = new SmoothDamp[]{new SmoothDamp(16.0F), new SmoothDamp(16.0F), new SmoothDamp(16.0F), new SmoothDamp(16.0F), new SmoothDamp(16.0F)};
   private final SmoothDamp closeAnim = new SmoothDamp(16.0F);
   private float scroll;
   private boolean selectedOnly;
   private boolean closingFlag;
   private List<PickerEntry> entries = List.of();
   private String hoverLabel;
   private String hoverId;
   private int hoverIndex = -1;
   private final SmoothDamp hoverBump = new SmoothDamp(20.0F);

   public SetSettingPickerWindow(SetSetting setSetting, float f, float g) {
      this.setting = setSetting;
      this.x = (f - 430.0F) * 0.5F;
      this.y = (g - 318.0F) * 0.5F;
      this.search.onChange = string -> this.refresh();
      this.refresh();
   }

   private static List<PickerEntry> entriesFor(ItemListKind arg) {
      if (arg != ItemListKind.LOOT) {
         return entriesCache.computeIfAbsent(arg, argx -> {
            ArrayList<PickerEntry> var1x = new ArrayList<>();
            if (argx == ItemListKind.MOBS) {
               for (EntityType var3x : BuiltInRegistries.ENTITY_TYPE) {
                  SpawnEggItem spawnEggItem = SpawnEggItem.byId(var3x);
                  if (spawnEggItem != null) {
                     var1x.add(makeEntry(BuiltInRegistries.ENTITY_TYPE.getKey(var3x).toString(), new ItemStack(spawnEggItem), var3x.getDescription().getString()));
                  }
               }

               var1x.sort((argxx, arg2) -> argxx.label.compareToIgnoreCase(arg2.label));
            } else if (argx == ItemListKind.BLOCKS) {
               for (Block block : BuiltInRegistries.BLOCK) {
                  if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) {
                     Item item2 = block.asItem();
                     if (block == Blocks.WATER) {
                        item2 = Items.WATER_BUCKET;
                     } else if (block == Blocks.LAVA) {
                        item2 = Items.LAVA_BUCKET;
                     } else if (block == Blocks.NETHER_PORTAL || block == Blocks.END_PORTAL) {
                        item2 = Items.ENDER_EYE;
                     }

                     if (item2 != Items.AIR) {
                        String text = BuiltInRegistries.BLOCK.getKey(block).toString();
                        var1x.add(makeEntry(text, new ItemStack(item2), block.getName().getString()));
                     }
                  }
               }
            } else {
               for (Item item : BuiltInRegistries.ITEM) {
                  if (item != Items.AIR) {
                     ItemStack stack = new ItemStack(item);
                     var1x.add(makeEntry(BuiltInRegistries.ITEM.getKey(item).toString(), stack, stack.getHoverName().getString()));
                  }
               }
            }

            return var1x;
         });
      } else {
         ArrayList list = new ArrayList();

         for (LootEntry ppn2 : LootItemCatalog.entries()) {
            list.add(
               new PickerEntry(
                  ppn2.id,
                  ppn2.icon(),
                  ppn2.shownName(),
                  ppn2.name + " " + ppn2.nameEn + " " + ppn2.id.replace('_', ' ')
               )
            );
         }

         return list;
      }
   }

   private static PickerEntry makeEntry(String string, ItemStack arg, String string2) {
      String text = string.startsWith("minecraft:") ? string.substring(10) : string;
      return new PickerEntry(string, arg, string2, string2 + " " + text + " " + text.replace('_', ' '));
   }

   public static ItemStack iconOf(ItemListKind arg, String string) {
      for (PickerEntry iay2 : entriesFor(arg)) {
         if (iay2.key.equals(string)) {
            return iay2.iconStack;
         }
      }

      return ItemStack.EMPTY;
   }

   private void refresh() {
      ArrayList list = new ArrayList();
      String text2 = this.search.text;

      for (PickerEntry iay2 : entriesFor(this.setting.kind())) {
         if ((!this.selectedOnly || this.setting.contains(iay2.key)) && Localization.matches(iay2.searchText, text2)) {
            list.add(iay2);
         }
      }

      this.entries = list;
      this.scroll = Math.min(this.scroll, this.maxScroll());
   }

   private float contentX() {
      return this.x + 12.0F;
   }

   private float contentY() {
      return this.y + 30.0F + 22.0F + 8.0F;
   }

   private float contentWidth() {
      return 406.0F;
   }

   private float contentHeight() {
      return 318.0F - (this.contentY() - this.y) - 16.0F - 6.0F;
   }

   private boolean isCompact() {
      return this.setting.kind() == ItemListKind.LOOT || this.setting.kind() == ItemListKind.MOBS;
   }

   private int columnCount() {
      return this.isCompact() ? 2 : Math.max(1, (int)((this.contentWidth() + 3.0F) / 25.0F));
   }

   private float cellWidth() {
      return this.isCompact() ? (this.contentWidth() - 3.0F) * 0.5F : 22.0F;
   }

   private float cellHeight() {
      return this.isCompact() ? 20.0F : 22.0F;
   }

   private float columnStep() {
      int i = this.columnCount();
      if (this.isCompact()) {
         return this.cellWidth() + 3.0F;
      } else {
         return i <= 1 ? 25.0F : (this.contentWidth() - 22.0F) / (i - 1);
      }
   }

   private float rowsHeight() {
      int i = (this.entries.size() + this.columnCount() - 1) / this.columnCount();
      return i * (this.cellHeight() + 3.0F);
   }

   private float maxScroll() {
      return Math.max(0.0F, this.rowsHeight() - this.contentHeight());
   }

   boolean contains(float f, float g) {
      return UiKit.inside(f, g, this.x, this.y, 430.0F, 318.0F);
   }

   @Override
   public TextFieldWidget field() {
      return this.search;
   }

   @Override
   public boolean gone() {
      return this.closingFlag && this.openAnim.get() <= 0.01F;
   }

   @Override
   public boolean closing() {
      return this.closingFlag;
   }

   @Override
   void close() {
      this.closingFlag = true;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h, float i, float j) {
      float f2 = EasingFunctions.outCubic(this.openAnim.step(this.closingFlag ? 0.0F : 1.0F, h));
      if (!(f2 <= 0.01F)) {
         boolean flag = !this.closingFlag;
         float f3 = ThemeManager.r(10.0F);
         float f4 = ThemeManager.lightness();
         Draw2D.round(arg, 0.0F, 0.0F, i, j, ThemeManager.r(12.0F), Colors.withAlpha(0, Math.round(110.0F * f2)));
         Draw2D.pushAlpha(f2);
         arg.pose().pushMatrix();
         float f5 = 0.96F + 0.04F * f2;
         arg.pose().translate(this.x + 215.0F, this.y + 159.0F + (1.0F - f2) * 6.0F);
         arg.pose().scale(f5, f5);
         arg.pose().translate(-(this.x + 215.0F), -(this.y + 159.0F));
         Draw2D.shadow(arg, this.x, this.y + 4.0F, 430.0F, 318.0F, f3, 18.0F, ThemeManager.shadow);
         Draw2D.round(arg, this.x, this.y, 430.0F, 318.0F, f3, Colors.withAlpha(ThemeManager.window, 252));
         Draw2D.round(arg, this.x, this.y, 430.0F, 318.0F, f3, ThemeManager.card);
         PanelEffects.sheen(arg, this.x, this.y, 430.0F, 50.0F, f3, 0.8F * (1.0F - 0.7F * f4));
         Draw2D.outline(arg, this.x, this.y, 430.0F, 318.0F, f3, 1.0F, ThemeManager.stroke);
         PanelEffects.rim(arg, this.x, this.y, 430.0F, 318.0F, f3, f4, 1.0F);
         IconRenderer.draw(arg, this.setting.kind() == ItemListKind.BLOCKS ? Icons.LAYERS : Icons.MISC, this.x + 12.0F + 5.0F, this.y + 15.0F + 1.0F, 10.0F, ThemeManager.accent());
         String text2 = Localization.t(this.setting.getName());
         UiKit.CARD_TITLE.draw(arg, text2, this.x + 12.0F + 16.0F, UiKit.CARD_TITLE.centerTop(this.y + 15.0F + 1.0F), ThemeManager.text);
         String text3 = this.setting.size() + Localization.s(" picked", " выбрано");
         UiKit.drawChip(
            arg,
            text3,
            this.x + 12.0F + 16.0F + UiKit.CARD_TITLE.width(text2) + 8.0F + Math.max(16.0F, UiKit.SMALL.width(text3) + 9.0F),
            this.y + 15.0F + 1.0F,
            ThemeManager.textDim,
            ThemeManager.stroke,
            0.0F
         );
         float f6 = 16.0F;
         float f7 = this.x + 430.0F - 12.0F - f6;
         float f8 = this.y + (30.0F - f6) * 0.5F + 1.0F;
         float f9 = this.closeAnim.step(flag && UiKit.inside(f, g, f7, f8, f6, f6), h);
         UiKit.iconButton(arg, Icons.CLOSE, f7, f8, f6, f9, false, 1.0F);
         float f10 = this.y + 30.0F + 2.0F;
         this.search.x = this.x + 12.0F;
         this.search.y = f10 + 3.0F;
         this.search.w = 170.0F;
         this.search.h = 16.0F;
         this.search.render(arg, clickGuiScreen, f, g, h);
         float f11 = this.search.x + this.search.w + 8.0F;
         String[] texts = new String[]{
            Localization.s("All", "Все"), Localization.s("Selected", "Выбранные")
         };
         float f12 = 128.0F;
         float f13 = 16.0F;
         float f14 = f10 + (22.0F - f13) * 0.5F;
         Draw2D.round(arg, f11, f14, f12, f13, ThemeManager.r(5.0F), ThemeManager.field);
         float f15 = f12 * 0.5F;
         float f16 = this.selectedOnly ? f15 : 0.0F;
         Draw2D.round(arg, f11 + f16 + 1.5F, f14 + 1.5F, f15 - 3.0F, f13 - 3.0F, ThemeManager.r(4.0F), ThemeManager.accent(60));

         for (int i2 = 0; i2 < 2; i2++) {
            boolean flag2 = i2 == 1 == this.selectedOnly;
            float f17 = this.hoverAnims[i2].step(flag && UiKit.inside(f, g, f11 + i2 * f15, f14, f15, f13), h);
            UiKit.VALUE
               .drawCentered(
                  arg,
                  texts[i2],
                  f11 + i2 * f15 + f15 * 0.5F,
                  UiKit.VALUE.centerTop(f14 + f13 * 0.5F),
                  flag2 ? ThemeManager.text : Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, f17)
               );
         }

         float f19 = (this.x + 430.0F - 12.0F - (f11 + f12 + 8.0F) - 6.0F) * 0.5F;
         float f20 = f11 + f12 + 8.0F;
         float f21 = f20 + f19 + 6.0F;
         UiKit.secondaryButton(
            arg,
            Localization.s("Clear", "Очистить"),
            Icons.TRASH,
            f20,
            f14,
            f19,
            f13,
            this.hoverAnims[2].step(flag && UiKit.inside(f, g, f20, f14, f19, f13), h),
            0.0F
         );
         UiKit.secondaryButton(
            arg,
            Localization.s("Reset", "Сброс"),
            Icons.RESET,
            f21,
            f14,
            f19,
            f13,
            this.hoverAnims[3].step(flag && UiKit.inside(f, g, f21, f14, f19, f13), h),
            0.0F
         );
         this.drawGrid(arg, f, g, h, flag);
         float f18 = this.y + 318.0F - 8.0F - 5.0F;
         Draw2D.rect(arg, this.x + 12.0F, this.y + 318.0F - 16.0F - 8.0F, 406.0F, 1.0F, ThemeManager.divider);
         if (this.hoverLabel != null) {
            UiKit.LABEL.draw(arg, UiKit.LABEL.ellipsize(this.hoverLabel, 236.5F), this.x + 12.0F, UiKit.LABEL.centerTop(f18), ThemeManager.text);
            UiKit.SMALL.draw(arg, this.hoverId, this.x + 430.0F - 12.0F - UiKit.SMALL.width(this.hoverId), UiKit.SMALL.centerTop(f18), ThemeManager.textMuted);
         } else {
            String text4 = this.entries.isEmpty()
               ? Localization.s("Nothing found", "Ничего не найдено")
               : Localization.s("Click to add or remove  ·  ", "Клик — добавить или убрать  ·  ")
                  + this.entries.size()
                  + Localization.s(" shown", " показано");
            UiKit.SMALL.draw(arg, text4, this.x + 12.0F, UiKit.SMALL.centerTop(f18), ThemeManager.textMuted);
         }

         arg.pose().popMatrix();
         Draw2D.popAlpha();
      }
   }

   private void drawGrid(GuiGraphics arg, float f, float g, float h, boolean bl) {
      float f2 = this.contentX();
      float f3 = this.contentY();
      float f4 = this.contentWidth();
      float f5 = this.contentHeight();
      float f6 = this.scrollAnim.step(Math.max(0.0F, Math.min(this.scroll, this.maxScroll())), h);
      int i = this.columnCount();
      float f7 = this.columnStep();
      this.hoverLabel = null;
      this.hoverId = null;
      int i2 = -1;
      Draw2D.pushScissor(arg, f2 - 2.0F, f3 - 2.0F, f4 + 4.0F, f5 + 4.0F);
      float f8 = this.cellWidth();
      float f9 = this.cellHeight();
      boolean flag = this.isCompact();
      int i3 = Math.max(0, (int)(f6 / (f9 + 3.0F)));
      int i4 = (int)((f6 + f5) / (f9 + 3.0F)) + 1;
      float f10 = ThemeManager.r(5.0F);

      for (int i5 = i3; i5 <= i4; i5++) {
         for (int i6 = 0; i6 < i; i6++) {
            int i7 = i5 * i + i6;
            if (i7 >= this.entries.size()) {
               break;
            }

            PickerEntry iay2 = this.entries.get(i7);
            float f11 = f2 + i6 * f7;
            float f12 = f3 + i5 * (f9 + 3.0F) - f6;
            boolean flag2 = bl && UiKit.inside(f, g, f11, f12, f8, f9) && UiKit.inside(f, g, f2, f3, f4, f5);
            boolean flag3 = this.setting.contains(iay2.key);
            float f13 = 0.0F;
            if (flag2) {
               i2 = i7;
               this.hoverLabel = iay2.label;
               this.hoverId = iay2.key;
               f13 = flag ? 0.0F : this.hoverBump.get();
            }

            int i8 = flag3 ? Colors.lerp(ThemeManager.field, ThemeManager.accent(), 0.28F) : ThemeManager.field;
            Draw2D.round(arg, f11, f12 - f13, f8, f9, f10, flag2 ? Colors.lerp(i8, ThemeManager.fieldHover, 0.6F) : i8);
            if (flag3) {
               Draw2D.outline(arg, f11, f12 - f13, f8, f9, f10, 1.0F, ThemeManager.accent(200));
            }

            arg.pose().pushMatrix();
            arg.pose().translate(f11 + (flag ? 2.0F : 3.0F), f12 + (f9 - 16.0F) * 0.5F - f13);
            arg.renderItem(iay2.iconStack, 0, 0);
            arg.pose().popMatrix();
            if (flag) {
               float f14 = f11 + 21.0F;
               float f15 = f8 - 21.0F - (flag3 ? 14.0F : 4.0F);
               UiKit.LABEL.draw(arg, UiKit.LABEL.ellipsize(iay2.label, f15), f14, UiKit.LABEL.centerTop(f12 + f9 * 0.5F), flag3 ? ThemeManager.text : ThemeManager.textDim);
            }

            if (flag3) {
               float f19 = flag ? f11 + f8 - 7.0F : f11 + 22.0F - 3.5F;
               float f20 = flag ? f12 + f9 * 0.5F : f12 + 3.5F - f13;
               Draw2D.circle(arg, f19, f20, 3.0F, ThemeManager.accent());
               IconRenderer.draw(arg, Icons.CHECK, f19, f20, 4.5F, ThemeManager.onAccent());
            }
         }
      }

      Draw2D.popScissor(arg);
      if (i2 != this.hoverIndex) {
         this.hoverIndex = i2;
         this.hoverBump.set(0.0F);
      }

      this.hoverBump.step(i2 >= 0 ? 1.5F : 0.0F, h);
      float f16 = this.maxScroll();
      if (f16 > 0.0F) {
         float f17 = Math.max(18.0F, f5 * f5 / this.rowsHeight());
         float f18 = f3 + (f5 - f17) * (f6 / f16);
         Draw2D.round(arg, f2 + f4 + 4.0F, f18, 2.5F, f17, 1.25F, Colors.withAlpha(ThemeManager.textMuted, 110));
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (this.closingFlag) {
         return true;
      } else if (!this.contains(f, g)) {
         this.close();
         return true;
      } else {
         float f2 = 16.0F;
         if (i == 0 && UiKit.inside(f, g, this.x + 430.0F - 12.0F - f2, this.y + (30.0F - f2) * 0.5F + 1.0F, f2, f2)) {
            this.close();
            return true;
         } else if (this.search.mouseClicked(clickGuiScreen, f, g, i)) {
            return true;
         } else {
            clickGuiScreen.focus(null);
            float f3 = this.y + 30.0F + 2.0F;
            float f4 = this.search.x + this.search.w + 8.0F;
            float f5 = 128.0F;
            float f6 = f3 + 3.0F;
            if (i == 0 && UiKit.inside(f, g, f4, f6, f5, 16.0F)) {
               this.selectedOnly = f >= f4 + f5 * 0.5F;
               this.scroll = 0.0F;
               this.refresh();
               return true;
            } else {
               float f7 = (this.x + 430.0F - 12.0F - (f4 + f5 + 8.0F) - 6.0F) * 0.5F;
               float f8 = f4 + f5 + 8.0F;
               if (i == 0 && UiKit.inside(f, g, f8, f6, f7, 16.0F)) {
                  this.setting.clear();
                  this.refresh();
                  clickGuiScreen.toast(Localization.s("List cleared", "Список очищен"), Icons.TRASH, false);
                  return true;
               } else if (i == 0 && UiKit.inside(f, g, f8 + f7 + 6.0F, f6, f7, 16.0F)) {
                  this.setting.reset();
                  this.refresh();
                  clickGuiScreen.toast(
                     Localization.s(
                        "Back to the default list",
                        "Вернули список по умолчанию"
                     ),
                     Icons.RESET,
                     false
                  );
                  return true;
               } else if (i == 0 && UiKit.inside(f, g, this.contentX(), this.contentY(), this.contentWidth(), this.contentHeight()) && this.hoverIndex >= 0 && this.hoverIndex < this.entries.size()) {
                  PickerEntry iay2 = this.entries.get(this.hoverIndex);
                  this.setting.toggle(iay2.key);
                  if (this.selectedOnly && !this.setting.contains(iay2.key)) {
                     this.refresh();
                  }

                  return true;
               } else {
                  return true;
               }
            }
         }
      }
   }

   @Override
   public void scrolled(double d) {
      this.scroll = Math.max(0.0F, Math.min(this.maxScroll(), this.scroll - (float)d * (this.cellHeight() + 3.0F) * 2.0F));
   }

   @Override
   public boolean keyPressed(ClickGuiScreen clickGuiScreen, int i, int j) {
      if (i != 256) {
         if (clickGuiScreen.focusedField() == this.search) {
            this.search.keyPressed(clickGuiScreen, i, j);
            return true;
         } else {
            boolean flag = (j & 2) != 0;
            if (flag && i == 70) {
               clickGuiScreen.focus(this.search);
            }

            return true;
         }
      } else {
         if (clickGuiScreen.focusedField() == this.search && !this.search.text.isEmpty()) {
            this.search.setText("");
         } else {
            this.close();
         }

         return true;
      }
   }

   static String idPath(String string) {
      return string.toLowerCase(Locale.ROOT).startsWith("minecraft:") ? string.substring(10) : string;
   }
}
