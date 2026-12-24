package jldlc.internal;

import java.util.List;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.client.searchtree.SearchTree;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.core.HolderLookup.Provider;

public final class NoopSearchTrees extends SessionSearchTrees {
   NoopSearchTrees() {
   }

   public void rebuildAfterLanguageChange() {
   }

   public void updateRecipes(ClientRecipeBook arg, Level arg2) {
   }

   public SearchTree<RecipeCollection> recipes() {
      return SearchTree.empty();
   }

   public void updateCreativeTags(List<ItemStack> list) {
   }

   public SearchTree<ItemStack> creativeTagSearch() {
      return SearchTree.empty();
   }

   public void updateCreativeTooltips(Provider arg, List<ItemStack> list) {
   }

   public SearchTree<ItemStack> creativeNameSearch() {
      return SearchTree.empty();
   }
}
