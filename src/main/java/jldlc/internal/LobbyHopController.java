package jldlc.internal;

import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class LobbyHopController {
   private static final long poj = 1500L;
   private static final int pok = 9;
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final long pom = 1000L;
   private static final long pon = 15000L;
   private static final int poo = 3;
   private static final long pop = 4000L;
   private static final long poq = 30000L;
   private LobbyPhase state = LobbyPhase.NONE;
   private long lobbySinceMs;
   private long phaseStartMs;
   private long nextAttemptMs;
   private long retryAtMs;
   private int attempts;
   private String targetStash = "";
   private boolean leftLobby;
   private boolean hopFailed;
   private boolean alreadyConnected;
   private Object lobbyLevel;
   private boolean reportedNoStash;
   private String statusText = "";
   private Consumer<String> notesCallback = string -> {};

   public void notes(Consumer<String> consumer) {
      this.notesCallback = consumer;
   }

   public static boolean inLobby(Player arg) {
      Inventory playerInventory = arg.getInventory();
      boolean flag = arg.getOffhandItem().is(Items.COMPASS);
      int i = arg.getOffhandItem().isEmpty() ? 0 : 1;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = playerInventory.getItem(i2);
         if (!stack.isEmpty()) {
            i++;
            flag |= stack.is(Items.COMPASS);
         }
      }

      if (!flag) {
         return false;
      } else {
         for (EquipmentSlot equipmentSlot : ARMOR_SLOTS) {
            if (!arg.getItemBySlot(equipmentSlot).isEmpty()) {
               i++;
            }
         }

         return i <= 9;
      }
   }

   public boolean active() {
      return this.state != LobbyPhase.NONE;
   }

   public String status() {
      return this.state == LobbyPhase.NONE ? "" : this.statusText;
   }

   public boolean takeReturned() {
      boolean flag = this.leftLobby;
      this.leftLobby = false;
      return flag;
   }

   public String target() {
      return this.targetStash;
   }

   public void reset(Object object) {
      if (this.state == LobbyPhase.WAIT && object != null) {
         AnarchySlotRegistry.cancel(object);
      }

      this.state = LobbyPhase.NONE;
      this.lobbySinceMs = 0L;
      this.leftLobby = false;
      this.hopFailed = false;
      this.alreadyConnected = false;
      this.reportedNoStash = false;
      this.statusText = "";
   }

   public void onChat(Component arg) {
      if (arg != null && this.state == LobbyPhase.HOP) {
         String text = ItemTextNormalizer.title(arg.getString());
         if ((
               !text.contains("уже")
                  || !text.contains("сервер")
                     && !text.contains("подключ")
                     && !text.contains("находит")
            )
            && !text.contains("already connected")) {
            if (text.contains("недоступ")
               || text.contains("не удалось подключ")
               || text.contains("not available")
               || text.contains("переполнен")
               || text.contains("перезагруж")) {
               this.hopFailed = true;
            }
         } else {
            this.alreadyConnected = true;
            this.lobbyLevel = Minecraft.getInstance().level;
         }
      }
   }

   public boolean tick(Minecraft arg, LocalPlayer arg2, Object object, String string, long l) {
      if (arg2 == null || arg.getConnection() == null) {
         return false;
      } else if (!inLobby(arg2)) {
         if (this.state == LobbyPhase.HOP) {
            this.leftLobby = true;
            AnarchySlotRegistry.at(object, this.targetStash);
            this.notesCallback.accept("Вышел из лобби на склад " + this.targetStash);
         } else if (this.state == LobbyPhase.WAIT) {
            AnarchySlotRegistry.cancel(object);
         }

         this.state = LobbyPhase.NONE;
         this.lobbySinceMs = 0L;
         this.alreadyConnected = false;
         this.reportedNoStash = false;
         this.statusText = "";
         return false;
      } else {
         if (this.alreadyConnected && arg.level != this.lobbyLevel) {
            this.alreadyConnected = false;
         }

         if (this.alreadyConnected) {
            if (this.state != LobbyPhase.NONE) {
               this.notesCallback.accept("Компас в инвентаре, но это не лобби — продолжаю");
               AnarchySlotRegistry.at(object, this.targetStash);
               this.state = LobbyPhase.NONE;
            }

            return false;
         } else {
            if (this.lobbySinceMs == 0L) {
               this.lobbySinceMs = l;
            }

            String text = AnarchySlotRegistry.key(string);
            if (!text.isEmpty() && text.chars().allMatch(Character::isDigit)) {
               if (this.state == LobbyPhase.NONE && l - this.lobbySinceMs < 1500L) {
                  return true;
               } else {
                  if (this.state == LobbyPhase.NONE) {
                     this.state = LobbyPhase.WAIT;
                     this.phaseStartMs = l;
                     this.targetStash = text;
                     this.nextAttemptMs = 0L;
                     this.retryAtMs = 0L;
                     this.attempts = 0;
                     AnarchySlotRegistry.leave(object);
                     this.notesCallback.accept("В лобби (компас в слотах) — иду на склад " + text);
                  }

                  switch (this.state) {
                     case WAIT:
                        if (l < this.retryAtMs) {
                           this.statusText = "Лобби: склад "
                              + this.targetStash
                              + " не пускает, повтор через "
                              + (this.retryAtMs - l + 999L) / 1000L
                              + " с";
                        } else if (l >= this.nextAttemptMs) {
                           this.nextAttemptMs = l + 1000L;
                           if (AnarchySlotRegistry.enter(object, this.targetStash)) {
                              this.startHop(arg, l);
                           } else {
                              this.statusText = "Лобби: на складе "
                                 + this.targetStash
                                 + " уже "
                                 + 3
                                 + " наших — жду очереди ("
                                 + Math.max(1, AnarchySlotRegistry.position(object))
                                 + "-й)";
                           }
                        }
                        break;
                     case HOP:
                        if (this.hopFailed || l - this.phaseStartMs > 15000L) {
                           this.state = LobbyPhase.WAIT;
                           this.retryAtMs = this.hopFailed ? l + 4000L : 0L;
                           this.hopFailed = false;
                           if (++this.attempts >= 3) {
                              this.attempts = 0;
                              this.retryAtMs = l + 30000L;
                              AnarchySlotRegistry.leave(object);
                              this.notesCallback
                                 .accept(
                                    "Не пустило из лобби на склад "
                                       + this.targetStash
                                       + " — повтор через 30 с"
                                 );
                           }
                        }
                  }

                  return true;
               }
            } else {
               if (!this.reportedNoStash && l - this.lobbySinceMs >= 1500L) {
                  this.reportedNoStash = true;
                  this.notesCallback.accept("В лобби (компас в слотах), но анка склада не задана");
               }

               return false;
            }
         }
      }
   }

   private void startHop(Minecraft arg, long l) {
      this.state = LobbyPhase.HOP;
      this.phaseStartMs = l;
      this.hopFailed = false;
      this.statusText = "Лобби: захожу на склад "
         + this.targetStash
         + (this.attempts > 0 ? " (повтор " + this.attempts + ")" : "");
      arg.getConnection().sendCommand("an" + this.targetStash);
   }
}
