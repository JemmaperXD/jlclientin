package jldlc.internal;

import java.util.UUID;

public final class PackDownloadTask {
   final UUID id;
   int stage;
   int ticks;

   PackDownloadTask(UUID uUID, int i) {
      this.id = uUID;
      this.ticks = i;
   }
}
