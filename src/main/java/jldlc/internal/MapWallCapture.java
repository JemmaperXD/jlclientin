package jldlc.internal;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.Direction.Axis;

public final class MapWallCapture {
   private static final int enr = 128;
   private static final int ens = 16;
   private static final int ent = 4;
   public static final double SHUFFLED_SEAMS = 2.0;

   private MapWallCapture() {
   }

   public static BufferedImage capture(ItemFrame arg) {
      Level world = arg.level();
      Direction direction = arg.getDirection();
      if (direction.getAxis() != Axis.Y && arg.getItem().getItem() instanceof MapItem) {
         boolean flag = direction.getAxis() == Axis.Z;
         boolean flag2 = direction == Direction.NORTH || direction == Direction.EAST;
         int i = axisCoord(arg.getPos(), flag);
         List list = world.getEntitiesOfClass(
            ItemFrame.class,
            arg.getBoundingBox().inflate(16.0),
            arg2 -> arg2.getDirection() == direction && axisCoord(arg2.getPos(), flag) == i && arg2.getItem().getItem() instanceof MapItem
         );
         List list2 = connectedFrames(list, arg);
         if (list2.isEmpty()) {
            return null;
         } else {
            int i2 = Integer.MAX_VALUE;
            int i3 = Integer.MIN_VALUE;
            int i4 = Integer.MAX_VALUE;
            int i5 = Integer.MIN_VALUE;
            HashSet set = new HashSet();

            for (ItemFrame itemFrame : (Iterable<ItemFrame>)(list2)) {
               BlockPos pos = itemFrame.getPos();
               if (!set.add(pos)) {
                  return null;
               }

               int i6 = flag ? pos.getX() : pos.getZ();
               i2 = Math.min(i2, i6);
               i3 = Math.max(i3, i6);
               i4 = Math.min(i4, pos.getY());
               i5 = Math.max(i5, pos.getY());
            }

            int i11 = i3 - i2 + 1;
            int i12 = i5 - i4 + 1;
            if (i11 <= 16 && i12 <= 16 && list2.size() >= 2 && list2.size() * 2 >= i11 * i12) {
               BufferedImage bufferedImage2 = new BufferedImage(i11 * 128, i12 * 128, 2);
               Graphics2D graphics2D = bufferedImage2.createGraphics();

               try {
                  for (ItemFrame itemFrame2 : (Iterable<ItemFrame>)(list2)) {
                     MapItemSavedData mapState = MapItem.getSavedData(itemFrame2.getItem(), world);
                     if (mapState == null || mapState.colors == null || mapState.colors.length != 16384) {
                        return null;
                     }

                     BufferedImage bufferedImage = new BufferedImage(128, 128, 2);
                     boolean flag3 = false;

                     for (int i7 = 0; i7 < mapState.colors.length; i7++) {
                        int i8 = mapState.colors[i7] & 255;
                        flag3 |= i8 >= 4;
                        bufferedImage.setRGB(i7 % 128, i7 / 128, i8 < 4 ? 0 : MapColor.getColorFromPackedId(i8));
                     }

                     if (!flag3) {
                        return null;
                     }

                     BlockPos pos2 = itemFrame2.getPos();
                     int i13 = flag ? pos2.getX() : pos2.getZ();
                     int i9 = (flag2 ? i3 - i13 : i13 - i2) * 128;
                     int i10 = (i5 - pos2.getY()) * 128;
                     AffineTransform affineTransform = AffineTransform.getTranslateInstance(i9, i10);
                     affineTransform.rotate((itemFrame2.getRotation() & 3) * Math.PI / 2.0, 64.0, 64.0);
                     graphics2D.drawImage(bufferedImage, affineTransform, null);
                  }

                  return bufferedImage2;
               } finally {
                  graphics2D.dispose();
               }
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static BufferedImage captureNearest(Level arg, Entity arg2) {
      for (List<ItemFrame> list : findWalls(arg, arg2, 24.0)) {
         BufferedImage bufferedImage = capture(list.stream().min(Comparator.comparingDouble(arg2x -> arg2x.distanceToSqr(arg2))).orElseThrow());
         if (bufferedImage != null && !isShuffled(bufferedImage)) {
            return bufferedImage;
         }
      }

      return null;
   }

   public static List<List<ItemFrame>> findWalls(Level arg, Entity arg2, double d) {
      Vec3 vec = arg2.getEyePosition();
      List list2 = arg.getEntitiesOfClass(
         ItemFrame.class,
         arg2.getBoundingBox().inflate(d),
         arg2x -> arg2x.getDirection().getAxis() != Axis.Y && arg2x.getItem().getItem() instanceof MapItem && facesViewer(arg2x, vec)
      );
      Vec3 vec2 = arg2.getViewVector(1.0F);
      List<List<ItemFrame>> list3 = groupWalls(list2);
      list3.removeIf(list -> list.size() < 2);
      list3.sort(Comparator.<List<ItemFrame>>comparingInt(list -> list.size() >= 4 ? 0 : 1).thenComparingDouble(list -> wallScore(list, vec, vec2)));
      return list3;
   }

   public static double seamRatio(int[] is, int i, int j) {
      double d = 0.0;
      double d2 = 0.0;
      long l = 0L;
      long l2 = 0L;

      for (int i2 = 0; i2 < j; i2++) {
         for (int i3 = 0; i3 < i; i3++) {
            int i4 = is[i2 * i + i3];
            if (i4 >>> 24 != 0) {
               if (i3 + 1 < i && is[i2 * i + i3 + 1] >>> 24 != 0) {
                  double d3 = colorDistance(i4, is[i2 * i + i3 + 1]);
                  if ((i3 + 1) % 128 == 0) {
                     d += d3;
                     l++;
                  } else {
                     d2 += d3;
                     l2++;
                  }
               }

               if (i2 + 1 < j && is[(i2 + 1) * i + i3] >>> 24 != 0) {
                  double d4 = colorDistance(i4, is[(i2 + 1) * i + i3]);
                  if ((i2 + 1) % 128 == 0) {
                     d += d4;
                     l++;
                  } else {
                     d2 += d4;
                     l2++;
                  }
               }
            }
         }
      }

      return l != 0L && l2 != 0L && !(d2 <= 0.0) ? d / l / (d2 / l2) : 0.0;
   }

   public static boolean isShuffled(BufferedImage bufferedImage) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      return seamRatio(bufferedImage.getRGB(0, 0, i, i2, null, 0, i), i, i2) > 2.0;
   }

   private static double colorDistance(int i, int j) {
      return (Math.abs((i >> 16 & 0xFF) - (j >> 16 & 0xFF)) + Math.abs((i >> 8 & 0xFF) - (j >> 8 & 0xFF)) + Math.abs((i & 0xFF) - (j & 0xFF))) / 3.0;
   }

   private static boolean facesViewer(ItemFrame arg, Vec3 arg2) {
      Direction direction = arg.getDirection();
      Vec3 vec = arg2.subtract(arg.position());
      return vec.x * direction.getStepX() + vec.z * direction.getStepZ() > 0.25;
   }

   private static double wallScore(List<ItemFrame> list, Vec3 arg, Vec3 arg2) {
      double d = Double.MAX_VALUE;
      Vec3 vec = Vec3.ZERO;

      for (ItemFrame itemFrame : list) {
         d = Math.min(d, itemFrame.position().distanceTo(arg));
         vec = vec.add(itemFrame.position());
      }

      Vec3 vec2 = vec.scale(1.0 / list.size()).subtract(arg).normalize();
      return d * (1.5 - 0.5 * vec2.dot(arg2));
   }

   private static List<List<ItemFrame>> groupWalls(List<ItemFrame> list) {
      HashMap<Long, List<ItemFrame>> map = new HashMap<>();

      for (ItemFrame itemFrame : list) {
         boolean flag = itemFrame.getDirection().getAxis() == Axis.Z;
         long l = (long)itemFrame.getDirection().ordinal() << 32 | axisCoord(itemFrame.getPos(), flag) & 4294967295L;
         map.computeIfAbsent(l, long_ -> new ArrayList<>()).add(itemFrame);
      }

      ArrayList<List<ItemFrame>> list3 = new ArrayList<>();

      for (List<ItemFrame> list4 : map.values()) {
         ArrayList list5 = new ArrayList(list4);

         while (!list5.isEmpty()) {
            List list2 = connectedFrames(list5, (ItemFrame)list5.get(0));
            list5.removeAll(list2);
            list3.add(list2);
         }
      }

      return list3;
   }

   private static List<ItemFrame> connectedFrames(List<ItemFrame> list, ItemFrame arg) {
      boolean flag = arg.getDirection().getAxis() == Axis.Z;
      ArrayList list2 = new ArrayList();
      HashSet set = new HashSet();
      ArrayDeque arrayDeque = new ArrayDeque();
      arrayDeque.add(arg);
      set.add(arg);

      while (!arrayDeque.isEmpty()) {
         ItemFrame itemFrame = (ItemFrame)arrayDeque.poll();
         list2.add(itemFrame);
         BlockPos pos = itemFrame.getPos();
         int i = flag ? pos.getX() : pos.getZ();

         for (ItemFrame itemFrame2 : list) {
            if (!set.contains(itemFrame2)) {
               BlockPos pos2 = itemFrame2.getPos();
               int i2 = Math.abs((flag ? pos2.getX() : pos2.getZ()) - i);
               if (i2 <= 1 && Math.abs(pos2.getY() - pos.getY()) <= 1) {
                  set.add(itemFrame2);
                  arrayDeque.add(itemFrame2);
               }
            }
         }
      }

      return list2;
   }

   public static byte[] encodePng(BufferedImage bufferedImage) throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
      if (!ImageIO.write(bufferedImage, "png", byteArrayOutputStream)) {
         throw new IOException("PNG encoder unavailable");
      } else {
         return byteArrayOutputStream.toByteArray();
      }
   }

   private static int axisCoord(BlockPos arg, boolean bl) {
      return bl ? arg.getZ() : arg.getX();
   }
}
