package jldlc.internal;

import net.minecraft.network.chat.Component;

public final class TextRun {
   public final String svj;
   public final int svk;
   public final boolean svl;
   public final Component svm;

   TextRun(String text, int color, boolean bold, Component vanilla) {
      this.svj = text;
      this.svk = color;
      this.svl = bold;
      this.svm = vanilla;
   }

   public String text() {
      return this.svj;
   }

   public int color() {
      return this.svk;
   }

   public boolean bold() {
      return this.svl;
   }

   public Component vanilla() {
      return this.svm;
   }
}
