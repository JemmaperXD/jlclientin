package jldlc.modules.render;

import jldlc.config.settings.NumberSetting;
import jldlc.internal.PacketChannelHook;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Locale;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public class CustomTime extends Module {
   private static final long TICKS_PER_DAY = 24000L;
   private final NumberSetting timeSetting = this.add(new NumberSetting("Time", 12.0, 0.0, 24.0, 0.25).format(CustomTime::formatTime));
   private static volatile boolean active;
   private static volatile long targetDayTime;
   private static volatile long serverDayTime;
   private static volatile boolean serverTickDayTime = true;
   private static volatile long startGameTime;

   public CustomTime() {
      super("CustomTime", "Your own time of day, on your screen", Category.RENDER);
      PacketChannelHook.rewrite(CustomTime::rewriteTimePacket);
   }

   @Override
   protected void onEnable() {
      ClientLevel world = this.mc.level;
      if (world != null) {
         serverDayTime = world.getDayTime();
         serverTickDayTime = true;
         startGameTime = world.getGameTime();
         PacketChannelHook.ensure(this.mc);
      }

      targetDayTime = this.computeTargetDayTime();
      active = true;
      applyTime(this.mc);
   }

   @Override
   protected void onDisable() {
      active = false;
      ClientLevel world = this.mc.level;
      if (world != null) {
         long l = serverTickDayTime ? Math.max(0L, world.getGameTime() - startGameTime) : 0L;
         world.setTimeFromServer(world.getGameTime(), serverDayTime + l, serverTickDayTime);
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      PacketChannelHook.ensure(arg);
      targetDayTime = this.computeTargetDayTime();
      applyTime(arg);
   }

   private static void applyTime(Minecraft arg) {
      ClientLevel world = arg.level;
      if (world != null) {
         long l = mapDayTime(world.getDayTime());
         if (world.getDayTime() != l) {
            world.setTimeFromServer(world.getGameTime(), l, false);
         }
      }
   }

   private static Packet<?> rewriteTimePacket(Packet<?> arg) {
      if (active && arg instanceof ClientboundSetTimePacket worldTimeUpdateS2CPacket) {
         serverDayTime = worldTimeUpdateS2CPacket.dayTime();
         serverTickDayTime = worldTimeUpdateS2CPacket.tickDayTime();
         startGameTime = worldTimeUpdateS2CPacket.gameTime();
         return new ClientboundSetTimePacket(worldTimeUpdateS2CPacket.gameTime(), mapDayTime(worldTimeUpdateS2CPacket.dayTime()), false);
      } else {
         return arg;
      }
   }

   private static long mapDayTime(long l) {
      return Math.floorDiv(l, 24000L) * 24000L + targetDayTime;
   }

   private long computeTargetDayTime() {
      return Math.floorMod(Math.round((this.timeSetting.get() - 6.0) * 1000.0), 24000L);
   }

   private static String formatTime(double d) {
      int i = (int)Math.round(d * 60.0) % 1440;
      return String.format(Locale.ROOT, "%02d:%02d", i / 60, i % 60);
   }
}
