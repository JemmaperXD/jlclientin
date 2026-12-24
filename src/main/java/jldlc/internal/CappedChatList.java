package jldlc.internal;

import jldlc.modules.misc.ChatTweaks;
import java.util.ArrayList;
import java.util.Collection;

public class CappedChatList<E> extends ArrayList<E> {
   private boolean capped;

   public CappedChatList(Collection<E> collection) {
      super(collection);
   }

   @Override
   public int size() {
      if (this.capped) {
         this.capped = false;
         return Math.min(super.size(), 100);
      } else {
         return super.size();
      }
   }

   @Override
   public E removeLast() {
      if (super.size() <= ChatTweaks.historyLimit()) {
         this.capped = true;
         return this.get(super.size() - 1);
      } else {
         return super.removeLast();
      }
   }
}
