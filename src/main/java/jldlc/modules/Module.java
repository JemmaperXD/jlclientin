package jldlc.modules;

import jldlc.config.settings.Setting;
import jldlc.internal.EmergencyShutdown;
import java.lang.ref.SoftReference;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import sun.misc.Unsafe;

public abstract class Module {
   private static Consumer<Module> toggleListener = module -> {};
   protected final Minecraft mc = Minecraft.getInstance();
   private final byte[] nameBytes;
   private final byte[] descriptionBytes;
   private final int xorKey;
   private final int nameHash;
   private transient SoftReference<String> displayNameCache;
   private transient SoftReference<String> displayDescriptionCache;
   private final Category category;
   private final List<Setting> settings = new ArrayList<>();
   private boolean enabled;
   private int key = -1;
   private boolean expanded;

   public Module(String string, String string2, Category category) {
      this.xorKey = (int)(System.nanoTime() ^ System.identityHashCode(this));
      this.nameBytes = obfuscate(string, this.xorKey);
      this.descriptionBytes = obfuscate(string2, this.xorKey);
      this.nameHash = string == null ? 0 : string.hashCode();
      this.category = category;
      wipeString(string);
      wipeString(string2);
   }

   private static byte[] obfuscate(String string, int i) {
      if (string != null && !string.isEmpty()) {
         byte[] bs = string.getBytes(StandardCharsets.UTF_8);

         for (int i2 = 0; i2 < bs.length; i2++) {
            bs[i2] ^= (byte)(i >>> (i2 & 3) * 8);
         }

         return bs;
      } else {
         return new byte[0];
      }
   }

   private static String deobfuscate(byte[] bs, int i) {
      if (bs != null && bs.length != 0) {
         byte[] bs2 = new byte[bs.length];

         for (int i2 = 0; i2 < bs.length; i2++) {
            bs2[i2] = (byte)(bs[i2] ^ (byte)(i >>> (i2 & 3) * 8));
         }

         return new String(bs2, StandardCharsets.UTF_8);
      } else {
         return "";
      }
   }

   private static void wipeString(String string) {
      if (string != null && !string.isEmpty()) {
         try {
            Field field = String.class.getDeclaredField("value");
            Field field2 = Unsafe.class.getDeclaredField("theUnsafe");
            field2.setAccessible(true);
            Unsafe unsafe = (Unsafe)field2.get(null);
            Object obj = unsafe.getObject(string, unsafe.objectFieldOffset(field));
            if (obj instanceof byte[] bs) {
               Arrays.fill(bs, (byte)0);
            } else if (obj instanceof char[] chs) {
               Arrays.fill(chs, '\u0000');
            }
         } catch (Throwable throwable) {
         }
      }
   }

   protected <T extends Setting> T add(T setting) {
      this.settings.add(setting);
      return (T)setting;
   }

   public String getName() {
      return deobfuscate(this.nameBytes, this.xorKey);
   }

   public int getNameHash() {
      return this.nameHash;
   }

   public String getDisplayName() {
      SoftReference softReference = this.displayNameCache;
      if (softReference != null) {
         String text = (String)softReference.get();
         if (text != null) {
            return text;
         }
      }

      String text2 = displayText(this.nameBytes, this.xorKey);
      this.displayNameCache = new SoftReference<>(text2);
      return text2;
   }

   public String getDescription() {
      return deobfuscate(this.descriptionBytes, this.xorKey);
   }

   public String getDisplayDescription() {
      SoftReference softReference = this.displayDescriptionCache;
      if (softReference != null) {
         String text = (String)softReference.get();
         if (text != null) {
            return text;
         }
      }

      String text2 = displayText(this.descriptionBytes, this.xorKey);
      this.displayDescriptionCache = new SoftReference<>(text2);
      return text2;
   }

   public void wipeCache() {
      this.displayNameCache = null;
      this.displayDescriptionCache = null;
   }

   private static String displayText(byte[] bs, int i) {
      if (bs != null && bs.length != 0) {
         byte[] bs2 = new byte[bs.length];

         for (int i2 = 0; i2 < bs.length; i2++) {
            bs2[i2] = (byte)(bs[i2] ^ (byte)(i >>> (i2 & 3) * 8));
         }

         boolean flag = true;

         for (byte b : bs2) {
            if ((b & 128) != 0) {
               flag = false;
               break;
            }
         }

         if (flag) {
            StringBuilder stringBuilder = new StringBuilder(bs2.length * 2 - 1);

            for (int i3 = 0; i3 < bs2.length; i3++) {
               if (i3 > 0) {
                  stringBuilder.append('\u200c');
               }

               stringBuilder.append((char)(bs2[i3] & 255));
            }

            Arrays.fill(bs2, (byte)0);
            return stringBuilder.toString();
         } else {
            String text = new String(bs2, StandardCharsets.UTF_8);
            Arrays.fill(bs2, (byte)0);
            StringBuilder stringBuilder2 = new StringBuilder(text.length() * 2 - 1);

            for (int i4 = 0; i4 < text.length(); i4++) {
               if (i4 > 0) {
                  stringBuilder2.append('\u200c');
               }

               stringBuilder2.append(text.charAt(i4));
            }

            wipeString(text);
            return stringBuilder2.toString();
         }
      } else {
         return "";
      }
   }

   public Category getCategory() {
      return this.category;
   }

   public List<Setting> getSettings() {
      return this.settings;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public int getKey() {
      return this.key;
   }

   public void setKey(int i) {
      this.key = i;
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public void setExpanded(boolean bl) {
      this.expanded = bl;
   }

   public boolean isAction() {
      return false;
   }

   public boolean isVip() {
      return false;
   }

   public boolean isMaintenance() {
      return false;
   }

   public final boolean isLocked() {
      return this.isVip() || this.isMaintenance();
   }

   public boolean isHidden() {
      return false;
   }

   public void onConfigLoaded(boolean bl) {
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void setEnabled(boolean bl) {
      if (this.enabled != bl && (!bl || !EmergencyShutdown.armed() && !this.isLocked())) {
         this.enabled = bl;
         if (bl) {
            this.onEnable();
         } else {
            this.onDisable();
         }

         toggleListener.accept(this);
      }
   }

   public void setEnabledSilently(boolean bl) {
      if (this.enabled != bl && (!bl || !EmergencyShutdown.armed() && !this.isLocked())) {
         this.enabled = bl;
         if (bl) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      }
   }

   public static void onToggle(Consumer<Module> consumer) {
      toggleListener = toggleListener.andThen(consumer);
   }

   protected void onEnable() {
   }

   protected void onDisable() {
   }

   public boolean ticksWhenOff() {
      return false;
   }

   public void onStartTick(Minecraft arg) {
   }

   public void onEndTick(Minecraft arg) {
   }

   public void onKey(Minecraft arg, int i) {
   }

   public boolean keysAtStart() {
      return false;
   }

   public void onWorldRender(Minecraft arg) {
   }

   public void onWorldRenderLate(Minecraft arg) {
   }

   public void onWorldRenderFinal(Minecraft arg) {
   }
}
