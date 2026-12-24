package jldlc.internal;

import java.io.OutputStream;
import java.io.PrintStream;

public class LogFilterStream extends OutputStream {
   private final PrintStream val$orig;

   private final StringBuilder buffer;

   LogFilterStream(PrintStream printStream) {
      this.val$orig = printStream;
      this.buffer = new StringBuilder(128);
   }

   @Override
   public void write(int i) {
      if (i == 10) {
         String text = this.buffer.toString();
         this.buffer.setLength(0);
         if (!text.startsWith("[jldlc")) {
            this.val$orig.println(text);
         }
      } else if (i != 13) {
         this.buffer.append((char)(i & 0xFF));
      }
   }

   @Override
   public void write(byte[] bs, int i, int j) {
      for (int i2 = 0; i2 < j; i2++) {
         this.write(bs[i + i2]);
      }
   }
}
