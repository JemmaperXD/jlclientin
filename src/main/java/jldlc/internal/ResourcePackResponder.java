package jldlc.internal;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;

public final class ResourcePackResponder {
   private final List<PackDownloadTask> pending = new ArrayList<>();
   private final Random random = new Random();

   ResourcePackResponder() {
   }

   void offer(ClientboundResourcePackPushPacket arg, Connection arg2) {
      String text = arg.url();
      if (text != null && (text.startsWith("http://") || text.startsWith("https://"))) {
         arg2.send(new ServerboundResourcePackPacket(arg.id(), Action.ACCEPTED));
         this.pending.add(new PackDownloadTask(arg.id(), 24 + this.random.nextInt(46)));
      } else {
         arg2.send(new ServerboundResourcePackPacket(arg.id(), Action.INVALID_URL));
      }
   }

   void tick(Connection arg) {
      Iterator iter = this.pending.iterator();

      while (iter.hasNext()) {
         PackDownloadTask ehn2 = (PackDownloadTask)iter.next();
         if (--ehn2.ticks <= 0) {
            if (ehn2.stage == 0) {
               arg.send(new ServerboundResourcePackPacket(ehn2.id, Action.DOWNLOADED));
               ehn2.stage = 1;
               ehn2.ticks = 6 + this.random.nextInt(14);
            } else {
               arg.send(new ServerboundResourcePackPacket(ehn2.id, Action.SUCCESSFULLY_LOADED));
               iter.remove();
            }
         }
      }
   }

   void clear() {
      this.pending.clear();
   }
}
