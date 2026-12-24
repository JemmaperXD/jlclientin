package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.Setting;
import jldlc.modules.Category;
import jldlc.modules.player.BotModule;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;

public class AncientFarmerModule extends BotModule {
   private static AncientFarmerModule instance;

   public AncientFarmerModule() {
      super(
         "AncientFarmer",
         "Farms ancient debris in flight: blows up TNT and digs out what the blast reveals",
         Category.MISC
      );
      if (instance == null) {
         instance = this;
      }
   }

   @Override
   public boolean isMaintenance() {
      return false;
   }

   public static boolean busy() {
      return false;
   }

   public static AncientFarmerModule get() {
      AncientFarmerModule lqq2 = instance;
      if (lqq2 == null) {
         Jldlc client = Jldlc.getInstance();
         lqq2 = client != null && client.getModuleManager() != null ? client.getModuleManager().get(AncientFarmerModule.class) : null;
      }

      return lqq2;
   }

   public int mined() {
      return 0;
   }

   public int blasts() {
      return 0;
   }

   public String lastNote() {
      return null;
   }

   public String status() {
      return "";
   }

   @Override
   public void attachBot(BotDriver arg) {
      super.attachBot(arg);
      if (instance == this) {
         instance = null;
      }
   }

   @Override
   public void setBotRunning(boolean bl) {
      if (!bl) {
         super.setBotRunning(false);
      }
   }

   public Setting[] botSettings() {
      return new Setting[0];
   }

   public void copySettingsFrom(AncientFarmerModule arg) {
   }

   public void onPacket(Packet<?> arg) {
   }

   public static void onMessage(Component arg) {
   }

   public void onChat(Component arg) {
   }
}
