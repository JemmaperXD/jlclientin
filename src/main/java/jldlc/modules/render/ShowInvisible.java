package jldlc.modules.render;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.cosmetic.Cosmetics;
import jldlc.internal.EntityFxRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;

public class ShowInvisible extends Module {
   private static ShowInvisible INSTANCE;
   private static final Map<Class<?>, List<Field>> fieldsCache = new HashMap<>();
   private static final Map<Class<?>, Constructor<?>> constructorCache = new HashMap<>();
   private static final Set<EntityRenderState> fadedBodies = Collections.newSetFromMap(new IdentityHashMap<>());
   private static Field shadowPiecesField;
   private static boolean solidArmorUnavailable;
   private final NumberSetting transparency = this.add(new NumberSetting("Transparency", 0.5, 0.0, 0.95, 0.05).percent());
   private final BoolSetting mobs = this.add(new BoolSetting("Mobs", false));

   public ShowInvisible() {
      super("ShowInvisible", "Invisible players show up see-through", Category.RENDER);
      INSTANCE = this;
   }

   public static boolean isFadedBody(EntityRenderState arg) {
      return !fadedBodies.isEmpty() && fadedBodies.contains(arg);
   }

   public static void afterExtraction(LevelRenderState arg) {
      fadedBodies.clear();
      ShowInvisible showInvisible = INSTANCE;
      if (showInvisible != null && showInvisible.isEnabled() && Minecraft.getInstance().level != null) {
         boolean flag = EntityFxRenderer.canFade();
         ArrayList list = null;

         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            if (entityRenderState instanceof LivingEntityRenderState livingEntityRenderState && livingEntityRenderState.isInvisibleToPlayer && (entityRenderState instanceof AvatarRenderState || showInvisible.mobs.get()) && !Cosmetics.hidesBody(entityRenderState)) {
               livingEntityRenderState.isInvisibleToPlayer = false;
               if (flag) {
                  livingEntityRenderState.isInvisible = false;
                  boolean flag2 = entityRenderState instanceof AvatarRenderState playerEntityRenderState && Cosmetics.wears(playerEntityRenderState.id);
                  if (entityRenderState instanceof HumanoidRenderState bipedEntityRenderState2 && (flag2 || hasArmor(bipedEntityRenderState2))) {
                     HumanoidRenderState bipedEntityRenderState = cloneState(bipedEntityRenderState2);
                     if (bipedEntityRenderState != null) {
                        if (list == null) {
                           list = new ArrayList();
                        }

                        list.add(bipedEntityRenderState);
                        if (flag2) {
                           fadedBodies.add(entityRenderState);
                        }

                        bipedEntityRenderState2.headEquipment = ItemStack.EMPTY;
                        bipedEntityRenderState2.chestEquipment = ItemStack.EMPTY;
                        bipedEntityRenderState2.legsEquipment = ItemStack.EMPTY;
                        bipedEntityRenderState2.feetEquipment = ItemStack.EMPTY;
                     }
                  }

                  EntityFxRenderer.fade(entityRenderState, 1.0F - (float)showInvisible.transparency.get());
               }
            }
         }

         if (list != null) {
            arg.entityRenderStates.addAll(list);
         }
      }
   }

   private static boolean hasArmor(HumanoidRenderState arg) {
      return !arg.headEquipment.isEmpty() || !arg.chestEquipment.isEmpty() || !arg.legsEquipment.isEmpty() || !arg.feetEquipment.isEmpty();
   }

   private static HumanoidRenderState cloneState(HumanoidRenderState arg) {
      if (solidArmorUnavailable) {
         return null;
      } else {
         try {
            Class clazz = arg.getClass();
            Constructor constructor = constructorCache.get(clazz);
            if (constructor == null) {
               constructor = clazz.getDeclaredConstructor();
               constructor.setAccessible(true);
               constructorCache.put(clazz, constructor);
            }

            HumanoidRenderState bipedEntityRenderState = (HumanoidRenderState)constructor.newInstance();

            for (Field field : instanceFields(clazz)) {
               field.set(bipedEntityRenderState, field.get(arg));
            }

            bipedEntityRenderState.isInvisible = true;
            bipedEntityRenderState.isInvisibleToPlayer = true;
            bipedEntityRenderState.outlineColor = 0;
            bipedEntityRenderState.nameTag = null;
            bipedEntityRenderState.nameTagAttachment = null;
            bipedEntityRenderState.leashStates = null;
            bipedEntityRenderState.shadowRadius = 0.0F;
            if (shadowPiecesField != null) {
               shadowPiecesField.set(bipedEntityRenderState, new ArrayList());
            }

            return bipedEntityRenderState;
         } catch (Throwable throwable) {
            solidArmorUnavailable = true;
            JLog.out
               .println(
                  "[jldlc] solid armour unavailable: "
                     + throwable
               );
            return null;
         }
      }
   }

   private static List<Field> instanceFields(Class<?> class_) {
      List list = fieldsCache.get(class_);
      if (list != null) {
         return list;
      } else {
         ArrayList list2 = new ArrayList();

         for (Class class2 = class_; class2 != null && class2 != Object.class; class2 = class2.getSuperclass()) {
            for (Field field : class2.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers())) {
                  field.setAccessible(true);
                  list2.add(field);
                  if (class2 == EntityRenderState.class && field.getType() == List.class && field.getName().equals("shadowPieces")) {
                     shadowPiecesField = field;
                  }
               }
            }
         }

         if (shadowPiecesField == null) {
            for (Field field2 : (Iterable<Field>)(list2)) {
               if (field2.getDeclaringClass() == EntityRenderState.class && field2.getType() == List.class && Modifier.isFinal(field2.getModifiers())) {
                  shadowPiecesField = field2;
               }
            }
         }

         fieldsCache.put(class_, list2);
         return list2;
      }
   }
}
