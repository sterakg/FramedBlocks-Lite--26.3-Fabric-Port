package com.framedblockslite.client;

import com.framedblockslite.block.FramedBlock;
import com.framedblockslite.block.FramedDoubleBlock;
import com.framedblockslite.block.FramedGlowingCubeBlock;
import com.framedblockslite.block.entity.FramedBlockEntity.FramedRenderData;
import com.framedblockslite.block.entity.FramedDoubleBlockEntity.DoubleCamoData;
import com.framedblockslite.client.compat.IrisCompat;
import com.framedblockslite.client.render.FramedCamoBlockStateModel;
import com.framedblockslite.client.render.FramedDoubleBlockStateModel;
import com.framedblockslite.client.screen.GlowingCubeColorScreen;
import com.framedblockslite.registry.ModBlocks;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockTintsFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class FramedBlocksLiteClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    FramedGlowingCubeBlock.setClientScreenOpener((pos, currentRgb) ->
        Minecraft.getInstance().gui.setScreen(new GlowingCubeColorScreen(pos, currentRgb))
    );

    ClientTickEvents.END_CLIENT_TICK.register(client -> IrisCompat.onClientTick());

    ModelLoadingPlugin.register(context -> {
      context.modifyBlockModelAfterBake().register((model, ctx) -> {
        Block block = ctx.state().getBlock();
        if (block instanceof FramedDoubleBlock) {
          return new FramedDoubleBlockStateModel(model);
        }
        if (block instanceof FramedBlock) {
          return new FramedCamoBlockStateModel(model);
        }
        return model;
      });
    });

    BlockColorRegistry.register((state, blockView, pos, outTints) -> {
      if (blockView == null || pos == null) {
        return;
      }
      Object data = blockView.getBlockEntityRenderData(pos);
      BlockState camoState = null;
      if (data instanceof FramedRenderData renderData) {
        camoState = renderData.camoState();
      } else if (data instanceof BlockState bs) {
        camoState = bs;
      }
      if (camoState != null && !camoState.isAir()) {
        BlockTintsFactory camoFactory = BlockColorRegistry.getFactory(camoState);
        if (camoFactory != null) {
          camoFactory.collect(camoState, blockView, pos, outTints);
        }
      }
    }, ModBlocks.getAllFramedBlocks().toArray(Block[]::new));

    BlockColorRegistry.register((state, blockView, pos, outTints) -> {
      if (blockView == null || pos == null) {
        return;
      }
      Object raw = blockView.getBlockEntityRenderData(pos);
      if (!(raw instanceof DoubleCamoData data)) {
        return;
      }
      if (!data.frontCamo().isAir()) {
        BlockTintsFactory frontFactory = BlockColorRegistry.getFactory(data.frontCamo());
        if (frontFactory != null) {
          frontFactory.collect(data.frontCamo(), blockView, pos, outTints);
        }
      }
      if (!data.backCamo().isAir()) {
        BlockTintsFactory backFactory = BlockColorRegistry.getFactory(data.backCamo());
        if (backFactory != null) {
          IntArrayList backTints = new IntArrayList();
          backFactory.collect(data.backCamo(), blockView, pos, backTints);
          if (!backTints.isEmpty()) {
            while (outTints.size() < FramedDoubleBlockStateModel.BACK_TINT_OFFSET) {
              outTints.add(-1);
            }
            outTints.addAll(backTints);
          }
        }
      }
    }, ModBlocks.FRAMED_DOUBLE_BLOCK);
  }
}
