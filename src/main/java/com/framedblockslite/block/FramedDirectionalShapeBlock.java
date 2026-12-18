package com.framedblockslite.block;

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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;

public class FramedDirectionalShapeBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock, FramedBlock {
  public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

  private final VoxelShape[] shapes; // [0..3] = bottom N,S,E,W; [4..7] = top N,S,E,W

  public FramedDirectionalShapeBlock(Properties properties, BiFunction<Direction, Boolean, VoxelShape> shapeFactory) {
    super(properties);
    this.shapes = new VoxelShape[]{
        shapeFactory.apply(Direction.NORTH, false),
        shapeFactory.apply(Direction.SOUTH, false),
        shapeFactory.apply(Direction.EAST, false),
        shapeFactory.apply(Direction.WEST, false),
        shapeFactory.apply(Direction.NORTH, true),
        shapeFactory.apply(Direction.SOUTH, true),
        shapeFactory.apply(Direction.EAST, true),
        shapeFactory.apply(Direction.WEST, true)
    };
    this.registerDefaultState(
        this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(HALF, Half.BOTTOM)
            .setValue(WATERLOGGED, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, HALF, WATERLOGGED);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction clickedFace = context.getClickedFace();
    BlockPos pos = context.getClickedPos();
    FluidState fluid = context.getLevel().getFluidState(pos);
    Half half = (clickedFace == Direction.DOWN
        || (clickedFace != Direction.UP && context.getClickLocation().y - pos.getY() > 0.5))
        ? Half.TOP : Half.BOTTOM;
    return this.defaultBlockState()
        .setValue(FACING, context.getHorizontalDirection())
        .setValue(HALF, half)
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    int offset = state.getValue(HALF) == Half.TOP ? 4 : 0;
    return switch (state.getValue(FACING)) {
      case SOUTH -> this.shapes[offset + 1];
      case EAST -> this.shapes[offset + 2];
      case WEST -> this.shapes[offset + 3];
      default -> this.shapes[offset];
    };
  }

  @Override
  protected FluidState getFluidState(BlockState state) {
    return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
  }

  @Override
  protected BlockState updateShape(
      BlockState state,
      LevelReader level,
      ScheduledTickAccess ticks,
      BlockPos pos,
      Direction direction,
      BlockPos neighborPos,
      BlockState neighborState,
      RandomSource random
  ) {
    if (state.getValue(WATERLOGGED)) {
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
    }
    return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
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
    return FramedBlock.handleUseItemOn(stack, state, level, pos, player, hand, hit);
  }

  @Override
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    FramedBlock.dropCamoOnBreak(level, pos, player);
    return super.playerWillDestroy(level, pos, state, player);
  }
}
