package jldlc.internal;

import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public enum TrapKind {
   DRAGON_TRAP("Драконья трапка", 30000L, Items.NETHERITE_SCRAP, true, new int[]{7, 7, 7}, new int[]{7, 7, 6}),
   TRAP(
      "Трапка", 15000L, Items.NETHERITE_SCRAP, true, new int[]{5, 5, 5}, new int[]{5, 5, 4}, new int[]{5, 6, 5}, new int[]{5, 6, 4}
   ),
   DRAGON_PLAST("Драконий пласт", 20000L, Items.DRIED_KELP, true, new int[]{7, 7, 2}, new int[]{7, 7, 1}),
   PLAST("Пласт", 20000L, Items.DRIED_KELP, true, new int[]{5, 5, 2}, new int[]{5, 5, 1}),
   ACCORDION("Пласт", 20000L, Items.DRIED_KELP, false, new int[]{5, 5, 5}, new int[]{5, 6, 5});

   public final String title;
   public final long duration;
   final Item icon;
   final boolean hollow;
   final int[][] sizes;

   private TrapKind(String string2, long l, Item arg, boolean bl, int[]... is) {
      this.title = string2;
      this.duration = l;
      this.icon = arg;
      this.hollow = bl;
      this.sizes = new int[is.length][];

      for (int i = 0; i < is.length; i++) {
         this.sizes[i] = (int[])is[i].clone();
         Arrays.sort(this.sizes[i]);
      }
   }

   public boolean matches(BoundingBox arg, List<BlockPos> list) {
      int[] is = new int[]{arg.getXSpan(), arg.getYSpan(), arg.getZSpan()};
      Arrays.sort(is);

      for (int[] is2 : this.sizes) {
         if (Arrays.equals(is, is2)) {
            return this.hollow == list.stream().noneMatch(arg2 -> pbv(arg, arg2));
         }
      }

      return false;
   }

   private static boolean pbv(BoundingBox arg, BlockPos arg2) {
      return arg2.getX() > arg.minX()
         && arg2.getX() < arg.maxX()
         && arg2.getY() > arg.minY()
         && arg2.getY() < arg.maxY()
         && arg2.getZ() > arg.minZ()
         && arg2.getZ() < arg.maxZ();
   }
}
