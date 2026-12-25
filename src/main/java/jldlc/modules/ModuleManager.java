package jldlc.modules;

import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.Setting;
import jldlc.internal.CommandBinding;
import jldlc.internal.GlobalHotkeys;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.AutoEndModule;
import jldlc.internal.AutoWarden;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.modules.combat.AimAssist;
import jldlc.modules.combat.AutoMace;
import jldlc.modules.combat.AutoSwap;
import jldlc.modules.combat.AutoTotem;
import jldlc.modules.combat.KeyPearl;
import jldlc.modules.combat.NeuroRotation;
import jldlc.modules.combat.NoFriendDamage;
import jldlc.modules.combat.TriggerBot;
import jldlc.modules.misc.ChatTweaks;
import jldlc.modules.misc.ClientSounds;
import jldlc.modules.misc.NameProtect;
import jldlc.modules.misc.Optimization;
import jldlc.modules.misc.XRay;
import jldlc.modules.movement.AutoSprint;
import jldlc.modules.movement.DragonFly;
import jldlc.modules.movement.GuiMove;
import jldlc.modules.movement.NoJumpDelay;
import jldlc.modules.player.AuctionHelper;
import jldlc.modules.player.AutoAccept;
import jldlc.modules.player.AutoArmor;
import jldlc.modules.player.AutoCollector;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.AutoSell;
import jldlc.modules.player.AutoTool;
import jldlc.modules.player.Bots;
import jldlc.modules.player.ChestLooter;
import jldlc.modules.player.ChestSorter;
import jldlc.modules.player.ChestStealer;
import jldlc.modules.player.ElytraSwap;
import jldlc.modules.player.FastUse;
import jldlc.modules.player.FreeCam;
import jldlc.modules.player.ItemScroller;
import jldlc.modules.player.ServerHelper;
import jldlc.modules.player.ShulkerPreview;
import jldlc.modules.player.Structures;
import jldlc.modules.render.Animations;
import jldlc.modules.render.Arrows;
import jldlc.modules.render.AspectRatio;
import jldlc.modules.render.BlockESP;
import jldlc.modules.render.BlockOutline;
import jldlc.modules.render.CustomTime;
import jldlc.modules.render.FreeLook;
import jldlc.modules.render.FullBright;
import jldlc.modules.render.HitColor;
import jldlc.modules.render.ItemESP;
import jldlc.modules.render.ItemPhysics;
import jldlc.modules.render.JumpCircles;
import jldlc.modules.render.Lyrics;
import jldlc.modules.render.MobESP;
import jldlc.modules.render.MotionBlur;
import jldlc.modules.render.Nametags;
import jldlc.modules.render.NoRender;
import jldlc.modules.render.PlayerESP;
import jldlc.modules.render.Predictions;
import jldlc.modules.render.ShaderHands;
import jldlc.modules.render.ShaderSky;
import jldlc.modules.render.Shaders;
import jldlc.modules.render.ShowInvisible;
import jldlc.modules.render.SoulESP;
import jldlc.modules.render.SwingAnimations;
import jldlc.modules.render.TargetESP;
import jldlc.modules.render.TransparentFriends;
import jldlc.modules.render.ViewModel;
import jldlc.modules.render.VolumetricFog;
import jldlc.modules.render.WardenHelper;
import jldlc.modules.render.Weather;
import jldlc.modules.render.Zoom;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public class ModuleManager {
   private final List<Module> modules = new ArrayList<>();
   private final Int2BooleanOpenHashMap keyDown = new Int2BooleanOpenHashMap();
   private final IntLinkedOpenHashSet pressedKeys = new IntLinkedOpenHashSet();
   private final IntLinkedOpenHashSet boundKeys = new IntLinkedOpenHashSet();
   private final IntOpenHashSet handledKeys = new IntOpenHashSet();
   private static boolean inStartPhase;
   private final FreeLook freeLook = new FreeLook();

   public ModuleManager() {
      this.register(this.freeLook);
      this.register(new GuiMove());
      this.register(new TriggerBot());
      this.register(new AutoMace());
      this.register(new AimAssist());
      this.register(new NeuroRotation());
      this.register(new AutoSwap());
      this.register(new AutoTotem());
      this.register(new NoFriendDamage());
      this.register(new NoJumpDelay());
      this.register(new AutoSprint());
      this.register(new DragonFly());
      this.register(new NoRender());
      this.register(new Nametags());
      this.register(new ItemESP());
      this.register(new TargetESP());
      this.register(new Predictions());
      this.register(new Arrows());
      this.register(new BlockOutline());
      this.register(new BlockESP());
      this.register(new PlayerESP());
      this.register(new MobESP());
      this.register(new TransparentFriends());
      this.register(new ShowInvisible());
      this.register(new JumpCircles());
      this.register(new Lyrics());
      this.register(new SoulESP());
      this.register(new ViewModel());
      this.register(new SwingAnimations());
      this.register(new ShaderHands());
      this.register(new HitColor());
      this.register(new FullBright());
      this.register(new CustomTime());
      this.register(new ShaderSky());
      this.register(new Weather());
      this.register(new VolumetricFog());
      this.register(new MotionBlur());
      this.register(new Shaders());
      this.register(new ItemPhysics());
      this.register(new Animations());
      this.register(new Zoom());
      this.register(new AspectRatio());
      this.register(new Structures());
      this.register(new FreeCam());
      this.register(new AutoTool());
      this.register(new AutoMine());
      this.register(new XRay());
      this.register(new AncientFarmerModule());
      this.register(new FastUse());
      this.register(new AutoArmor());
      this.register(new ElytraSwap());
      this.register(new ItemScroller());
      this.register(new ShulkerPreview());
      this.register(new ChestSorter());
      this.register(new ChestLooter());
      this.register(new ChestStealer());
      this.register(new AutoAccept());
      this.register(new AutoCollector());
      this.register(new AutoSell());
      this.register(new AuctionHelper());
      this.register(new AutoEndModule());
      AutoWarden nxa2 = new AutoWarden();
      nxa2.registerAsMain();
      this.register(nxa2);
      this.register(new WardenHelper());
      this.register(new Bots());
      this.register(new KeyPearl());
      this.register(new ClientSounds());
      this.register(new ChatTweaks());
      this.register(new NameProtect());
      this.register(new Optimization());
      this.register(new ServerHelper());
   }

   private void register(Module module) {
      this.modules.add(module);
   }

   public List<Module> getModules() {
      return this.modules;
   }

   public List<Module> getByCategory(Category category) {
      ArrayList list = new ArrayList();

      for (Module module : this.modules) {
         if (module.getCategory() == category) {
            list.add(module);
         }
      }

      return list;
   }

   public <T extends Module> T get(Class<T> class_) {
      for (Module module : this.modules) {
         if (class_.isInstance(module)) {
            return (T)class_.cast(module);
         }
      }

      return null;
   }

   public Module getByName(String string) {
      for (Module module : this.modules) {
         if (module.getName().equalsIgnoreCase(string)) {
            return module;
         }
      }

      return null;
   }

   public void onFrame(Minecraft arg) {
      if (this.freeLook.isEnabled()) {
         this.freeLook.onFrame(arg);
      }
   }

   public void onStartTick(Minecraft arg) {
      for (Module module : this.modules) {
         if (module.isEnabled() || module.ticksWhenOff()) {
            module.onStartTick(arg);
         }
      }
   }

   public void onEndTick(Minecraft arg) {
      for (Module module : this.modules) {
         if (module.isEnabled() || module.ticksWhenOff()) {
            module.onEndTick(arg);
         }
      }
   }

   public void onWorldRender(Minecraft arg) {
      for (Module module : this.modules) {
         if (module.isEnabled()) {
            module.onWorldRender(arg);
         }
      }

      for (Module module2 : this.modules) {
         if (module2.isEnabled()) {
            module2.onWorldRenderLate(arg);
         }
      }

      for (Module module3 : this.modules) {
         if (module3.isEnabled()) {
            module3.onWorldRenderFinal(arg);
         }
      }
   }

   public void pollKeys(Minecraft arg) {
      if (arg.getWindow() != null) {
         IntLinkedOpenHashSet intLinkedOpenHashSet = this.boundKeys;
         intLinkedOpenHashSet.clear();

         for (Module module : this.modules) {
            intLinkedOpenHashSet.add(module.getKey());
            if (module.isEnabled()) {
               for (Setting setting : module.getSettings()) {
                  if (setting instanceof KeybindSetting keybindSetting) {
                     intLinkedOpenHashSet.add(keybindSetting.get());
                  }
               }
            }
         }

         for (CommandBinding hzq2 : GlobalHotkeys.ALL) {
            intLinkedOpenHashSet.add(hzq2.key());
         }

         intLinkedOpenHashSet.remove(-1);
         IntListIterator intListIterator = intLinkedOpenHashSet.iterator();

         while (intListIterator.hasNext()) {
            int i = intListIterator.nextInt();
            boolean flag = KeyCodes.isDown(arg, i);
            boolean flag2 = this.keyDown.put(i, flag);
            if (flag && !flag2) {
               this.pressedKeys.add(i);
            }
         }
      }
   }

   public void onKeys(Minecraft arg) {
      this.pollKeys(arg);
      IntListIterator intListIterator = this.pressedKeys.iterator();

      while (intListIterator.hasNext()) {
         int i = intListIterator.nextInt();

         for (Module module : this.modules) {
            if (module.getKey() == i) {
               module.toggle();
            }
         }

         boolean flag = this.handledKeys.contains(i);

         for (Module module2 : this.modules) {
            if (module2.isEnabled() && usesKey(module2, i) && (!flag || !module2.keysAtStart())) {
               module2.onKey(arg, i);
            }
         }

         GlobalHotkeys.run(i);
      }

      this.pressedKeys.clear();
      this.handledKeys.clear();
   }

   public void onStartKeys(Minecraft arg) {
      this.pollKeys(arg);
      if (!this.pressedKeys.isEmpty()) {
         inStartPhase = true;

         try {
            IntListIterator intListIterator = this.pressedKeys.iterator();

            while (intListIterator.hasNext()) {
               int i = intListIterator.nextInt();
               if (!this.handledKeys.contains(i)) {
                  for (Module module : this.modules) {
                     if (module.keysAtStart() && module.isEnabled() && usesKey(module, i)) {
                        this.handledKeys.add(i);
                        module.onKey(arg, i);
                     }
                  }
               }
            }
         } finally {
            inStartPhase = false;
         }
      }
   }

   public static boolean startPhase() {
      return inStartPhase;
   }

   private static boolean usesKey(Module module, int i) {
      for (Setting setting : module.getSettings()) {
         if (setting instanceof KeybindSetting keybindSetting && keybindSetting.get() == i) {
            return true;
         }
      }

      return false;
   }

   public void dropKeys() {
      this.pressedKeys.clear();
      this.handledKeys.clear();
   }

   static {
      Localization.get();
   }
}
