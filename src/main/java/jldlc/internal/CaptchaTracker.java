package jldlc.internal;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction.Axis;

public final class CaptchaTracker {
   private static final Minecraft CLIENT = Minecraft.getInstance();
   private static final int MAP_SIZE = 128;
   private static final int MAX_TILES = 8;
   private static final long ARM_WINDOW_MILLIS = 120000L;
   private static final long HINT_EXTEND_MILLIS = 60000L;
   private static final int GONE_TICKS = 40;
   private static final int MAX_ATTEMPTS = 3;
   private final BotClient bot;
   private long watchUntil;
   private int tickCounter;
   private int missingTicks;
   private boolean mapDirty;
   private long currentHash;
   private long rejectedHash;
   private int[] pixels;
   private int width;
   private int height;
   private int filledTiles;
   private int totalTiles;
   private boolean shown;
   private boolean notified;
   private long shownAt;
   private boolean textureDirty;
   private int imageHash;
   private int solvedHash;
   private int failures;
   private volatile String autoCode = "";
   private volatile String autoState = "";
   private String acceptedCode;
   private long answeredAt;
   private BotRenderTexture texture;

   CaptchaTracker(BotClient arg) {
      this.bot = arg;
   }

   static CaptchaResult recognize(BufferedImage bufferedImage) {
      try {
         CaptchaSolution erc2 = NeuralCaptchaSolver.solve(bufferedImage);
         if (!erc2.code().isEmpty()) {
            return new CaptchaResult(erc2.code(), erc2.message());
         } else {
            CaptchaResult eso3 = TemplateDigitRecognizer.solve(bufferedImage);
            return eso3.code().isEmpty() ? new CaptchaResult("", erc2.message()) : eso3;
         }
      } catch (CaptchaException erh2) {
         CaptchaResult eso2 = TemplateDigitRecognizer.solve(bufferedImage);
         return eso2.code().isEmpty() ? new CaptchaResult("", erh2.getMessage()) : eso2;
      }
   }

   void arm() {
      this.watchUntil = System.currentTimeMillis() + 120000L;
      this.reset();
   }

   void onHint(String string) {
      String text = string.toLowerCase(Locale.ROOT);
      if (text.contains("капч") || text.contains("captcha")) {
         this.watchUntil = Math.max(this.watchUntil, System.currentTimeMillis() + 60000L);
      }
   }

   void onMap() {
      this.mapDirty = true;
   }

   void reset() {
      this.reportAccepted();
      this.pixels = null;
      this.width = 0;
      this.height = 0;
      this.filledTiles = 0;
      this.totalTiles = 0;
      this.shown = false;
      this.notified = false;
      this.currentHash = 0L;
      this.rejectedHash = 0L;
      this.missingTicks = 0;
      this.mapDirty = true;
      this.solvedHash = 0;
      this.failures = 0;
      this.acceptedCode = null;
      this.autoCode = "";
      this.autoState = "";
   }

   void tick() {
      if (++this.tickCounter % 4 == 0) {
         LocalPlayer player = CLIENT.player;
         ClientLevel world = CLIENT.level;
         if (player != null && world != null) {
            if (this.pixels != null || System.currentTimeMillis() <= this.watchUntil) {
               boolean flag = this.findWall(player, world) || this.readHeldMap(player, world);
               if (flag) {
                  this.missingTicks = 0;
               } else {
                  this.missingTicks += 4;
                  if (this.pixels != null && this.missingTicks >= 40) {
                     this.reset();
                     this.bot.onCaptchaGone();
                  }
               }
            }
         }
      }
   }

   private boolean findWall(LocalPlayer arg, ClientLevel arg2) {
      for (List list : MapWallCapture.findWalls(arg2, arg, 16.0)) {
         if (this.readWall(list, arg2)) {
            return true;
         }
      }

      return false;
   }

   private boolean readWall(List<ItemFrame> list, ClientLevel arg) {
      Direction direction = ((ItemFrame)list.get(0)).getDirection();
      boolean flag = direction.getAxis() == Axis.Z;
      boolean flag2 = direction == Direction.NORTH || direction == Direction.EAST;
      int i = Integer.MAX_VALUE;
      int i2 = Integer.MIN_VALUE;
      int i3 = Integer.MAX_VALUE;
      int i4 = Integer.MIN_VALUE;
      long l = direction.ordinal();

      for (ItemFrame itemFrame : list) {
         BlockPos pos = itemFrame.getPos();
         int i5 = flag ? pos.getX() : pos.getZ();
         i = Math.min(i, i5);
         i2 = Math.max(i2, i5);
         i3 = Math.min(i3, pos.getY());
         i4 = Math.max(i4, pos.getY());
         l = l * 31L + itemFrame.getId();
         l = l * 31L + pos.asLong();
         l = l * 31L + itemFrame.getRotation();
         l = l * 31L + mapId(itemFrame.getItem());
      }

      int i10 = i2 - i + 1;
      int i11 = i4 - i3 + 1;
      if (i10 > 8 || i11 > 8) {
         return false;
      } else if (l == this.currentHash && !this.mapDirty && this.pixels != null) {
         return true;
      } else if (l == this.rejectedHash && !this.mapDirty) {
         return false;
      } else {
         int i12 = i10 * 128;
         int i13 = i11 * 128;
         int[] is = new int[i12 * i13];
         int i6 = 0;

         for (ItemFrame itemFrame2 : list) {
            MapItemSavedData mapState = MapItem.getSavedData(itemFrame2.getItem(), arg);
            if (mapState != null && mapState.colors != null && mapState.colors.length == 16384) {
               i6++;
               BlockPos pos2 = itemFrame2.getPos();
               int i7 = flag ? pos2.getX() : pos2.getZ();
               int i8 = (flag2 ? i2 - i7 : i7 - i) * 128;
               int i9 = (i4 - pos2.getY()) * 128;
               drawMapTile(mapState.colors, itemFrame2.getRotation() & 3, is, i12, i8, i9);
            }
         }

         if (i6 == list.size() && MapWallCapture.seamRatio(is, i12, i13) > 2.0) {
            this.rejectedHash = l;
            return false;
         } else {
            boolean flag3 = l != this.currentHash;
            this.currentHash = l;
            this.mapDirty = false;
            this.storeImage(is, i12, i13, i6, list.size(), flag3);
            return true;
         }
      }
   }

   private boolean readHeldMap(LocalPlayer arg, ClientLevel arg2) {
      ItemStack stack = arg.getMainHandItem();
      if (!(stack.getItem() instanceof MapItem)) {
         return false;
      } else {
         MapItemSavedData mapState = MapItem.getSavedData(stack, arg2);
         if (mapState != null && mapState.colors != null && mapState.colors.length == 16384) {
            long l = 55150044793L + mapId(stack);
            if (l == this.currentHash && !this.mapDirty && this.pixels != null) {
               return true;
            } else {
               boolean flag = l != this.currentHash;
               this.currentHash = l;
               this.mapDirty = false;
               int[] is = new int[16384];
               drawMapTile(mapState.colors, 0, is, 128, 0, 0);
               this.storeImage(is, 128, 128, 1, 1, flag);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static int mapId(ItemStack arg) {
      MapId mapIdComponent = (MapId)arg.get(DataComponents.MAP_ID);
      return mapIdComponent == null ? -1 : mapIdComponent.id();
   }

   private static void drawMapTile(byte[] bs, int i, int[] is, int j, int k, int l) {
      for (int i2 = 0; i2 < 128; i2++) {
         for (int i3 = 0; i3 < 128; i3++) {
            int i4 = bs[i2 * 128 + i3] & 255;
            int i5 = i4 < 4 ? 0 : MapColor.getColorFromPackedId(i4);
            int i6;
            int i7;
            switch (i) {
               case 1:
                  i6 = 127 - i2;
                  i7 = i3;
                  break;
               case 2:
                  i6 = 127 - i3;
                  i7 = 127 - i2;
                  break;
               case 3:
                  i6 = i2;
                  i7 = 127 - i3;
                  break;
               default:
                  i6 = i3;
                  i7 = i2;
            }

            is[(l + i7) * j + k + i6] = i5;
         }
      }
   }

   private void storeImage(int[] is, int i, int j, int k, int l, boolean bl) {
      this.pixels = is;
      this.width = i;
      this.height = j;
      this.filledTiles = k;
      this.totalTiles = l;
      this.textureDirty = true;
      if (bl) {
         this.shown = true;
         this.shownAt = System.currentTimeMillis();
         this.notified = false;
         this.imageHash = 0;
      }

      if (k == l) {
         int i2 = Arrays.hashCode(is);
         if (i2 != this.imageHash) {
            if (this.imageHash != 0) {
               this.shown = true;
               this.shownAt = System.currentTimeMillis();
               this.notified = false;
               if (this.acceptedCode != null && System.currentTimeMillis() - this.answeredAt > 1500L) {
                  this.bot
                     .chat
                     .system("Ответ " + this.acceptedCode + " не принят, новая картинка");
                  this.acceptedCode = null;
               }
            }

            this.imageHash = i2;
         }

         this.solveIfNew(is, i, j, i2);
      }

      if (!this.notified && k * 2 >= l) {
         this.notified = true;
         this.bot.onCaptcha();
      }
   }

   private void solveIfNew(int[] is, int i, int j, int k) {
      if (k != this.solvedHash && BotManager.get().isSolvingCaptcha()) {
         this.solvedHash = k;
         if (this.failures >= 3) {
            this.autoCode = "";
            this.autoState = "сеть промахнулась 3 раза - введи код сам";
         } else {
            this.autoCode = "";
            this.autoState = "сеть читает картинку...";
            BufferedImage bufferedImage = new BufferedImage(i, j, 2);
            bufferedImage.setRGB(0, 0, i, j, is, 0, i);
            Thread.ofVirtual().start(() -> {
               CaptchaResult eso2;
               try {
                  eso2 = recognize(bufferedImage);
               } catch (Throwable var5x) {
                  eso2 = new CaptchaResult("", String.valueOf(var5x.getMessage()));
               }

               CaptchaResult eso3 = eso2;
               CLIENT.execute(() -> {
                  if (k == this.imageHash) {
                     if (!eso3.code().isEmpty()) {
                        this.failures++;
                        this.autoCode = eso3.code();
                        this.autoState = "";
                        this.answered(eso3.code());
                        this.bot.onCaptchaSolved(eso3.code());
                     } else {
                        this.autoState = "";
                        this.bot.onCaptchaUnsolved(eso3.message());
                     }
                  }
               });
            });
         }
      }
   }

   private void reportAccepted() {
      if (this.acceptedCode != null && System.currentTimeMillis() - this.answeredAt < 60000L) {
         this.bot.chat.system("Капча принята: " + this.acceptedCode);
      }

      this.acceptedCode = null;
   }

   public void answered(String string) {
      if (this.pixels != null && string != null && string.matches("\\d{3,8}")) {
         this.acceptedCode = string;
         this.answeredAt = System.currentTimeMillis();
      }
   }

   public String getAutoCode() {
      return this.autoCode;
   }

   public String getAutoState() {
      return this.autoState;
   }

   public boolean isShown() {
      return this.pixels != null && this.shown;
   }

   public boolean isPresent() {
      return this.pixels != null;
   }

   public void dismiss() {
      this.shown = false;
   }

   public void show() {
      if (this.pixels != null) {
         this.shown = true;
      }
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public int getFilledTiles() {
      return this.filledTiles;
   }

   public int getTotalTiles() {
      return this.totalTiles;
   }

   public long getShownAt() {
      return this.shownAt;
   }

   public BotRenderTexture texture() {
      int[] is = this.pixels;
      if (is == null) {
         return null;
      } else {
         if (this.texture != null && (this.texture.width != this.width || this.texture.height != this.height)) {
            this.close();
         }

         if (this.texture == null) {
            this.texture = new BotRenderTexture("captcha", this.width, this.height);
            this.textureDirty = true;
         }

         if (this.textureDirty) {
            for (int i = 0; i < this.height; i++) {
               for (int i2 = 0; i2 < this.width; i2++) {
                  int i3 = is[i * this.width + i2];
                  this.texture.set(i2, i, i3 == 0 ? -15066078 : i3);
               }
            }

            this.texture.upload();
            this.textureDirty = false;
         }

         return this.texture;
      }
   }

   void close() {
      if (this.texture != null) {
         this.texture.close();
      }

      this.texture = null;
   }
}
