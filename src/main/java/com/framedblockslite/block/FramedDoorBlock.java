package com.framedblockslite.block;

import com.framedblockslite.block.entity.FramedBlockEntity;
import com.framedblockslite.item.FramedHammerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class FramedDoorBlock extends DoorBlock implements FramedBlock {
  public FramedDoorBlock(Properties properties) {
    super(BlockSetType.OAK, properties);
  }

  @Override
  public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState placed = super.getStateForPlacement(context);
    if (placed == null) {
      return null;
    }
    Direction facing = placed.getValue(FACING);
    BlockPos pos = context.getClickedPos();
    Level level = context.getLevel();
    BlockState leftState = level.getBlockState(pos.relative(facing.getCounterClockWise()));
    BlockState rightState = level.getBlockState(pos.relative(facing.getClockWise()));

    boolean leftDoor = leftState.getBlock() instanceof DoorBlock
        && leftState.getValue(HALF) == DoubleBlockHalf.LOWER
        && leftState.getValue(FACING) == facing;
    boolean rightDoor = rightState.getBlock() instanceof DoorBlock
        && rightState.getValue(HALF) == DoubleBlockHalf.LOWER
        && rightState.getValue(FACING) == facing;

    if (leftDoor && !rightDoor) {
      DoorHingeSide otherHinge = leftState.getValue(HINGE);
      placed = placed.setValue(HINGE, otherHinge == DoorHingeSide.LEFT ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
    } else if (rightDoor && !leftDoor) {
      DoorHingeSide otherHinge = rightState.getValue(HINGE);
      placed = placed.setValue(HINGE, otherHinge == DoorHingeSide.LEFT ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
    }
    return placed;
  }

  private static BlockPos getOtherHalfPos(BlockPos pos, BlockState state) {
    return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
  }

  private static void syncOtherHalfCamo(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide()) {
      return;
    }
    BlockEntity selfBe = level.getBlockEntity(pos);
    BlockEntity otherBe = level.getBlockEntity(getOtherHalfPos(pos, state));
    if (selfBe instanceof FramedBlockEntity selfFramed && otherBe instanceof FramedBlockEntity otherFramed) {
      otherFramed.setCamoState(selfFramed.getCamoState());
    }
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
    // Only intercept for hammer or valid camo blocks (don't intercept placing another door!)
    if (stack.getItem() instanceof FramedHammerItem
        || (stack.getItem() instanceof BlockItem bi && !(bi.getBlock() instanceof FramedBlock))) {
      InteractionResult res = FramedBlock.handleUseItemOn(stack, state, level, pos, player, hand, hit);
      if (res.consumesAction()) {
        syncOtherHalfCamo(level, pos, state);
        return res;
      }
    }
    return super.useItemOn(stack, state, level, pos, player, hand, hit);
  }

  @Override
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    // Drop camo only once (from the clicked half) and clear the other half so it doesn't double-drop
    FramedBlock.dropCamoOnBreak(level, pos, player);
    if (!level.isClientSide()) {
      BlockEntity otherBe = level.getBlockEntity(getOtherHalfPos(pos, state));
      if (otherBe instanceof FramedBlockEntity otherFramed) {
        otherFramed.setCamoState(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
      }
    }
    return super.playerWillDestroy(level, pos, state, player);
  }
}
