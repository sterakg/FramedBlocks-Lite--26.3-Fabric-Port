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
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

public class CopycatBoardBlock extends Block implements SimpleWaterloggedBlock, FramedBlock {
  public static final BooleanProperty UP = BlockStateProperties.UP;
  public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
  public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
  public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
  public static final BooleanProperty EAST = BlockStateProperties.EAST;
  public static final BooleanProperty WEST = BlockStateProperties.WEST;
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = PipeBlock.PROPERTY_BY_DIRECTION;

  private static final VoxelShape SHAPE_UP = Block.box(0, 15, 0, 16, 16, 16);
  private static final VoxelShape SHAPE_DOWN = Block.box(0, 0, 0, 16, 1, 16);
  private static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 0, 16, 16, 1);
  private static final VoxelShape SHAPE_SOUTH = Block.box(0, 0, 15, 16, 16, 16);
  private static final VoxelShape SHAPE_EAST = Block.box(15, 0, 0, 16, 16, 16);
  private static final VoxelShape SHAPE_WEST = Block.box(0, 0, 0, 1, 16, 16);

  public CopycatBoardBlock(Properties properties) {
    super(properties);
    this.registerDefaultState(
        this.stateDefinition.any()
            .setValue(UP, false).setValue(DOWN, false)
            .setValue(NORTH, false).setValue(SOUTH, false)
            .setValue(EAST, false).setValue(WEST, false)
            .setValue(WATERLOGGED, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(UP, DOWN, NORTH, SOUTH, EAST, WEST, WATERLOGGED);
  }

  @Override
  public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem())) {
      Direction targetFace = context.getClickedFace().getOpposite();
      return !state.getValue(PROPERTY_BY_DIRECTION.get(targetFace));
    }
    return false;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    BlockState existing = context.getLevel().getBlockState(pos);
    Direction targetFace = context.getClickedFace().getOpposite();
    if (existing.is(this)) {
      return existing.setValue(PROPERTY_BY_DIRECTION.get(targetFace), true);
    }
    FluidState fluid = context.getLevel().getFluidState(pos);
    return this.defaultBlockState()
        .setValue(PROPERTY_BY_DIRECTION.get(targetFace), true)
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    VoxelShape shape = Shapes.empty();
    if (state.getValue(UP)) shape = Shapes.or(shape, SHAPE_UP);
    if (state.getValue(DOWN)) shape = Shapes.or(shape, SHAPE_DOWN);
    if (state.getValue(NORTH)) shape = Shapes.or(shape, SHAPE_NORTH);
    if (state.getValue(SOUTH)) shape = Shapes.or(shape, SHAPE_SOUTH);
    if (state.getValue(EAST)) shape = Shapes.or(shape, SHAPE_EAST);
    if (state.getValue(WEST)) shape = Shapes.or(shape, SHAPE_WEST);
    return shape.isEmpty() ? SHAPE_DOWN : shape;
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
