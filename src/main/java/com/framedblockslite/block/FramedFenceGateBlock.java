package com.framedblockslite.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;

public class FramedFenceGateBlock extends FenceGateBlock implements FramedBlock {
  public FramedFenceGateBlock(Properties properties) {
    super(WoodType.OAK, properties);
  }

  @Override
  protected InteractionResult useItemOn(
      ItemStack stack,
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit
  ) {
    InteractionResult res = FramedBlock.handleUseItemOn(stack, state, level, pos, player, hand, hit);
    return res == InteractionResult.TRY_WITH_EMPTY_HAND
        ? super.useItemOn(stack, state, level, pos, player, hand, hit)
        : res;
  }

  @Override
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    FramedBlock.dropCamoOnBreak(level, pos, player);
    return super.playerWillDestroy(level, pos, state, player);
  }
}
