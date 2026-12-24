package jldlc.modules.misc;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ClientSoundPlayer;
import jldlc.internal.SoundFileStore;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Minecraft;

public class ClientSounds extends Module {
   private static ClientSounds instance;
   private final EnumSetting toggleSoundSetting = this.add(
      new EnumSetting("Toggle", "Celestial", soundModes(false).toArray(String[]::new))
   );
   private final BoolSetting menuSetting = this.add(new BoolSetting("Menu", true));
   private final EnumSetting hitSoundSetting = this.add(new EnumSetting("Hit", "Off", soundModes(true).toArray(String[]::new)));
   private final NumberSetting volumeSetting = this.add(new NumberSetting("Volume", 0.6, 0.0, 1.5, 0.05).percent());
   private long lastToggleSoundTime;
   private long lastScanTime;
   private int storeVersion = SoundFileStore.version();
   private String lastToggleMode;
   private String lastHitMode;

   public ClientSounds() {
      super("ClientSounds", "Sounds for toggles and hits", Category.MISC);
      instance = this;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      boolean flag = arg.screen instanceof ClickGuiScreen;
      long l = System.currentTimeMillis();
      if (flag && l - this.lastScanTime > 1200L) {
         this.lastScanTime = l;
         SoundFileStore.scan();
      }

      if (this.storeVersion != SoundFileStore.version()) {
         this.refreshModes();
      }

      if (this.lastToggleMode != null && !this.toggleSoundSetting.is(this.lastToggleMode) && flag && !this.toggleSoundSetting.is("Off")) {
         ClientSoundPlayer.play(this.toggleSoundSetting.get(), true, (float)this.volumeSetting.get());
      } else if (this.lastHitMode != null && !this.hitSoundSetting.is(this.lastHitMode) && flag && !this.hitSoundSetting.is("Off")) {
         ClientSoundPlayer.play(this.hitSoundSetting.get(), true, (float)this.volumeSetting.get());
      }

      this.lastToggleMode = this.toggleSoundSetting.get();
      this.lastHitMode = this.hitSoundSetting.get();
   }

   private static List<String> soundModes(boolean bl) {
      SoundFileStore.scan();
      ArrayList list = new ArrayList();
      if (bl) {
         list.add("Off");
      }

      list.addAll(ClientSoundPlayer.BUILT_IN);
      list.addAll(SoundFileStore.extras());
      if (!bl) {
         list.add("Off");
      }

      return list;
   }

   private void refreshModes() {
      this.toggleSoundSetting.setModes(soundModes(false));
      this.hitSoundSetting.setModes(soundModes(true));
      this.storeVersion = SoundFileStore.version();
   }

   private static void refreshAndPreview() {
      ClientSounds Sounds = instance;
      SoundFileStore.scan();
      if (Sounds != null) {
         Sounds.refreshModes();
         if (!Sounds.toggleSoundSetting.is("Off")) {
            ClientSoundPlayer.play(Sounds.toggleSoundSetting.get(), true, (float)Sounds.volumeSetting.get());
         }
      }
   }

   private static boolean active() {
      Minecraft client = Minecraft.getInstance();
      return instance != null && instance.isEnabled() && client.player != null;
   }

   public static void toggled(Module module) {
      ClientSounds Sounds = instance;
      if (active() && (module != Sounds || module.isEnabled()) && !Sounds.toggleSoundSetting.is("Off")) {
         long l = System.currentTimeMillis();
         if (l - Sounds.lastToggleSoundTime >= 60L) {
            Sounds.lastToggleSoundTime = l;
            ClientSoundPlayer.play(Sounds.toggleSoundSetting.get(), module.isEnabled(), (float)Sounds.volumeSetting.get());
         }
      }
   }

   public static void menu(boolean bl) {
      ClientSounds Sounds = instance;
      if (active() && Sounds.menuSetting.get() && !Sounds.toggleSoundSetting.is("Off")) {
         ClientSoundPlayer.menu(Sounds.toggleSoundSetting.get(), bl, (float)Sounds.volumeSetting.get());
      }
   }

   public static void hit(Entity arg) {
      ClientSounds Sounds = instance;
      if (active() && !Sounds.hitSoundSetting.is("Off") && arg instanceof LivingEntity) {
         ClientSoundPlayer.play(Sounds.hitSoundSetting.get(), true, (float)Sounds.volumeSetting.get());
      }
   }
}
