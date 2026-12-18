package com.framedblockslite.block.copycat;

import com.framedblockslite.block.FramedBlock;
import com.framedblockslite.block.FramedShapes;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CopycatSliceBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock, FramedBlock {
  public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
  public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

  public enum Mode { EDGE, CORNER }

  private final Mode mode;

  public CopycatSliceBlock(Properties properties, Mode mode) {
    super(properties);
    this.mode = mode;
    this.registerDefaultState(
        this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(HALF, Half.BOTTOM)
            .setValue(LAYERS, 1)
            .setValue(WATERLOGGED, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, HALF, LAYERS, WATERLOGGED);
  }

  @Override
  public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    return !context.isSecondaryUseActive()
        && context.getItemInHand().is(this.asItem())
        && state.getValue(LAYERS) < 8;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    BlockState existing = context.getLevel().getBlockState(pos);
    if (existing.is(this)) {
      return existing.setValue(LAYERS, Math.min(8, existing.getValue(LAYERS) + 1));
    }
    Direction clickedFace = context.getClickedFace();
    Half half = (clickedFace == Direction.DOWN
        || (clickedFace != Direction.UP && context.getClickLocation().y - pos.getY() > 0.5))
        ? Half.TOP : Half.BOTTOM;
    FluidState fluid = context.getLevel().getFluidState(pos);
    return this.defaultBlockState()
        .setValue(FACING, context.getHorizontalDirection())
        .setValue(HALF, half)
        .setValue(LAYERS, 1)
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    int s = state.getValue(LAYERS) * 2;
    VoxelShape base = this.mode == Mode.EDGE
        ? Block.box(0, 0, 0, 16, s, s)
        : Block.box(0, 0, 0, s, s, s);
    return FramedShapes.orient(base, state.getValue(FACING), state.getValue(HALF) == Half.TOP);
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
