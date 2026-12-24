package jldlc.internal;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class WalkStyleStats {
   public float speed;
   public float sprintShare;
   public float jumpsPerMin;
   public float turnMedian;
   public float turnP99;
   public float pitchMean;
   public float lateralMean;
   public float strafeShare;
   public float seconds;
   public float meters;
   public int routes;

   void write(DataOutputStream dataOutputStream) throws IOException {
      dataOutputStream.writeFloat(this.speed);
      dataOutputStream.writeFloat(this.sprintShare);
      dataOutputStream.writeFloat(this.jumpsPerMin);
      dataOutputStream.writeFloat(this.turnMedian);
      dataOutputStream.writeFloat(this.turnP99);
      dataOutputStream.writeFloat(this.pitchMean);
      dataOutputStream.writeFloat(this.lateralMean);
      dataOutputStream.writeFloat(this.strafeShare);
      dataOutputStream.writeFloat(this.seconds);
      dataOutputStream.writeFloat(this.meters);
      dataOutputStream.writeInt(this.routes);
   }

   static WalkStyleStats read(DataInputStream dataInputStream) throws IOException {
      WalkStyleStats txp2 = new WalkStyleStats();
      txp2.speed = dataInputStream.readFloat();
      txp2.sprintShare = dataInputStream.readFloat();
      txp2.jumpsPerMin = dataInputStream.readFloat();
      txp2.turnMedian = dataInputStream.readFloat();
      txp2.turnP99 = dataInputStream.readFloat();
      txp2.pitchMean = dataInputStream.readFloat();
      txp2.lateralMean = dataInputStream.readFloat();
      txp2.strafeShare = dataInputStream.readFloat();
      txp2.seconds = dataInputStream.readFloat();
      txp2.meters = dataInputStream.readFloat();
      txp2.routes = dataInputStream.readInt();
      return txp2;
   }
}
