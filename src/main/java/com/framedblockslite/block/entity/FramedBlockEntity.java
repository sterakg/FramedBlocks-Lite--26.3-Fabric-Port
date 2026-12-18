package com.framedblockslite.block.entity;

import com.framedblockslite.block.FramedGlowingCubeBlock;
import com.framedblockslite.block.GlowColor;
import com.framedblockslite.block.GlowSaturation;
import com.framedblockslite.registry.ModBlocks;
import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public class FramedBlockEntity extends BlockEntity implements RenderDataBlockEntity {
  private static final String TAG_CAMO = "camo";
  private static final String TAG_GLOW_COLOR = "glow_color";

  private BlockState camoState = Blocks.AIR.defaultBlockState();
  private int glowColor = -1;

  public FramedBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlocks.FRAMED_BLOCK_ENTITY, pos, state);
  }

  public BlockState getCamoState() {
    return this.camoState;
  }

  public boolean hasCamo() {
    return !this.camoState.isAir();
  }

  public int getGlowColor() {
    return this.glowColor;
  }

  public boolean hasGlowColor() {
    return this.glowColor >= 0;
  }

  public void setCamoState(BlockState newCamo) {
    BlockState normalized = newCamo == null ? Blocks.AIR.defaultBlockState() : newCamo;
    if (this.camoState.equals(normalized)) {
      return;
    }
    this.camoState = normalized;
    this.setChanged();
    if (this.level != null) {
      BlockState selfState = this.getBlockState();
      this.level.sendBlockUpdated(this.worldPosition, selfState, selfState, Block.UPDATE_ALL_IMMEDIATE);
      this.level.getChunkSource().getLightEngine().checkBlock(this.worldPosition);
    }
  }

  public void setGlowColor(int rgb) {
    int normalized = rgb < 0 ? -1 : (rgb & 0xFFFFFF);
    if (this.glowColor == normalized) {
      return;
    }
    this.glowColor = normalized;
    this.setChanged();
    if (this.level != null) {
      BlockState selfState = this.getBlockState();
      if (selfState.getBlock() instanceof FramedGlowingCubeBlock) {
        GlowColor shaderColor = GlowColor.nearest(normalized);
        GlowSaturation shaderSat = GlowSaturation.fromRgb(normalized);
        if (selfState.getValue(FramedGlowingCubeBlock.GLOW_COLOR) != shaderColor
            || selfState.getValue(FramedGlowingCubeBlock.GLOW_SATURATION) != shaderSat) {
          BlockState updated = selfState
              .setValue(FramedGlowingCubeBlock.GLOW_COLOR, shaderColor)
              .setValue(FramedGlowingCubeBlock.GLOW_SATURATION, shaderSat);
          this.level.setBlock(this.worldPosition, updated, Block.UPDATE_ALL);
          selfState = updated;
        }
      }
      this.level.sendBlockUpdated(this.worldPosition, selfState, selfState, Block.UPDATE_ALL_IMMEDIATE);
      this.level.getChunkSource().getLightEngine().checkBlock(this.worldPosition);
    }
  }

  @Override
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!this.camoState.isAir()) {
      output.store(TAG_CAMO, BlockState.CODEC, this.camoState);
    }
    if (this.glowColor >= 0) {
      output.putInt(TAG_GLOW_COLOR, this.glowColor);
    }
  }

  @Override
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.camoState = input.read(TAG_CAMO, BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
    this.glowColor = input.getIntOr(TAG_GLOW_COLOR, -1);
    if (this.level != null && this.level.isClientSide()) {
      BlockState selfState = this.getBlockState();
      this.level.sendBlockUpdated(this.worldPosition, selfState, selfState, Block.UPDATE_IMMEDIATE);
    }
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return this.saveWithoutMetadata(registries);
  }

  @Override
  @Nullable
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public @Nullable Object getRenderData() {
    if (this.hasGlowColor()) {
      return new FramedRenderData(this.camoState, this.glowColor);
    }
    return this.hasCamo() ? this.camoState : null;
  }

  public record FramedRenderData(BlockState camoState, int glowColor) {
  }
}
