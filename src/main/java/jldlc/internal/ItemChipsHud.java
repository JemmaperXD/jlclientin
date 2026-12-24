package jldlc.internal;

import jldlc.modules.player.ServerHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

public final class ItemChipsHud extends HudElement {
   private static final float CHIP_HEIGHT = 14.0F;
   private static final float jde = 5.0F;
   private static final float jdf = 9.0F;
   private static final float jdg = 5.0F;
   private static final float MIN_WIDTH = 40.0F;
   private List<ServerItemRow> entries = new ArrayList<>();
   private final Map<String, ServerItemRow> byId = new HashMap<>();
   private final SmoothDamp widthDamp = new SmoothDamp(13.0F, 40.0F);
   private boolean hasAny;
   private boolean sampleMode;
   private long lastRefresh;
   private boolean lastCompact;
   private boolean lastEnabled;

   ItemChipsHud() {
      super("items", "Items", true, 1, 2, 0.0F, 72.0F);
   }

   private static List<BoundItemEntry> collectItems(boolean bl) {
      ArrayList list = new ArrayList();
      ServerHelper serverHelper = ServerHelper.get();
      if (serverHelper != null && serverHelper.isEnabled()) {
         list.addAll(serverHelper.entries(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)));
      }

      if (list.isEmpty() && bl) {
         list.add(previewEntry("aura", new ItemStack(Items.PHANTOM_MEMBRANE, 15), 90));
         list.add(previewEntry("dust", new ItemStack(Items.SUGAR, 20), 89));
         list.add(previewEntry("trap", new ItemStack(Items.NETHERITE_SCRAP, 15), 86));
         list.add(previewEntry("plast", new ItemStack(Items.DRIED_KELP, 18), 66));
         list.add(previewEntry("holywater", new ItemStack(Items.SPLASH_POTION, 2), KeyCodes.combo(50, 2)));
      }

      return list;
   }

   private static BoundItemEntry previewEntry(String string, ItemStack arg, int i) {
      return new BoundItemEntry("preview:" + string, string, arg, arg.getCount(), i, 0.0F, 0L, false);
   }

   @Override
   void update(float f, boolean bl) {
      long l = System.nanoTime();
      boolean flag = this.enabled.get();
      if (l - this.lastRefresh >= 50000000L || bl != this.lastCompact || flag != this.lastEnabled) {
         this.lastRefresh = l;
         this.lastCompact = bl;
         this.lastEnabled = flag;
         this.refresh(flag, bl);
      }

      float f2 = 0.0F;

      for (ServerItemRow jcz2 : this.entries) {
         float f3 = EasingFunctions.outCubic(jcz2.appear.step(jcz2.alive, f));
         jcz2.owned.step(jcz2.item.count() > 0, f);
         jcz2.busy.step(jcz2.item.active(), f);
         f2 += (entryWidth(jcz2.item) + 5.0F) * f3;
      }

      this.entries.removeIf(arg -> !arg.alive && arg.appear.get() <= 0.01F);
      this.widthDamp.set(Math.max(40.0F, f2 - 5.0F));
   }

   private void refresh(boolean bl, boolean bl2) {
      List list = bl ? collectItems(false) : List.of();
      this.sampleMode = false;
      if (list.isEmpty() && bl2 && bl) {
         list = collectItems(true);
         this.sampleMode = !list.isEmpty();
      }

      this.byId.clear();

      for (ServerItemRow jcz2 : this.entries) {
         this.byId.put(jcz2.id, jcz2);
      }

      ArrayList list2 = new ArrayList();

      for (BoundItemEntry oxi2 : (Iterable<BoundItemEntry>)(list)) {
         ServerItemRow jcz3 = this.byId.remove(oxi2.id());
         if (jcz3 == null) {
            jcz3 = new ServerItemRow(oxi2.id());
            jcz3.owned.set(oxi2.count() > 0 ? 1.0F : 0.0F);
         }

         jcz3.item = oxi2;
         jcz3.alive = true;
         list2.add(jcz3);
      }

      for (int i = 0; i < this.entries.size(); i++) {
         ServerItemRow jcz4 = this.entries.get(i);
         if (this.byId.containsKey(jcz4.id)) {
            jcz4.alive = false;
            list2.add(Math.min(i, list2.size()), jcz4);
         }
      }

      this.entries = list2;
      this.hasAny = !list.isEmpty();
   }

   @Override
   boolean hasContent(boolean bl) {
      return this.hasAny;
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
      return 14.0F;
   }

   private static String countLabel(BoundItemEntry arg) {
      return "x" + arg.count();
   }

   private static float entryWidth(BoundItemEntry arg) {
      return 17.5F + HudManager.TEXT.width(countLabel(arg)) + 6.0F + HudManager.TEXT.width(UiKit.keyName(arg.key())) + 5.0F;
   }

   @Override
   void draw(GuiGraphics arg, float f, boolean bl) {
      long l = System.currentTimeMillis();
      float f2 = 0.0F;

      for (ServerItemRow jcz2 : this.entries) {
         f2 += (entryWidth(jcz2.item) + 5.0F) * EasingFunctions.outCubic(jcz2.appear.get());
      }

      float f6 = (this.width() - Math.max(0.0F, f2 - 5.0F)) * 0.5F;

      for (ServerItemRow jcz3 : this.entries) {
         float f3 = EasingFunctions.outCubic(jcz3.appear.get());
         float f4 = entryWidth(jcz3.item);
         if (f3 > 0.02F) {
            Draw2D.pushAlpha(Math.min(1.0F, f3 * 1.2F) * (0.45F + 0.55F * jcz3.owned.get()));
            arg.pose().pushMatrix();
            float f5 = 0.8F + 0.2F * f3;
            arg.pose().translate(f6 + f4 * f3 * 0.5F, 7.0F);
            arg.pose().scale(f5, f5);
            arg.pose().translate(-f4 * 0.5F, -7.0F);

            try {
               this.drawEntry(arg, jcz3, f4, f3, l);
            } finally {
               arg.pose().popMatrix();
               Draw2D.popAlpha();
            }
         }

         f6 += (f4 + 5.0F) * f3;
      }
   }

   private void drawEntry(GuiGraphics arg, ServerItemRow arg2, float f, float g, long l) {
      BoundItemEntry oxi2 = arg2.item;
      float f2 = ThemeManager.r(4.0F);
      float f3 = Math.max(arg2.busy.get(), 1.0F - EasingFunctions.outCubic(Math.min(1.0F, (float)(l - oxi2.usedAt()) / 700.0F)));
      if (f3 > 0.01F) {
         Draw2D.shadow(arg, 0.0F, 0.0F, f, 14.0F, f2, 6.0F, ThemeManager.accent((int)(110.0F * f3)));
      }

      HudManager.chip(arg, 0.0F, 0.0F, f, 14.0F, f2);
      if (f3 > 0.01F) {
         Draw2D.round(arg, 0.0F, 0.0F, f, 14.0F, f2, ThemeManager.accent((int)(45.0F * f3)));
         Draw2D.outline(arg, 0.0F, 0.0F, f, 14.0F, f2, 1.0F, ThemeManager.accent((int)(190.0F * f3)));
      }

      float f4 = 7.0F;
      float f5 = 0.5625F * g;
      arg.pose().pushMatrix();
      arg.pose().translate(9.5F, f4);
      arg.pose().scale(f5, f5);
      arg.renderItem(oxi2.icon(), -8, -8);
      arg.pose().popMatrix();
      float f6 = cooldownFraction(oxi2);
      float f7 = 17.5F;
      String text2 = countLabel(oxi2);
      int i = oxi2.count() > 0 ? Colors.lerp(ThemeManager.text, ThemeManager.textDim, f6 > 0.001F ? 0.6F : 0.0F) : -1096636;
      f7 = HudManager.TEXT.draw(arg, text2, f7, HudManager.TEXT.centerTop(f4), i);
      HudManager.TEXT.draw(arg, UiKit.keyName(oxi2.key()), f7 + 6.0F, HudManager.TEXT.centerTop(f4), Colors.lerp(ThemeManager.textDim, ThemeManager.text, 0.55F + 0.45F * f3));
      if (f6 > 0.001F) {
         float f8 = f - f2 * 2.0F;
         Draw2D.round(arg, f2, 11.8F, f8, 1.2F, 0.6F, Colors.withAlpha(16777215, 30));
         Draw2D.gradientH(arg, f2, 11.8F, Math.max(1.2F, f8 * f6), 1.2F, 0.6F, ThemeManager.accent(), ThemeManager.accent2());
      }
   }

   private static float cooldownFraction(BoundItemEntry arg) {
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      return player != null && arg.count() > 0 && !arg.id().startsWith("preview:")
         ? player.getCooldowns().getCooldownPercent(arg.icon(), client.getDeltaTracker().getGameTimeDeltaPartialTick(true))
         : arg.cooldown();
   }
}
