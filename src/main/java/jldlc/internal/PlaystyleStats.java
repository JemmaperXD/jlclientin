package jldlc.internal;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class PlaystyleStats {
   public float sprintShare;
   public float walkBreakShare;
   public float turnCap;
   public float turnRate;
   public float blocksPerMin;
   public float oresPerMin;
   public float farmPerMin;
   public float activeRate;
   public float activeDia;
   public float workShare;
   public float seconds;
   public int hits;
   public int reactionMs;

   public boolean sprints() {
      return this.sprintShare >= 0.4F;
   }

   public boolean walkMines() {
      return this.walkBreakShare >= 0.25F;
   }

   void write(DataOutputStream dataOutputStream) throws IOException {
      dataOutputStream.writeFloat(this.sprintShare);
      dataOutputStream.writeFloat(this.walkBreakShare);
      dataOutputStream.writeFloat(this.turnCap);
      dataOutputStream.writeFloat(this.turnRate);
      dataOutputStream.writeFloat(this.blocksPerMin);
      dataOutputStream.writeFloat(this.oresPerMin);
      dataOutputStream.writeFloat(this.farmPerMin);
      dataOutputStream.writeFloat(this.activeRate);
      dataOutputStream.writeFloat(this.activeDia);
      dataOutputStream.writeFloat(this.workShare);
      dataOutputStream.writeFloat(this.seconds);
      dataOutputStream.writeInt(this.hits);
      dataOutputStream.writeInt(this.reactionMs);
   }

   static PlaystyleStats read(DataInputStream dataInputStream) throws IOException {
      PlaystyleStats tvq2 = new PlaystyleStats();
      tvq2.sprintShare = dataInputStream.readFloat();
      tvq2.walkBreakShare = dataInputStream.readFloat();
      tvq2.turnCap = dataInputStream.readFloat();
      tvq2.turnRate = dataInputStream.readFloat();
      tvq2.blocksPerMin = dataInputStream.readFloat();
      tvq2.oresPerMin = dataInputStream.readFloat();
      tvq2.farmPerMin = dataInputStream.readFloat();
      tvq2.activeRate = dataInputStream.readFloat();
      tvq2.activeDia = dataInputStream.readFloat();
      tvq2.workShare = dataInputStream.readFloat();
      tvq2.seconds = dataInputStream.readFloat();
      tvq2.hits = dataInputStream.readInt();
      tvq2.reactionMs = dataInputStream.readInt();
      return tvq2;
   }
}
