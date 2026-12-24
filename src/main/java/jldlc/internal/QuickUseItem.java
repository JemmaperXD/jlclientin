package jldlc.internal;

import jldlc.config.settings.KeybindSetting;
import jldlc.modules.player.ServerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class QuickUseItem {
   public final String id;
   public final String name;
   public final Item item;
   final String match;
   public final String server;
   public final boolean self;
   public boolean thenMace;
   public boolean anyItem;
   public boolean groundOnly;
   public final KeybindSetting key;
   public long usedAt;

   public QuickUseItem(String string, String string2, Item arg, String string3, String string4, boolean bl) {
      this.id = string;
      this.name = string2;
      this.item = arg;
      this.match = string3 == null ? null : ServerHelper.normalizeText(string3);
      this.server = string4;
      this.self = bl;
      this.key = new KeybindSetting(string2);
   }

   public boolean matches(ItemStack arg) {
      return !arg.isEmpty()
         && (arg.is(this.item) || this.anyItem && this.match != null)
         && (this.match == null || ServerHelper.normalizeText(arg.getHoverName().getString()).contains(this.match));
   }

   public boolean potion() {
      return this.match != null && (this.item == Items.SPLASH_POTION || this.item == Items.LINGERING_POTION || this.item == Items.POTION);
   }
}
