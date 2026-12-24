package jldlc.internal;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.OptionInstance;

public final class OptionOverride<T> {
   private static final List<OptionOverride<?>> registry = new ArrayList<>();
   private static Field valueField;
   private static Field codecField;
   private static boolean broken;
   private final Function<Minecraft, OptionInstance<T>> optionGetter;
   private OptionInstance<T> currentOption;
   public volatile boolean active;
   public volatile T savedValue;
   private Object lastWritten;

   public OptionOverride(Function<Minecraft, OptionInstance<T>> function) {
      this.optionGetter = function;
      synchronized (registry) {
         registry.add(this);
      }
   }

   public boolean override(T object) {
      OptionInstance simpleOption = this.resolveOption();
      if (simpleOption != null && this.prepareOption(simpleOption)) {
         try {
            Object obj = valueField.get(simpleOption);
            if (!this.active || !Objects.equals(obj, this.lastWritten)) {
               this.savedValue = (T)obj;
            }

            this.active = true;
            if (!Objects.equals(obj, object)) {
               valueField.set(simpleOption, object);
            }

            this.lastWritten = object;
            return true;
         } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
            markBroken(reflectiveOperationException);
            return false;
         }
      } else {
         return false;
      }
   }

   public void release() {
      if (this.active) {
         this.active = false;
         OptionInstance simpleOption = this.resolveOption();
         if (simpleOption != null && valueField != null) {
            try {
               valueField.set(simpleOption, this.savedValue);
            } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
               markBroken(reflectiveOperationException);
            }
         }
      }
   }

   public boolean active() {
      return this.active;
   }

   public T own() {
      if (this.active) {
         return this.savedValue;
      } else {
         OptionInstance simpleOption = this.resolveOption();
         return (T)(simpleOption == null ? null : simpleOption.get());
      }
   }

   public static void releaseAll() {
      synchronized (registry) {
         for (OptionOverride wbu2 : registry) {
            wbu2.release();
         }
      }
   }

   public static boolean suspended(Minecraft arg) {
      return arg.screen instanceof OptionsSubScreen;
   }

   private OptionInstance<T> resolveOption() {
      Minecraft client = Minecraft.getInstance();
      return client != null && client.options != null ? this.optionGetter.apply(client) : null;
   }

   private boolean prepareOption(OptionInstance<T> arg) {
      if (broken) {
         return false;
      } else {
         if (valueField == null) {
            valueField = MappedFieldAccess.find(
               OptionInstance.class,
               "net.minecraft.class_7172",
               "field_37868",
               "Ljava/lang/Object;"
            );
            codecField = MappedFieldAccess.find(
               OptionInstance.class,
               "net.minecraft.class_7172",
               "field_38279",
               "Lcom/mojang/serialization/Codec;"
            );
            if (valueField == null) {
               broken = true;
               return false;
            }
         }

         if (this.currentOption != arg) {
            this.currentOption = arg;
            this.wrapCodec(arg);
         }

         return true;
      }
   }

   private void wrapCodec(OptionInstance<T> arg) {
      if (codecField != null) {
         try {
            final Codec codec = arg.codec();
            codecField.set(arg, new Codec<T>() {
               public <R> DataResult<R> encode(T object, DynamicOps<R> dynamicOps, R object2) {
                  return codec.encode(OptionOverride.this.active && OptionOverride.this.savedValue != null ? OptionOverride.this.savedValue : object, dynamicOps, object2);
               }

               public <R> DataResult<Pair<T, R>> decode(DynamicOps<R> dynamicOps, R object) {
                  return codec.decode(dynamicOps, object);
               }
            });
         } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
            System.out
               .println("an option is saved as it is while a module changes it: " + reflectiveOperationException);
         }
      }
   }

   private static void markBroken(Throwable throwable) {
      if (!broken) {
         broken = true;
         System.out.println("options unavailable: " + throwable);
      }
   }
}
