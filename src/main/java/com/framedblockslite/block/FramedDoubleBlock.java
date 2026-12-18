package com.framedblockslite.block;

import com.framedblockslite.block.entity.FramedDoubleBlockEntity;
import com.framedblockslite.item.FramedHammerItem;
import com.framedblockslite.item.FramedWrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class FramedDoubleBlock extends Block implements EntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

  public FramedDoubleBlock(Properties properties) {
    super(properties);
    this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    // Adapts to looking forward, up, or down: front faces the player
    return this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation(state.getValue(FACING)));
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new FramedDoubleBlockEntity(pos, state);
  }

  private static boolean isFrontHit(BlockState state, BlockPos pos, BlockHitResult hit) {
    Direction facing = state.getValue(FACING);
    Direction hitFace = hit.getDirection();
    if (hitFace == facing) {
      return true;
    }
    if (hitFace == facing.getOpposite()) {
      return false;
    }
    Vec3 loc = hit.getLocation();
    double local = switch (facing.getAxis()) {
      case X -> loc.x - pos.getX();
      case Y -> loc.y - pos.getY();
      case Z -> loc.z - pos.getZ();
    };
    return facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? local >= 0.5 : local <= 0.5;
  }

  private static Direction nextDirection(Direction dir) {
    Direction[] all = Direction.values();
    return all[(dir.ordinal() + 1) % all.length];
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
    if (stack.getItem() instanceof FramedWrenchItem) {
      if (!level.isClientSide()) {
        level.setBlock(pos, state.setValue(FACING, nextDirection(state.getValue(FACING))), Block.UPDATE_ALL);
      }
      return InteractionResult.SUCCESS;
    }

    BlockEntity be = level.getBlockEntity(pos);
    if (!(be instanceof FramedDoubleBlockEntity doubleBe)) {
      return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    boolean front = isFrontHit(state, pos, hit);

    if (stack.getItem() instanceof FramedHammerItem) {
      boolean targetSide = doubleBe.hasCamo(front) ? front : !front;
      if (doubleBe.hasCamo(targetSide)) {
        if (!level.isClientSide()) {
          BlockState oldCamo = doubleBe.getCamo(targetSide);
          doubleBe.setCamo(targetSide, Blocks.AIR.defaultBlockState());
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
      if (!(camoBlock instanceof FramedDoubleBlock) && FramedBlock.isValidCamo(camoState, level, pos)) {
        if (doubleBe.getCamo(front).equals(camoState)) {
          return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
          BlockState oldCamo = doubleBe.getCamo(front);
          doubleBe.setCamo(front, camoState);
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

  @Override
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (!level.isClientSide() && !player.hasInfiniteMaterials()) {
      BlockEntity be = level.getBlockEntity(pos);
      if (be instanceof FramedDoubleBlockEntity doubleBe) {
        for (boolean front : new boolean[]{true, false}) {
          if (doubleBe.hasCamo(front)) {
            ItemStack drop = new ItemStack(doubleBe.getCamo(front).getBlock());
            if (!drop.isEmpty()) {
              Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
            }
            doubleBe.setCamo(front, Blocks.AIR.defaultBlockState());
          }
        }
      }
    }
    return super.playerWillDestroy(level, pos, state, player);
  }
}
