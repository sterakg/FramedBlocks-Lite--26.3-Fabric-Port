package com.framedblockslite.block.entity;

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

public class FramedDoubleBlockEntity extends BlockEntity implements RenderDataBlockEntity {
  private static final String TAG_FRONT = "front_camo";
  private static final String TAG_BACK = "back_camo";

  private BlockState frontCamo = Blocks.AIR.defaultBlockState();
  private BlockState backCamo = Blocks.AIR.defaultBlockState();

  public FramedDoubleBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlocks.FRAMED_DOUBLE_BLOCK_ENTITY, pos, state);
  }

  public BlockState getFrontCamo() {
    return this.frontCamo;
  }

  public BlockState getBackCamo() {
    return this.backCamo;
  }

  public BlockState getCamo(boolean front) {
    return front ? this.frontCamo : this.backCamo;
  }

  public boolean hasCamo(boolean front) {
    return !this.getCamo(front).isAir();
  }

  public void setCamo(boolean front, BlockState newCamo) {
    BlockState normalized = newCamo == null ? Blocks.AIR.defaultBlockState() : newCamo;
    if (front) {
      if (this.frontCamo.equals(normalized)) return;
      this.frontCamo = normalized;
    } else {
      if (this.backCamo.equals(normalized)) return;
      this.backCamo = normalized;
    }
    this.setChanged();
    if (this.level != null) {
      BlockState selfState = this.getBlockState();
      this.level.sendBlockUpdated(this.worldPosition, selfState, selfState, Block.UPDATE_ALL_IMMEDIATE);
      this.level.getChunkSource().getLightEngine().checkBlock(this.worldPosition);
    }
  }

  @Override
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!this.frontCamo.isAir()) {
      output.store(TAG_FRONT, BlockState.CODEC, this.frontCamo);
    }
    if (!this.backCamo.isAir()) {
      output.store(TAG_BACK, BlockState.CODEC, this.backCamo);
    }
  }

  @Override
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.frontCamo = input.read(TAG_FRONT, BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
    this.backCamo = input.read(TAG_BACK, BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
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
  public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public @Nullable Object getRenderData() {
    if (this.frontCamo.isAir() && this.backCamo.isAir()) {
      return null;
    }
    return new DoubleCamoData(this.frontCamo, this.backCamo);
  }

  public record DoubleCamoData(BlockState frontCamo, BlockState backCamo) {
  }
}
