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

public class CopycatByteBlock extends Block implements SimpleWaterloggedBlock, FramedBlock {
  public static final BooleanProperty TOP_NE = BooleanProperty.create("top_northeast");
  public static final BooleanProperty TOP_NW = BooleanProperty.create("top_northwest");
  public static final BooleanProperty TOP_SE = BooleanProperty.create("top_southeast");
  public static final BooleanProperty TOP_SW = BooleanProperty.create("top_southwest");
  public static final BooleanProperty BOTTOM_NE = BooleanProperty.create("bottom_northeast");
  public static final BooleanProperty BOTTOM_NW = BooleanProperty.create("bottom_northwest");
  public static final BooleanProperty BOTTOM_SE = BooleanProperty.create("bottom_southeast");
  public static final BooleanProperty BOTTOM_SW = BooleanProperty.create("bottom_southwest");
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

  private static final VoxelShape S_B_NW = Block.box(0, 0, 0, 8, 8, 8);
  private static final VoxelShape S_B_NE = Block.box(8, 0, 0, 16, 8, 8);
  private static final VoxelShape S_B_SW = Block.box(0, 0, 8, 8, 8, 16);
  private static final VoxelShape S_B_SE = Block.box(8, 0, 8, 16, 8, 16);
  private static final VoxelShape S_T_NW = Block.box(0, 8, 0, 8, 16, 8);
  private static final VoxelShape S_T_NE = Block.box(8, 8, 0, 16, 16, 8);
  private static final VoxelShape S_T_SW = Block.box(0, 8, 8, 8, 16, 16);
  private static final VoxelShape S_T_SE = Block.box(8, 8, 8, 16, 16, 16);

  public CopycatByteBlock(Properties properties) {
    super(properties);
    this.registerDefaultState(
        this.stateDefinition.any()
            .setValue(TOP_NE, false).setValue(TOP_NW, false)
            .setValue(TOP_SE, false).setValue(TOP_SW, false)
            .setValue(BOTTOM_NE, false).setValue(BOTTOM_NW, false)
            .setValue(BOTTOM_SE, false).setValue(BOTTOM_SW, false)
            .setValue(WATERLOGGED, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(TOP_NE, TOP_NW, TOP_SE, TOP_SW, BOTTOM_NE, BOTTOM_NW, BOTTOM_SE, BOTTOM_SW, WATERLOGGED);
  }

  private static BooleanProperty getOctantProperty(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    Vec3 hit = context.getClickLocation();
    Direction face = context.getClickedFace();
    double lx = hit.x - pos.getX() + face.getStepX() * 0.01;
    double ly = hit.y - pos.getY() + face.getStepY() * 0.01;
    double lz = hit.z - pos.getZ() + face.getStepZ() * 0.01;
    boolean top = ly >= 0.5;
    boolean east = lx >= 0.5;
    boolean south = lz >= 0.5;
    if (top) {
      if (east) return south ? TOP_SE : TOP_NE;
      return south ? TOP_SW : TOP_NW;
    } else {
      if (east) return south ? BOTTOM_SE : BOTTOM_NE;
      return south ? BOTTOM_SW : BOTTOM_NW;
    }
  }

  @Override
  public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem())) {
      BooleanProperty prop = getOctantProperty(context);
      return !state.getValue(prop);
    }
    return false;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    BlockState existing = context.getLevel().getBlockState(pos);
    BooleanProperty prop = getOctantProperty(context);
    if (existing.is(this)) {
      return existing.setValue(prop, true);
    }
    FluidState fluid = context.getLevel().getFluidState(pos);
    return this.defaultBlockState()
        .setValue(prop, true)
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    VoxelShape shape = Shapes.empty();
    if (state.getValue(BOTTOM_NW)) shape = Shapes.or(shape, S_B_NW);
    if (state.getValue(BOTTOM_NE)) shape = Shapes.or(shape, S_B_NE);
    if (state.getValue(BOTTOM_SW)) shape = Shapes.or(shape, S_B_SW);
    if (state.getValue(BOTTOM_SE)) shape = Shapes.or(shape, S_B_SE);
    if (state.getValue(TOP_NW)) shape = Shapes.or(shape, S_T_NW);
    if (state.getValue(TOP_NE)) shape = Shapes.or(shape, S_T_NE);
    if (state.getValue(TOP_SW)) shape = Shapes.or(shape, S_T_SW);
    if (state.getValue(TOP_SE)) shape = Shapes.or(shape, S_T_SE);
    return shape.isEmpty() ? S_B_NW : shape;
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
