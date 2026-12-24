package jldlc.config.settings;

import jldlc.internal.ActionButton;
import java.util.List;

public class ActionButtonsSetting extends Setting {
   private final List<ActionButton> vkx;

   public ActionButtonsSetting(String string, ActionButton... args) {
      super(string);
      this.vkx = List.of(args);
   }

   public List<ActionButton> buttons() {
      return this.vkx;
   }
}
