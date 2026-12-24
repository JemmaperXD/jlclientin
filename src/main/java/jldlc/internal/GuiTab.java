package jldlc.internal;

import jldlc.modules.Category;

public final class GuiTab {
   public final String tabTitle;
   public final Icons tabIcon;
   public final Category tabCategory;
   public final ClickGuiPage tabPage;

   public GuiTab(String title, Icons icon, Category category, ClickGuiPage page) {
      this.tabTitle = title;
      this.tabIcon = icon;
      this.tabCategory = category;
      this.tabPage = page;
   }

   public String title() {
      return this.tabTitle;
   }

   public Icons icon() {
      return this.tabIcon;
   }

   public Category category() {
      return this.tabCategory;
   }

   public ClickGuiPage page() {
      return this.tabPage;
   }
}
