package com.framedblockslite.block;

import com.framedblockslite.block.entity.FramedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiConsumer;

public class FramedGlowingCubeBlock extends FramedCubeBlock {
  public static final EnumProperty<GlowColor> GLOW_COLOR = EnumProperty.create("glow_color", GlowColor.class);
  public static final EnumProperty<GlowSaturation> GLOW_SATURATION = EnumProperty.create("glow_saturation", GlowSaturation.class);

  private static BiConsumer<BlockPos, Integer> clientScreenOpener = (pos, rgb) -> {};

  public FramedGlowingCubeBlock(Properties properties) {
    super(properties);
    this.registerDefaultState(this.stateDefinition.any()
        .setValue(GLOW_COLOR, GlowColor.DEFAULT)
        .setValue(GLOW_SATURATION, GlowSaturation.HIGH));
  }

  public static void setClientScreenOpener(BiConsumer<BlockPos, Integer> opener) {
    clientScreenOpener = opener != null ? opener : (pos, rgb) -> {};
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(GLOW_COLOR, GLOW_SATURATION);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      BlockHitResult hit
  ) {
    if (!player.isShiftKeyDown()) {
      if (level.isClientSide()) {
        int currentColor = -1;
        if (level.getBlockEntity(pos) instanceof FramedBlockEntity framedBe) {
          currentColor = framedBe.getGlowColor();
        }
        clientScreenOpener.accept(pos, currentColor);
      }
      return InteractionResult.SUCCESS;
    }
    return super.useWithoutItem(state, level, pos, player, hit);
  }
}
