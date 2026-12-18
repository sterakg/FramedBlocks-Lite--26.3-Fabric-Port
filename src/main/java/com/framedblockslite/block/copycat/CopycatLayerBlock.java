package com.framedblockslite.block.copycat;

import com.framedblockslite.block.FramedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CopycatLayerBlock extends Block implements SimpleWaterloggedBlock, FramedBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
  public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

  public CopycatLayerBlock(Properties properties) {
    super(properties);
    this.registerDefaultState(
        this.stateDefinition.any()
            .setValue(FACING, Direction.UP)
            .setValue(LAYERS, 1)
            .setValue(WATERLOGGED, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, LAYERS, WATERLOGGED);
  }

  @Override
  public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem())) {
      return state.getValue(LAYERS) < 8 && context.getClickedFace() == state.getValue(FACING);
    }
    return false;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    BlockState existing = context.getLevel().getBlockState(pos);
    if (existing.is(this)) {
      int next = Math.min(8, existing.getValue(LAYERS) + 1);
      return existing.setValue(LAYERS, next);
    }
    FluidState fluid = context.getLevel().getFluidState(pos);
    return this.defaultBlockState()
        .setValue(FACING, context.getClickedFace())
        .setValue(LAYERS, 1)
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    int h = state.getValue(LAYERS) * 2;
    return switch (state.getValue(FACING)) {
      case DOWN -> Block.box(0, 16 - h, 0, 16, 16, 16);
      case NORTH -> Block.box(0, 0, 16 - h, 16, 16, 16);
      case SOUTH -> Block.box(0, 0, 0, 16, 16, h);
      case EAST -> Block.box(0, 0, 0, h, 16, 16);
      case WEST -> Block.box(16 - h, 0, 0, 16, 16, 16);
      default -> Block.box(0, 0, 0, 16, h, 16);
    };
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
  protected FluidState getFluidState(BlockState state) {
    return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
  }

  @Override
  protected BlockState updateShape(
      BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
      Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random
  ) {
    if (state.getValue(WATERLOGGED)) {
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
    }
    return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
  }

  @Override
  protected InteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
  ) {
    return FramedBlock.handleUseItemOn(stack, state, level, pos, player, hand, hit);
  }

  @Override
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    FramedBlock.dropCamoOnBreak(level, pos, player);
    return super.playerWillDestroy(level, pos, state, player);
  }
}
