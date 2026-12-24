package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.model.BakedQuad;

public final class BlockVisualInfo {
   final boolean air;
   final boolean fullCube;
   final boolean water;
   final boolean lava;
   final boolean fluidOnly;
   final int luminance;
   final QuadTexture[][] faces = new QuadTexture[6][];
   final int mapColor;

   BlockVisualInfo(BlockState arg) {
      FluidState fluidState = arg.getFluidState();
      this.water = fluidState.is(FluidTags.WATER);
      this.lava = fluidState.is(FluidTags.LAVA);
      VoxelShape voxelShape = arg.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      this.air = arg.isAir() || voxelShape.isEmpty() && fluidState.isEmpty();
      this.fluidOnly = voxelShape.isEmpty() && !fluidState.isEmpty();
      this.fullCube = !voxelShape.isEmpty() && Block.isShapeFullBlock(voxelShape);
      this.luminance = arg.getLightEmission();
      MapColor mapColor2 = arg.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      this.mapColor = mapColor2 != null && mapColor2 != MapColor.NONE ? 0xFF000000 | mapColor2.col : -8355712;
      if (!this.air) {
         BlockStateModel blockStateModel = null;

         try {
            blockStateModel = BotCameraRenderer.CLIENT.getBlockRenderer().getBlockModel(arg);
         } catch (Throwable throwable2) {
         }

         List list = List.of();
         if (blockStateModel != null) {
            try {
               list = blockStateModel.collectParts(RandomSource.create(42L));
            } catch (Throwable throwable) {
            }
         }

         QuadTexture dxl2 = null;

         for (Direction direction : BotCameraRenderer.DIRECTIONS) {
            ArrayList list2 = new ArrayList(2);

            for (BlockModelPart blockModelPart : (Iterable<BlockModelPart>)(list)) {
               for (BakedQuad bakedQuad : blockModelPart.getQuads(direction)) {
                  addFaceSprite(list2, bakedQuad);
               }

               for (BakedQuad bakedQuad2 : blockModelPart.getQuads(null)) {
                  if (bakedQuad2.direction() == direction) {
                     addFaceSprite(list2, bakedQuad2);
                  }
               }
            }

            if (list2.isEmpty()) {
               if (dxl2 == null) {
                  dxl2 = fallbackSprite(arg, blockStateModel, list);
               }

               if (dxl2 != null) {
                  list2.add(dxl2);
               }
            }

            this.faces[direction.ordinal()] = (QuadTexture[])list2.toArray(new QuadTexture[0]);
         }
      }
   }

   private static void addFaceSprite(List<QuadTexture> list, BakedQuad arg) {
      if (list.size() < 2) {
         PixelImage dxy2 = BotCameraRenderer.spritePixels(arg.sprite());
         if (dxy2 != null) {
            list.add(new QuadTexture(dxy2, arg.isTinted() ? arg.tintIndex() : -1));
         }
      }
   }

   private static QuadTexture fallbackSprite(BlockState arg, BlockStateModel arg2, List<BlockModelPart> list) {
      for (BlockModelPart blockModelPart : list) {
         for (BakedQuad bakedQuad : blockModelPart.getQuads(null)) {
            PixelImage dxy2 = BotCameraRenderer.spritePixels(bakedQuad.sprite());
            if (dxy2 != null) {
               return new QuadTexture(dxy2, bakedQuad.isTinted() ? bakedQuad.tintIndex() : -1);
            }
         }
      }

      TextureAtlasSprite sprite = null;

      try {
         if (arg.getFluidState().is(FluidTags.WATER) && arg.getBlock() != Blocks.WATER) {
            sprite = BotCameraRenderer.CLIENT.getBlockRenderer().getBlockModelShaper().getParticleIcon(Blocks.WATER.defaultBlockState());
         } else {
            sprite = arg2 != null ? arg2.particleIcon() : BotCameraRenderer.CLIENT.getBlockRenderer().getBlockModelShaper().getParticleIcon(arg);
         }
      } catch (Throwable throwable) {
      }

      PixelImage dxy3 = sprite == null ? null : BotCameraRenderer.spritePixels(sprite);
      boolean flag = arg.getFluidState().is(FluidTags.WATER);
      return dxy3 == null ? null : new QuadTexture(dxy3, flag ? 0 : -1);
   }
}
