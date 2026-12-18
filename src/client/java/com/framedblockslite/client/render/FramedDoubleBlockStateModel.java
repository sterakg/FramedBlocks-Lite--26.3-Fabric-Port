package com.framedblockslite.client.render;

import com.framedblockslite.block.FramedDoubleBlock;
import com.framedblockslite.block.entity.FramedDoubleBlockEntity.DoubleCamoData;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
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

public class FramedDoubleBlockStateModel extends WrapperBlockStateModel {
  public static final int BACK_TINT_OFFSET = 16;

  public FramedDoubleBlockStateModel(BlockStateModel wrapped) {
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
    DoubleCamoData data = getDoubleData(blockView, pos);
    if (data == null || (data.frontCamo().isAir() && data.backCamo().isAir())) {
      super.emitQuads(emitter, blockView, pos, state, random, cullTest);
      return;
    }

    Direction facing = state.getValue(FramedDoubleBlock.FACING);
    Map<Direction, List<FaceAppearance>> frontMap = !data.frontCamo().isAir()
        ? resolveFaces(data.frontCamo(), random) : null;
    Map<Direction, List<FaceAppearance>> backMap = !data.backCamo().isAir()
        ? resolveFaces(data.backCamo(), random) : null;
    BlockColors blockColors = Minecraft.getInstance().getBlockColors();

    int maxLayers = 1;
    if (frontMap != null) {
      for (List<FaceAppearance> layers : frontMap.values()) {
        if (layers.size() > maxLayers) maxLayers = layers.size();
      }
    }
    if (backMap != null) {
      for (List<FaceAppearance> layers : backMap.values()) {
        if (layers.size() > maxLayers) maxLayers = layers.size();
      }
    }

    for (int layerIdx = 0; layerIdx < maxLayers; layerIdx++) {
      final int pass = layerIdx;
      emitter.pushTransform(quad -> {
        float sum = 0.0F;
        for (int i = 0; i < 4; i++) {
          sum += switch (facing.getAxis()) {
            case X -> quad.x(i);
            case Y -> quad.y(i);
            case Z -> quad.z(i);
          };
        }
        float center = sum * 0.25F;
        boolean isFront = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE
            ? center >= 0.5F
            : center <= 0.5F;

        Map<Direction, List<FaceAppearance>> map = isFront ? frontMap : backMap;
        BlockState camoState = isFront ? data.frontCamo() : data.backCamo();
        if (map == null) {
          return pass == 0;
        }

        Direction face = quad.lightFace();
        List<FaceAppearance> layers = face != null ? map.get(face) : map.get(Direction.UP);
        if (layers == null || pass >= layers.size()) {
          return false;
        }

        FaceAppearance appearance = layers.get(pass);
        quad.materialBake(appearance.material(), MutableQuadView.BAKE_LOCK_UV);
        quad.chunkLayer(appearance.layer());
        FramedCamoBlockStateModel.applyBiomeTint(quad, blockColors, camoState, blockView, pos, appearance.tintIndex());
        return true;
      });

      try {
        super.emitQuads(emitter, blockView, pos, state, random, cullTest);
      } finally {
        emitter.popTransform();
      }
    }
  }

  @Override
  public Material.Baked particleMaterial(BlockAndTintGetter blockView, BlockPos pos, BlockState state) {
    DoubleCamoData data = getDoubleData(blockView, pos);
    if (data != null) {
      BlockState primary = !data.frontCamo().isAir() ? data.frontCamo() : data.backCamo();
      if (!primary.isAir()) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(primary);
      }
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
    DoubleCamoData data = getDoubleData(blockView, pos);
    if (data == null) {
      return super.createGeometryKey(blockView, pos, state, random);
    }
    return new DoubleGeometryKey(super.createGeometryKey(blockView, pos, state, random), data);
  }

  private static @Nullable DoubleCamoData getDoubleData(BlockAndTintGetter blockView, BlockPos pos) {
    Object raw = blockView.getBlockEntityRenderData(pos);
    return raw instanceof DoubleCamoData data ? data : null;
  }

  private static Map<Direction, List<FaceAppearance>> resolveFaces(BlockState camoState, RandomSource random) {
    BlockStateModel camoModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(camoState);
    FaceAppearance fallback = new FaceAppearance(camoModel.particleMaterial(), ChunkSectionLayer.SOLID, -1);
    Map<Direction, List<FaceAppearance>> map = new EnumMap<>(Direction.class);
    List<BlockStateModelPart> parts = new ArrayList<>();
    camoModel.collectParts(random, parts);

    for (BlockStateModelPart part : parts) {
      for (Direction dir : Direction.values()) {
        for (BakedQuad quad : part.getQuads(dir)) {
          addAppearance(map, dir, quad);
        }
      }
      for (BakedQuad quad : part.getQuads(null)) {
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

  private record DoubleGeometryKey(@Nullable Object baseKey, DoubleCamoData data) {
  }
}
