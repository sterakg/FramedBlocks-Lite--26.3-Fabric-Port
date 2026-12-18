package com.framedblockslite.client.compat;

import com.framedblockslite.FramedBlocksLite;
import com.framedblockslite.block.FramedGlowingCubeBlock;
import com.framedblockslite.block.GlowColor;
import com.framedblockslite.block.GlowSaturation;
import com.framedblockslite.registry.ModBlocks;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Runtime Iris + Complementary Shaders (ACL) compatibility via reflection.
 * Maps each FramedGlowingCubeBlock (GLOW_COLOR, GLOW_SATURATION) state to
 * genuine vanilla ACL colored-light emitters in Iris's WorldRenderingSettings.
 */
public final class IrisCompat {
  private static final String[] IRIS_SETTINGS_CLASSES = {
      "net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings",
      "net.irisshaders.iris.shaderpack.materialmap.BlockRenderingSettings",
      "net.coderbot.iris.block_rendering.BlockRenderingSettings"
  };

  private static boolean initialized = false;
  private static Object irisSettingsInstance = null;
  private static Method getBlockStateIdsMethod = null;
  private static Method setBlockStateIdsMethod = null;
  private static Object lastPatchedMap = null;
  private static int tickCounter = 0;

  public static void onClientTick() {
    if (++tickCounter < 10) {
      return;
    }
    tickCounter = 0;

    if (!initialized) {
      initialized = true;
      discoverIris();
    }
    if (irisSettingsInstance == null || getBlockStateIdsMethod == null) {
      return;
    }

    try {
      Object rawMap = getBlockStateIdsMethod.invoke(irisSettingsInstance);
      if (rawMap == null || rawMap == lastPatchedMap) {
        return;
      }
      if (rawMap instanceof Object2IntMap<?> map) {
        @SuppressWarnings("unchecked")
        Object2IntMap<BlockState> blockStateIds = (Object2IntMap<BlockState>) map;
        Object2IntMap<BlockState> activeMap = patchBlockStateIds(blockStateIds);
        lastPatchedMap = activeMap;
      }
    } catch (Throwable t) {
      FramedBlocksLite.LOGGER.warn("Failed to patch Iris blockStateIds for Framed Glowing Cube", t);
    }
  }

  private static void discoverIris() {
    for (String className : IRIS_SETTINGS_CLASSES) {
      try {
        Class<?> clazz = Class.forName(className);
        Field instanceField = clazz.getField("INSTANCE");
        Object instance = instanceField.get(null);
        Method getter = clazz.getMethod("getBlockStateIds");
        Method setter = null;
        try {
          setter = clazz.getMethod("setBlockStateIds", Object2IntMap.class);
        } catch (NoSuchMethodException ignored) {
        }
        irisSettingsInstance = instance;
        getBlockStateIdsMethod = getter;
        setBlockStateIdsMethod = setter;
        FramedBlocksLite.LOGGER.info(
            "Detected Iris Shaders ({}) - enabling Framed Glowing Cube colored light compat",
            className
        );
        return;
      } catch (Throwable ignored) {
      }
    }
  }

  private static Object2IntMap<BlockState> patchBlockStateIds(Object2IntMap<BlockState> map) {
    int defaultReturn = map.defaultReturnValue();
    Object2IntMap<BlockState> targetMap = map;
    boolean copied = false;
    int patched = 0;

    for (GlowColor color : GlowColor.values()) {
      for (GlowSaturation sat : GlowSaturation.values()) {
        int matchedId = findMatchingShaderId(map, defaultReturn, vanillaCandidatesFor(color, sat));
        if (matchedId == defaultReturn) {
          continue;
        }
        BlockState glowingState = ModBlocks.FRAMED_GLOWING_CUBE
            .defaultBlockState()
            .setValue(FramedGlowingCubeBlock.GLOW_COLOR, color)
            .setValue(FramedGlowingCubeBlock.GLOW_SATURATION, sat);
        try {
          targetMap.put(glowingState, matchedId);
        } catch (UnsupportedOperationException e) {
          if (!copied) {
            Object2IntOpenHashMap<BlockState> mutable = new Object2IntOpenHashMap<>(map);
            mutable.defaultReturnValue(defaultReturn);
            targetMap = mutable;
            copied = true;
          }
          targetMap.put(glowingState, matchedId);
        }
        patched++;
      }
    }

    if (copied && setBlockStateIdsMethod != null) {
      try {
        setBlockStateIdsMethod.invoke(irisSettingsInstance, targetMap);
      } catch (Throwable t) {
        FramedBlocksLite.LOGGER.warn("Failed to invoke Iris setBlockStateIds", t);
      }
    }

    if (patched > 0) {
      FramedBlocksLite.LOGGER.info(
          "Patched Iris/Complementary colored-light map for {} Framed Glowing Cube states (copied={})",
          patched,
          copied
      );
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.levelRenderer != null) {
        mc.levelRenderer.clearVisibleSections();
      }
    }
    return targetMap;
  }

  private static int findMatchingShaderId(
      Object2IntMap<BlockState> map,
      int defaultReturn,
      List<BlockState> candidates
  ) {
    for (BlockState candidate : candidates) {
      if (map.containsKey(candidate)) {
        int id = map.getInt(candidate);
        if (id != defaultReturn) {
          return id;
        }
      }
    }
    return defaultReturn;
  }

  private static void addBlock(List<BlockState> list, String path, boolean forceLit) {
    BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(path)).ifPresent(block -> {
      BlockState state = block.defaultBlockState();
      if (forceLit && state.hasProperty(BlockStateProperties.LIT)) {
        state = state.setValue(BlockStateProperties.LIT, true);
      }
      list.add(state);
    });
  }

  private static List<BlockState> vanillaCandidatesFor(GlowColor color, GlowSaturation sat) {
    List<BlockState> list = new ArrayList<>(5);

    if (sat == GlowSaturation.LOW && color != GlowColor.DEFAULT && color != GlowColor.WHITE && color != GlowColor.WARM_WHITE) {
      switch (color) {
        case RED -> {
          addBlock(list, "redstone_torch", true);
          addBlock(list, "magma_block", false);
          addBlock(list, "ochre_froglight", false);
        }
        case ORANGE -> {
          addBlock(list, "ochre_froglight", false);
          addBlock(list, "glowstone", false);
        }
        case YELLOW -> {
          addBlock(list, "ochre_froglight", false);
          addBlock(list, "end_rod", false);
        }
        case LIME, GREEN -> {
          addBlock(list, "sea_lantern", false);
          addBlock(list, "verdant_froglight", false);
        }
        case CYAN, LIGHT_BLUE, BLUE -> {
          addBlock(list, "sea_lantern", false);
          addBlock(list, "end_rod", false);
        }
        case PURPLE, MAGENTA, PINK -> {
          addBlock(list, "pearlescent_froglight", false);
          addBlock(list, "end_rod", false);
        }
        default -> addBlock(list, "end_rod", false);
      }
      return list;
    }

    if (sat == GlowSaturation.MEDIUM) {
      switch (color) {
        case DEFAULT, WARM_WHITE -> {
          addBlock(list, "ochre_froglight", false);
          addBlock(list, "glowstone", false);
        }
        case WHITE -> {
          addBlock(list, "end_rod", false);
          addBlock(list, "sea_lantern", false);
        }
        case RED -> {
          addBlock(list, "redstone_torch", true);
          addBlock(list, "redstone_wall_torch", true);
        }
        case ORANGE -> {
          addBlock(list, "shroomlight", false);
          addBlock(list, "jack_o_lantern", false);
        }
        case YELLOW -> {
          addBlock(list, "ochre_froglight", false);
          addBlock(list, "glowstone", false);
        }
        case LIME, GREEN -> {
          addBlock(list, "verdant_froglight", false);
        }
        case CYAN -> {
          addBlock(list, "soul_lantern", false);
          addBlock(list, "sea_lantern", false);
        }
        case LIGHT_BLUE -> {
          addBlock(list, "sea_lantern", false);
          addBlock(list, "soul_lantern", false);
        }
        case BLUE -> {
          addBlock(list, "soul_lantern", false);
          addBlock(list, "soul_fire", false);
        }
        case PURPLE -> {
          addBlock(list, "crying_obsidian", false);
          addBlock(list, "amethyst_cluster", false);
        }
        case MAGENTA -> {
          addBlock(list, "amethyst_cluster", false);
          addBlock(list, "pearlescent_froglight", false);
        }
        case PINK -> {
          addBlock(list, "pearlescent_froglight", false);
        }
      }
      return list;
    }

    // HIGH saturation: strongest / purest ACL colored lights in Complementary Shaders
    switch (color) {
      case DEFAULT, WARM_WHITE -> {
        addBlock(list, "glowstone", false);
        addBlock(list, "ochre_froglight", false);
        addBlock(list, "shroomlight", false);
      }
      case WHITE -> {
        addBlock(list, "end_rod", false);
        addBlock(list, "sea_lantern", false);
        addBlock(list, "beacon", false);
      }
      case RED -> {
        addBlock(list, "redstone_torch", true);
        addBlock(list, "redstone_wall_torch", true);
        addBlock(list, "magma_block", false);
      }
      case ORANGE -> {
        addBlock(list, "lava", false);
        addBlock(list, "shroomlight", false);
        addBlock(list, "campfire", true);
        addBlock(list, "jack_o_lantern", false);
      }
      case YELLOW -> {
        addBlock(list, "glowstone", false);
        addBlock(list, "torch", false);
        addBlock(list, "ochre_froglight", false);
      }
      case LIME, GREEN -> {
        addBlock(list, "verdant_froglight", false);
      }
      case CYAN -> {
        addBlock(list, "soul_fire", false);
        addBlock(list, "soul_lantern", false);
        addBlock(list, "soul_torch", false);
      }
      case LIGHT_BLUE -> {
        addBlock(list, "soul_lantern", false);
        addBlock(list, "soul_torch", false);
        addBlock(list, "sea_lantern", false);
      }
      case BLUE -> {
        addBlock(list, "soul_fire", false);
        addBlock(list, "soul_campfire", true);
        addBlock(list, "soul_lantern", false);
      }
      case PURPLE -> {
        addBlock(list, "nether_portal", false);
        addBlock(list, "crying_obsidian", false);
        addBlock(list, "amethyst_cluster", false);
      }
      case MAGENTA -> {
        addBlock(list, "nether_portal", false);
        addBlock(list, "amethyst_cluster", false);
        addBlock(list, "pearlescent_froglight", false);
      }
      case PINK -> {
        addBlock(list, "pearlescent_froglight", false);
        addBlock(list, "amethyst_cluster", false);
      }
    }
    return list;
  }

  private IrisCompat() {
  }
}
