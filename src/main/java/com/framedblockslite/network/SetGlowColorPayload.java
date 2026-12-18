package com.framedblockslite.network;

import com.framedblockslite.FramedBlocksLite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SetGlowColorPayload(BlockPos pos, int rgb) implements CustomPacketPayload {
  public static final Type<SetGlowColorPayload> TYPE = new Type<>(
      Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, "set_glow_color")
  );

  public static final StreamCodec<RegistryFriendlyByteBuf, SetGlowColorPayload> STREAM_CODEC =
      StreamCodec.composite(
          BlockPos.STREAM_CODEC, SetGlowColorPayload::pos,
          ByteBufCodecs.VAR_INT, SetGlowColorPayload::rgb,
          SetGlowColorPayload::new
      );

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
