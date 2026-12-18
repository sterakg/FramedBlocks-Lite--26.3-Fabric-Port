package com.framedblockslite.client.render;

import com.framedblockslite.block.entity.FramedBlockEntity.FramedRenderData;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class FramedCamoBlockStateModel extends WrapperBlockStateModel {
  public FramedCamoBlockStateModel(BlockStateModel wrapped) {
    super(wrapped);
  }

  @Override
  public void emitQuads(
      QuadEmitter emitter,
      BlockAndTintGetter blockView,
      BlockPos pos,
      BlockState state,
      RandomSource random,
      Predicate<@Nullable Direction> cullTest
  ) {
    BlockState camoState = getCamoState(blockView, pos);
    if (camoState == null || camoState.isAir()) {
      super.emitQuads(emitter, blockView, pos, state, random, cullTest);
      return;
    }

    BlockStateModel camoModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(camoState);
    FaceAppearance fallback = new FaceAppearance(
        camoModel.particleMaterial(),
        ChunkSectionLayer.SOLID,
        -1
    );
    Map<Direction, List<FaceAppearance>> faceAppearances = resolveFaceAppearances(camoModel, random, fallback);
    BlockColors blockColors = Minecraft.getInstance().getBlockColors();

    int maxLayers = 1;
    for (List<FaceAppearance> layers : faceAppearances.values()) {
      if (layers.size() > maxLayers) {
        maxLayers = layers.size();
      }
    }

    for (int layerIdx = 0; layerIdx < maxLayers; layerIdx++) {
      final int pass = layerIdx;
      emitter.pushTransform(quad -> {
        Direction face = quad.lightFace();
        List<FaceAppearance> layers = face != null ? faceAppearances.get(face) : null;
        FaceAppearance appearance;
        if (layers != null && pass < layers.size()) {
          appearance = layers.get(pass);
        } else if (pass == 0) {
          appearance = fallback;
        } else {
          return false;
        }

        quad.materialBake(appearance.material(), MutableQuadView.BAKE_LOCK_UV);
        quad.chunkLayer(appearance.layer());
        applyBiomeTint(quad, blockColors, camoState, blockView, pos, appearance.tintIndex());
        return true;
      });

      try {
        super.emitQuads(emitter, blockView, pos, state, random, cullTest);
      } finally {
        emitter.popTransform();
      }
    }
  }

  static void applyBiomeTint(
      MutableQuadView quad,
      BlockColors blockColors,
      BlockState camoState,
      BlockAndTintGetter blockView,
      BlockPos pos,
      int tintIndex
  ) {
    if (tintIndex < 0) {
      quad.tintIndex(-1);
      return;
    }
    BlockTintSource tintSource = blockColors.getTintSource(camoState, tintIndex);
    if (tintSource != null) {
      int rgb = tintSource.colorInWorld(camoState, blockView, pos);
      int argb = 0xFF000000 | (rgb & 0xFFFFFF);
      quad.color(argb, argb, argb, argb);
      quad.tintIndex(-1);
    } else {
      quad.tintIndex(tintIndex);
    }
  }

  @Override
  public Material.Baked particleMaterial(BlockAndTintGetter blockView, BlockPos pos, BlockState state) {
    BlockState camoState = getCamoState(blockView, pos);
    if (camoState != null && !camoState.isAir()) {
      return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(camoState);
    }
    return super.particleMaterial(blockView, pos, state);
  }

  @Override
  public @Nullable Object createGeometryKey(
      BlockAndTintGetter blockView,
      BlockPos pos,
      BlockState state,
      RandomSource random
  ) {
    BlockState camoState = getCamoState(blockView, pos);
    if (camoState == null || camoState.isAir()) {
      return super.createGeometryKey(blockView, pos, state, random);
    }
    return new CamoGeometryKey(super.createGeometryKey(blockView, pos, state, random), camoState);
  }

  private static @Nullable BlockState getCamoState(BlockAndTintGetter blockView, BlockPos pos) {
    Object data = blockView.getBlockEntityRenderData(pos);
    if (data instanceof FramedRenderData renderData) {
      return renderData.camoState();
    }
    return data instanceof BlockState camoState ? camoState : null;
  }

  private static Map<Direction, List<FaceAppearance>> resolveFaceAppearances(
      BlockStateModel camoModel,
      RandomSource random,
      FaceAppearance fallback
  ) {
    Map<Direction, List<FaceAppearance>> map = new EnumMap<>(Direction.class);
    List<BlockStateModelPart> parts = new ArrayList<>();
    camoModel.collectParts(random, parts);

    for (BlockStateModelPart part : parts) {
      for (Direction dir : Direction.values()) {
        List<BakedQuad> quads = part.getQuads(dir);
        for (BakedQuad quad : quads) {
          addAppearance(map, dir, quad);
        }
      }
      List<BakedQuad> unculled = part.getQuads(null);
      for (BakedQuad quad : unculled) {
        Direction dir = quad.direction();
        if (dir != null) {
          addAppearance(map, dir, quad);
        }
      }
    }

    for (Direction dir : Direction.values()) {
      map.computeIfAbsent(dir, d -> List.of(fallback));
    }
    return map;
  }

  private static void addAppearance(Map<Direction, List<FaceAppearance>> map, Direction dir, BakedQuad quad) {
    BakedQuad.MaterialInfo info = quad.materialInfo();
    boolean translucent = info.layer() == ChunkSectionLayer.TRANSLUCENT;
    FaceAppearance candidate = new FaceAppearance(
        new Material.Baked(info.sprite(), translucent),
        info.layer(),
        info.tintIndex()
    );
    List<FaceAppearance> list = map.computeIfAbsent(dir, d -> new ArrayList<>(2));
    for (FaceAppearance existing : list) {
      if (existing.material().sprite().equals(candidate.material().sprite())
          && existing.tintIndex() == candidate.tintIndex()) {
        return;
      }
    }
    if (list.size() < 2) {
      list.add(candidate);
    }
  }

  private record FaceAppearance(Material.Baked material, ChunkSectionLayer layer, int tintIndex) {
  }

  private record CamoGeometryKey(@Nullable Object baseKey, BlockState camoState) {
  }
}
