package com.framedblockslite.network;

import com.framedblockslite.block.FramedGlowingCubeBlock;
import com.framedblockslite.block.entity.FramedBlockEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ModNetworking {
  public static void initialize() {
    PayloadTypeRegistry.serverboundPlay().register(SetGlowColorPayload.TYPE, SetGlowColorPayload.STREAM_CODEC);

    ServerPlayNetworking.registerGlobalReceiver(SetGlowColorPayload.TYPE, (payload, context) -> {
      ServerPlayer player = context.player();
      BlockPos pos = payload.pos();
      int rgb = payload.rgb();

      context.server().execute(() -> {
        Level level = player.level();
        if (!level.isLoaded(pos)) {
          return;
        }
        if (player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0) {
          return;
        }
        if (!(level.getBlockState(pos).getBlock() instanceof FramedGlowingCubeBlock)) {
          return;
        }
        if (level.getBlockEntity(pos) instanceof FramedBlockEntity framedBe) {
          framedBe.setGlowColor(rgb);
        }
      });
    });
  }

  private ModNetworking() {
  }
}
