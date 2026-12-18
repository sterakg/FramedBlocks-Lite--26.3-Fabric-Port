package com.framedblockslite.block;

import com.framedblockslite.block.entity.FramedBlockEntity;
import com.framedblockslite.item.FramedHammerItem;
import com.framedblockslite.item.FramedWrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public interface FramedBlock extends EntityBlock {
  @Override
  default @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new FramedBlockEntity(pos, state);
  }

  static boolean isValidCamo(BlockState state, Level level, BlockPos pos) {
    Block block = state.getBlock();
    if (block instanceof FramedBlock || block instanceof EntityBlock || state.isAir()) {
      return false;
    }
    return Block.isShapeFullBlock(state.getCollisionShape(level, pos))
        || Block.isShapeFullBlock(state.getShape(level, pos));
  }

  static InteractionResult handleUseItemOn(
      ItemStack stack,
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit
  ) {
    if (stack.getItem() instanceof FramedWrenchItem) {
      BlockState rotated = state.rotate(Rotation.CLOCKWISE_90);
      if (!rotated.equals(state)) {
        if (!level.isClientSide()) {
          level.setBlock(pos, rotated, Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
      }
      return InteractionResult.PASS;
    }

    BlockEntity be = level.getBlockEntity(pos);
    if (!(be instanceof FramedBlockEntity framedBe)) {
      return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    if (stack.getItem() instanceof FramedHammerItem) {
      if (framedBe.hasCamo()) {
        if (!level.isClientSide()) {
          BlockState oldCamo = framedBe.getCamoState();
          framedBe.setCamoState(Blocks.AIR.defaultBlockState());
          if (!player.hasInfiniteMaterials()) {
            ItemStack refund = new ItemStack(oldCamo.getBlock());
            if (!player.getInventory().add(refund)) {
              Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, refund);
            }
          }
          SoundType sound = oldCamo.getSoundType();
          level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return InteractionResult.SUCCESS;
      }
      return InteractionResult.PASS;
    }

    if (stack.getItem() instanceof BlockItem blockItem) {
      Block camoBlock = blockItem.getBlock();
      BlockState camoState = camoBlock.defaultBlockState();
      if (isValidCamo(camoState, level, pos)) {
        if (framedBe.getCamoState().equals(camoState)) {
          return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
          BlockState oldCamo = framedBe.getCamoState();
          framedBe.setCamoState(camoState);
          if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
            if (!oldCamo.isAir()) {
              ItemStack refund = new ItemStack(oldCamo.getBlock());
              if (!player.getInventory().add(refund)) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, refund);
              }
            }
          }
          SoundType sound = camoState.getSoundType();
          level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return InteractionResult.SUCCESS;
      }
    }

    return InteractionResult.TRY_WITH_EMPTY_HAND;
  }

  static void dropCamoOnBreak(Level level, BlockPos pos, Player player) {
    if (!level.isClientSide() && !player.hasInfiniteMaterials()) {
      BlockEntity be = level.getBlockEntity(pos);
      if (be instanceof FramedBlockEntity framedBe && framedBe.hasCamo()) {
        ItemStack camoDrop = new ItemStack(framedBe.getCamoState().getBlock());
        if (!camoDrop.isEmpty()) {
          Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, camoDrop);
        }
        framedBe.setCamoState(Blocks.AIR.defaultBlockState());
      }
    }
  }
}
