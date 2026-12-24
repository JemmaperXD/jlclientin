package jldlc.internal;

public final class StudioModelSlot {
   Object model;
   String key;
   boolean loading;
   long retryAt;
   String issue = "";
   CloudSaveState cloud = CloudSaveState.NONE;

   public StudioModelSlot() {
   }
}
