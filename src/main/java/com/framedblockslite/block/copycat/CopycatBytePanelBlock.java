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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CopycatBytePanelBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock, FramedBlock {
  public static final BooleanProperty BOTTOM_LEFT = BooleanProperty.create("bottom_left");
  public static final BooleanProperty BOTTOM_RIGHT = BooleanProperty.create("bottom_right");
  public static final BooleanProperty TOP_LEFT = BooleanProperty.create("top_left");
  public static final BooleanProperty TOP_RIGHT = BooleanProperty.create("top_right");
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

  private static final VoxelShape Q_BL = Block.box(0, 0, 0, 8, 8, 2);
  private static final VoxelShape Q_BR = Block.box(8, 0, 0, 16, 8, 2);
  private static final VoxelShape Q_TL = Block.box(0, 8, 0, 8, 16, 2);
  private static final VoxelShape Q_TR = Block.box(8, 8, 0, 16, 16, 2);

  public CopycatBytePanelBlock(Properties properties) {
    super(properties);
    this.registerDefaultState(
        this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(BOTTOM_LEFT, false).setValue(BOTTOM_RIGHT, false)
            .setValue(TOP_LEFT, false).setValue(TOP_RIGHT, false)
            .setValue(WATERLOGGED, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, BOTTOM_LEFT, BOTTOM_RIGHT, TOP_LEFT, TOP_RIGHT, WATERLOGGED);
  }

  private static BooleanProperty getQuadrant(Direction facing, BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    Vec3 hit = context.getClickLocation();
    double ly = hit.y - pos.getY();
    double lx = switch (facing) {
      case SOUTH -> 1.0 - (hit.x - pos.getX());
      case EAST -> hit.z - pos.getZ();
      case WEST -> 1.0 - (hit.z - pos.getZ());
      default -> hit.x - pos.getX();
    };
    boolean top = ly >= 0.5;
    boolean right = lx >= 0.5;
    if (top) return right ? TOP_RIGHT : TOP_LEFT;
    return right ? BOTTOM_RIGHT : BOTTOM_LEFT;
  }

  @Override
  public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem())) {
      BooleanProperty q = getQuadrant(state.getValue(FACING), context);
      return !state.getValue(q);
    }
    return false;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    BlockState existing = context.getLevel().getBlockState(pos);
    if (existing.is(this)) {
      BooleanProperty q = getQuadrant(existing.getValue(FACING), context);
      return existing.setValue(q, true);
    }
    Direction facing = context.getHorizontalDirection();
    BooleanProperty q = getQuadrant(facing, context);
    FluidState fluid = context.getLevel().getFluidState(pos);
    return this.defaultBlockState()
        .setValue(FACING, facing)
        .setValue(q, true)
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    VoxelShape shape = Shapes.empty();
    if (state.getValue(BOTTOM_LEFT)) shape = Shapes.or(shape, Q_BL);
    if (state.getValue(BOTTOM_RIGHT)) shape = Shapes.or(shape, Q_BR);
    if (state.getValue(TOP_LEFT)) shape = Shapes.or(shape, Q_TL);
    if (state.getValue(TOP_RIGHT)) shape = Shapes.or(shape, Q_TR);
    if (shape.isEmpty()) shape = Q_BL;
    return FramedShapes.rotateHorizontal(shape, state.getValue(FACING));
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
