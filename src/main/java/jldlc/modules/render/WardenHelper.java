package jldlc.modules.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.internal.HudManager;
import jldlc.internal.WardenTimerMark;
import jldlc.internal.BlurLayer;
import jldlc.internal.FrameClock;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Icons;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Display.TextDisplay;

public class WardenHelper extends Module {
   private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2})\\s*:\\s*(\\d{2})");
   private static final Pattern COLOR_CODE_PATTERN = Pattern.compile("(?i)§.|&#[0-9a-f]{6}|<#?[0-9a-f]{6}>");
   private static final Pattern READY_KEYWORDS_PATTERN = Pattern.compile("(?i)(готов|забирай|награда|собирай)");
   private static final FontFace font = FontRegistry.medium(6.5F);
   private static WardenHelper instance;
   private static EntityDataAccessor<?> textDisplayAccessor;
   private static boolean accessorResolved;
   private final BoolSetting hideTimerSetting = this.add(new BoolSetting("Hide timer", true));
   private final BoolSetting blurSetting = this.add(new BoolSetting("Blur", true));
   private final List<WardenTimerMark> timers = new ArrayList<>();
   private final Map<Integer, String[]> cleanedNameCache = new HashMap<>();
   private static final Map<Block, Boolean> chestBlockCache = new IdentityHashMap<>();
   private final boolean allowAlerts;

   public WardenHelper() {
      this(true);
   }

   public WardenHelper(boolean bl) {
      super("WardenHelper", "Timers over the Warden chests", Category.RENDER);
      this.allowAlerts = bl;
      if (bl) {
         instance = this;
      }
   }

   @Override
   protected void onEnable() {
      this.timers.clear();
   }

   @Override
   protected void onDisable() {
      this.timers.clear();
      this.cleanedNameCache.clear();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.tickTimers(true);
   }

   private boolean notInWorld() {
      return this.mc.player == null || this.mc.level == null;
   }

   public void tickTimers(boolean bl) {
      if (!this.notInWorld()) {
         long l = System.currentTimeMillis();
         String text = this.mc.level.dimension().identifier().toString();
         this.timers.removeIf(arg -> {
            if (!arg.dimension.equals(text)) {
               return false;
            } else {
               if (this.mc.player != null) {
                  double d = arg.pos.distanceToSqr(this.mc.player.position());
                  if (d > 40000.0) {
                     return true;
                  }

                  if (d < 2500.0 && !this.hasChestNear(BlockPos.containing(arg.pos.x, arg.pos.y - 1.0, arg.pos.z))) {
                     return true;
                  }
               }

               return arg.isReady && l - arg.lastSeen > 300000L ? true : !arg.isReady && arg.expirationTime + 10000L <= l;
            }
         });

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof ArmorStand || entity instanceof TextDisplay) {
               String text2 = "";
               if (entity instanceof ArmorStand armorStand) {
                  if (armorStand.hasCustomName() && armorStand.getCustomName() != null) {
                     text2 = armorStand.getCustomName().getString();
                  }
               } else {
                  Component message = getTextComponent((TextDisplay)entity);
                  if (message != null) {
                     text2 = message.getString();
                  }
               }

               if (!text2.isEmpty()) {
                  String text3 = this.cleanText(entity.getId(), text2);
                  if (text3 != null) {
                     Matcher matcher2 = TIME_PATTERN.matcher(text3);
                     boolean flag = READY_KEYWORDS_PATTERN.matcher(text3).find();
                     if (matcher2.find() || flag) {
                        if (bl && this.hideTimerSetting.get()) {
                           entity.setInvisible(true);
                           if (entity instanceof ArmorStand armorStand2) {
                              armorStand2.setCustomNameVisible(false);
                           }
                        }

                        double d2 = entity instanceof ArmorStand ? 1.8 : 0.5;
                        Vec3 vec = new Vec3(entity.getX(), entity.getY() + d2, entity.getZ());
                        Vec3 vec2 = new Vec3(Math.floor(vec.x) + 0.5, vec.y, Math.floor(vec.z) + 0.5);
                        if (this.hasChestNear(BlockPos.containing(vec2.x, vec2.y - 1.0, vec2.z))) {
                           WardenTimerMark rzv2 = null;

                           for (WardenTimerMark rzv3 : this.timers) {
                              if (rzv3.dimension.equals(text) && this.horizontalDistSqr(rzv3.pos, vec2) < 1.0) {
                                 rzv2 = rzv3;
                                 break;
                              }
                           }

                           if (matcher2.find(0)) {
                              int i = 0;
                              int i2 = 0;

                              try {
                                 i = Integer.parseInt(matcher2.group(1));
                                 i2 = Integer.parseInt(matcher2.group(2));
                              } catch (NumberFormatException numberFormatException) {
                              }

                              long l2 = i * 60L + i2;
                              long l3 = l + l2 * 1000L;
                              WardenTimerMark rzv4 = rzv2;
                              if (rzv2 != null) {
                                 rzv2.expirationTime = l3;
                                 rzv2.isReady = false;
                                 rzv2.lastSeen = l;
                                 rzv2.lastNumericUpdate = l;
                              } else {
                                 rzv4 = new WardenTimerMark(vec2, l3, text, l);
                                 rzv4.lastNumericUpdate = l;
                                 this.timers.add(rzv4);
                              }

                              rzv4.untimed = false;
                              if (l2 > 0L) {
                                 rzv4.zeroSince = 0L;
                              } else if (rzv4.zeroSince == 0L) {
                                 rzv4.zeroSince = l;
                              }
                           } else if (flag) {
                              if (rzv2 != null) {
                                 if (l - rzv2.lastNumericUpdate > 1000L) {
                                    if (!rzv2.isReady && !rzv2.notifiedReady) {
                                       this.alert(bl, "Chest", "ready", true);
                                       rzv2.notifiedReady = true;
                                    }

                                    rzv2.isReady = true;
                                    rzv2.untimed = false;
                                    rzv2.lastSeen = l;
                                 }
                              } else {
                                 WardenTimerMark rzv6 = new WardenTimerMark(vec2, l, text, l);
                                 rzv6.isReady = true;
                                 rzv6.notifiedReady = true;
                                 this.timers.add(rzv6);
                                 this.alert(bl, "Chest", "ready", true);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         for (WardenTimerMark rzv5 : this.timers) {
            long l4 = rzv5.expirationTime - l;
            if (!rzv5.isReady && l4 > 0L && l4 <= 10000L && !rzv5.notifiedTen) {
               this.alert(bl, "Chest", "10 sec", false);
               rzv5.notifiedTen = true;
            }

            if (!rzv5.isReady && l4 <= 0L && !rzv5.countdownShown(l) && !rzv5.notifiedReady) {
               this.alert(bl, "Chest", "ready", true);
               rzv5.notifiedReady = true;
               rzv5.isReady = true;
            }
         }

         if (this.mc.player != null) {
            Vec3 vec3 = this.mc.player.position();
            this.timers.sort((arg2, arg3) -> Double.compare(arg3.pos.distanceToSqr(vec3), arg2.pos.distanceToSqr(vec3)));
         }
      }
   }

   private String cleanText(int i, String string) {
      String[] texts = this.cleanedNameCache.get(i);
      if (texts != null && texts[0].equals(string)) {
         return texts[1];
      } else {
         String text = COLOR_CODE_PATTERN.matcher(string).replaceAll("");
         text = text.replace("Ø", "0").replace("∅", "0");
         String text2 = text.toLowerCase(Locale.ROOT);
         String text3 = text;
         if (text2.contains("кейс") || text2.contains("ключей") || text2.contains("нажми") || !TIME_PATTERN.matcher(text).find() && !READY_KEYWORDS_PATTERN.matcher(text).find()) {
            text3 = null;
         }

         if (this.cleanedNameCache.size() > 4096) {
            this.cleanedNameCache.clear();
         }

         this.cleanedNameCache.put(i, new String[]{string, text3});
         return text3;
      }
   }

   private boolean hasChestNear(BlockPos arg) {
      MutableBlockPos obj = new MutableBlockPos();

      for (int i = -1; i <= 1; i++) {
         for (int i2 = -2; i2 <= 1; i2++) {
            for (int i3 = -1; i3 <= 1; i3++) {
               Block block = this.mc.level.getBlockState(obj.setWithOffset(arg, i, i2, i3)).getBlock();
               Boolean bool = chestBlockCache.get(block);
               if (bool == null) {
                  String text = block.getDescriptionId().toLowerCase(Locale.ROOT);
                  bool = text.contains("chest") || text.contains("barrel") || text.contains("shulker");
                  chestBlockCache.put(block, bool);
               }

               if (bool) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static Component getTextComponent(TextDisplay arg) {
      if (!accessorResolved) {
         accessorResolved = true;

         for (Field field : TextDisplay.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == EntityDataAccessor.class) {
               try {
                  field.setAccessible(true);
                  EntityDataAccessor trackedData = (EntityDataAccessor)field.get(null);
                  if (trackedData != null && trackedData.serializer() == EntityDataSerializers.COMPONENT) {
                     textDisplayAccessor = trackedData;
                     break;
                  }
               } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
               }
            }
         }
      }

      if (textDisplayAccessor == null) {
         return null;
      } else {
         try {
            return arg.getEntityData().get(textDisplayAccessor) instanceof Component message ? message : null;
         } catch (RuntimeException runtimeException) {
            return null;
         }
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      WardenHelper wardenHelper = instance;
      Minecraft client = Minecraft.getInstance();
      if (wardenHelper != null && wardenHelper.isEnabled() && !wardenHelper.timers.isEmpty() && client.level != null && client.player != null && !client.options.hideGui) {
         FrameClock.observe(arg);
         float f = arg.guiWidth();
         float f2 = arg.guiHeight();

         CameraProjection usn2;
         try {
            usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), f, f2);
         } catch (Throwable throwable) {
            return;
         }

         Draw2D.beginFrame();
         GpuTextureView gpuTextureView = null;
         boolean flag = false;
         long l = System.currentTimeMillis();
         String text = client.level.dimension().identifier().toString();
         float[] fs = new float[2];
         int i = 0;

         for (WardenTimerMark rzv2 : wardenHelper.timers) {
            if (rzv2.dimension.equals(text)
               && i < 30
               && usn2.project(rzv2.pos.x, rzv2.pos.y, rzv2.pos.z, fs)
               && !(fs[0] < 0.0F)
               && !(fs[0] > f)
               && !(fs[1] < 0.0F)
               && !(fs[1] > f2)) {
               if (!flag) {
                  flag = true;
                  if (wardenHelper.blurSetting.get() && BlurLayer.HUD.capture(arg, 2, null)) {
                     gpuTextureView = BlurLayer.HUD.result(arg);
                  }
               }

               long l2 = rzv2.expirationTime - l;
               boolean flag2 = rzv2.isReady || l2 <= 0L && !rzv2.countdownShown(l);
               long l3 = Math.abs(l2) / 1000L;
               String text2 = flag2 ? "READY" : pad2(l3 / 60L) + ":" + pad2(l3 % 60L);
               float f3 = flag2 ? 1.0F : Math.min((float)l2 / 180000.0F, 1.0F);
               int i2 = flag2 ? 60 : (int)(255.0F + -255.0F * f3);
               int i3 = flag2 ? 255 : (int)(40.0F + 215.0F * f3);
               int i4 = flag2 ? 90 : 0;
               int i5 = 0xFF000000 | clampChannel(i2) << 16 | clampChannel(i3) << 8 | clampChannel(i4);
               float f4 = font.width(text2) + 10.0F;
               float f5 = 13.0F;
               float f6 = fs[0] - f4 / 2.0F;
               float f7 = fs[1] - 4.0F;
               int i6 = flag2 ? -938185186 : -1275068416;
               int i7 = flag2 ? -1944144836 : 2013265920;
               if (gpuTextureView == null || !Draw2D.glass(arg, gpuTextureView, f6, f7, f4, f5, 3.0F, i7, 1.0F)) {
                  Draw2D.round(arg, f6, f7, f4, f5, 3.0F, i6);
               }

               font.draw(arg, text2, f6 + 5.0F, font.centerTop(f7 + f5 / 2.0F), i5);
               i++;
            }
         }
      }
   }

   private static int clampChannel(int i) {
      return Math.max(0, Math.min(255, i));
   }

   private static String pad2(long l) {
      return l < 10L ? "0" + l : String.valueOf(l);
   }

   private double horizontalDistSqr(Vec3 arg, Vec3 arg2) {
      double d = arg.x - arg2.x;
      double d2 = arg.z - arg2.z;
      return d * d + d2 * d2;
   }

   private void alert(boolean bl, String string, String string2, boolean bl2) {
      if (bl && this.allowAlerts) {
         try {
            HudManager.alert(string, string2, Icons.INFO, bl2);
         } catch (Throwable throwable) {
         }
      }
   }

   public void clearTimers() {
      this.timers.clear();
   }

   public WardenTimerMark markUntimedReady(BlockPos arg, String string) {
      long l = System.currentTimeMillis();
      Vec3 vec = new Vec3(arg.getX() + 0.5, arg.getY() + 1.5, arg.getZ() + 0.5);

      for (WardenTimerMark rzv2 : this.timers) {
         if (rzv2.dimension.equals(string) && this.horizontalDistSqr(rzv2.pos, vec) < 1.0 && Math.abs(rzv2.pos.y - vec.y) < 4.0) {
            return rzv2;
         }
      }

      WardenTimerMark rzv3 = new WardenTimerMark(vec, l, string, l);
      rzv3.isReady = true;
      rzv3.notifiedReady = true;
      rzv3.untimed = true;
      this.timers.add(rzv3);
      return rzv3;
   }

   public List<WardenTimerMark> getCachedTimers() {
      return this.timers;
   }
}
