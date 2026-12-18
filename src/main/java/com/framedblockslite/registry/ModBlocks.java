package com.framedblockslite.registry;

import com.framedblockslite.FramedBlocksLite;
import com.framedblockslite.block.*;
import com.framedblockslite.block.copycat.*;
import com.framedblockslite.block.entity.FramedBlockEntity;
import com.framedblockslite.block.entity.FramedDoubleBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class ModBlocks {
  private static final List<Block> ALL_FRAMED_BLOCKS = new ArrayList<>();

  // Core cubes & functional cubes
  public static final Block FRAMED_CUBE = register("framed_cube", FramedCubeBlock::new, baseProps());
  public static final Block FRAMED_DOUBLE_BLOCK = registerStandalone("framed_double_block", FramedDoubleBlock::new, baseProps());
  public static final Block FRAMED_GLOWING_CUBE = register(
      "framed_glowing_cube", FramedGlowingCubeBlock::new, baseProps().lightLevel(s -> 15));
  public static final Block FRAMED_REDSTONE_BLOCK = register(
      "framed_redstone_block", FramedRedstoneBlock::new, baseProps());

  // Retained FramedBlocks shapes
  public static final Block FRAMED_SLAB = register("framed_slab", FramedSlabBlock::new, baseProps());
  public static final Block FRAMED_SLAB_EDGE = register(
      "framed_slab_edge", p -> new FramedDirectionalShapeBlock(p, FramedShapes::slabEdge), baseProps());
  public static final Block FRAMED_CENTERED_SLAB = register(
      "framed_centered_slab", p -> new FramedSimpleShapeBlock(p, Block.box(0, 4, 0, 16, 12, 16)), baseProps());

  public static final Block FRAMED_STAIRS = register(
      "framed_stairs", p -> new FramedStairsBlock(FRAMED_CUBE.defaultBlockState(), p), baseProps());
  public static final Block FRAMED_VERTICAL_STAIRS = register(
      "framed_vertical_stairs", p -> new FramedHorizontalShapeBlock(p, FramedShapes::verticalStairs), baseProps());
  public static final Block FRAMED_HALF_STAIRS = register(
      "framed_half_stairs", p -> new FramedDirectionalShapeBlock(p, FramedShapes::halfStairs), baseProps());

  public static final Block FRAMED_PANEL = register("framed_panel", FramedPanelBlock::new, baseProps());
  public static final Block FRAMED_CENTERED_PANEL = register("framed_centered_panel", FramedCenteredPanelBlock::new, baseProps());
  public static final Block FRAMED_PILLAR = register("framed_pillar", FramedPillarBlock::new, baseProps());
  public static final Block FRAMED_CORNER_PILLAR = register(
      "framed_corner_pillar", p -> new FramedHorizontalShapeBlock(p, FramedShapes::cornerPillar), baseProps());
  public static final Block FRAMED_WALL_BOARD = register(
      "framed_wall_board", p -> new FramedHorizontalShapeBlock(p, FramedShapes::wallBoard), baseProps());

  public static final Block FRAMED_DOOR = registerWithItem(
      "framed_door", FramedDoorBlock::new, baseProps(), DoubleHighBlockItem::new);
  public static final Block FRAMED_TRAPDOOR = register("framed_trapdoor", FramedTrapdoorBlock::new, baseProps());
  public static final Block FRAMED_FENCE = register("framed_fence", FramedFenceBlock::new, baseProps());
  public static final Block FRAMED_FENCE_GATE = register("framed_fence_gate", FramedFenceGateBlock::new, baseProps());
  public static final Block FRAMED_WALL = register("framed_wall", FramedWallBlock::new, baseProps());
  public static final Block FRAMED_PANE = register("framed_pane", FramedPaneBlock::new, baseProps());
  public static final Block FRAMED_HORIZONTAL_PANE = register(
      "framed_horizontal_pane", p -> new FramedSimpleShapeBlock(p, Block.box(0, 7, 0, 16, 9, 16)), baseProps());
  public static final Block FRAMED_BARS = register("framed_bars", FramedPaneBlock::new, baseProps());
  public static final Block FRAMED_LADDER = register("framed_ladder", FramedLadderBlock::new, baseProps().noCollision());

  public static final Block FRAMED_BUTTON = register("framed_button", FramedButtonBlock::new, baseProps().noCollision());
  public static final Block FRAMED_PRESSURE_PLATE = register(
      "framed_pressure_plate", FramedPressurePlateBlock::new, baseProps().noCollision());
  public static final Block FRAMED_LEVER = register("framed_lever", FramedLeverBlock::new, baseProps().noCollision());

  // === Copycats+ Blocks ===
  public static final Block COPYCAT_BOARD = register("copycat_board", CopycatBoardBlock::new, baseProps());
  public static final Block COPYCAT_BYTE = register("copycat_byte", CopycatByteBlock::new, baseProps());
  public static final Block COPYCAT_BYTE_PANEL = register("copycat_byte_panel", CopycatBytePanelBlock::new, baseProps());
  public static final Block COPYCAT_LAYER = register("copycat_layer", CopycatLayerBlock::new, baseProps());
  public static final Block COPYCAT_SLICE = register(
      "copycat_slice", p -> new CopycatSliceBlock(p, CopycatSliceBlock.Mode.EDGE), baseProps());
  public static final Block COPYCAT_VERTICAL_SLICE = register(
      "copycat_vertical_slice", CopycatVerticalSliceBlock::new, baseProps());
  public static final Block COPYCAT_CORNER_SLICE = register(
      "copycat_corner_slice", p -> new CopycatSliceBlock(p, CopycatSliceBlock.Mode.CORNER), baseProps());
  public static final Block COPYCAT_SLOPE = register("copycat_slope", CopycatSlopeBlock::new, baseProps());
  public static final Block COPYCAT_VERTICAL_SLOPE = register(
      "copycat_vertical_slope", CopycatVerticalSlopeBlock::new, baseProps());
  public static final Block COPYCAT_SLOPE_LAYER = register(
      "copycat_slope_layer", CopycatSlopeLayerBlock::new, baseProps());
  public static final Block COPYCAT_GHOST_BLOCK = register(
      "copycat_ghost_block", CopycatGhostBlock::new, baseProps().noCollision());
  public static final Block COPYCAT_BEAM = register("copycat_beam", FramedPillarBlock::new, baseProps());
  public static final Block COPYCAT_HALF_PANEL = register(
      "copycat_half_panel", p -> new FramedDirectionalShapeBlock(p, (dir, top) ->
          FramedShapes.orient(Block.box(0, 0, 0, 16, 8, 2), dir, top)), baseProps());
  public static final Block COPYCAT_VERTICAL_STEP = register(
      "copycat_vertical_step", p -> new FramedHorizontalShapeBlock(p, FramedShapes::cornerPillar), baseProps());
  public static final Block COPYCAT_IRON_DOOR = registerWithItem(
      "copycat_iron_door", CopycatIronDoorBlock::new, baseProps(), DoubleHighBlockItem::new);
  public static final Block COPYCAT_IRON_TRAPDOOR = register(
      "copycat_iron_trapdoor", CopycatIronTrapdoorBlock::new, baseProps());

  public static final BlockEntityType<FramedBlockEntity> FRAMED_BLOCK_ENTITY = Registry.register(
      BuiltInRegistries.BLOCK_ENTITY_TYPE,
      Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, "framed_block"),
      FabricBlockEntityTypeBuilder.create(
          FramedBlockEntity::new,
          ALL_FRAMED_BLOCKS.toArray(Block[]::new)
      ).build()
  );

  public static final BlockEntityType<FramedDoubleBlockEntity> FRAMED_DOUBLE_BLOCK_ENTITY = Registry.register(
      BuiltInRegistries.BLOCK_ENTITY_TYPE,
      Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, "framed_double_block"),
      FabricBlockEntityTypeBuilder.create(FramedDoubleBlockEntity::new, FRAMED_DOUBLE_BLOCK).build()
  );

  private static BlockBehaviour.Properties baseProps() {
    return BlockBehaviour.Properties.of()
        .mapColor(MapColor.WOOD)
        .strength(2.0F, 3.0F)
        .sound(SoundType.WOOD)
        .noOcclusion();
  }

  private static Block register(
      String name,
      Function<BlockBehaviour.Properties, Block> factory,
      BlockBehaviour.Properties props
  ) {
    return registerWithItem(name, factory, props, BlockItem::new);
  }

  private static Block registerWithItem(
      String name,
      Function<BlockBehaviour.Properties, Block> factory,
      BlockBehaviour.Properties props,
      BiFunction<Block, Item.Properties, Item> itemFactory
  ) {
    Identifier id = Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, name);
    ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
    ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

    Block block = factory.apply(props.setId(blockKey));
    Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
    Registry.register(
        BuiltInRegistries.ITEM,
        itemKey,
        itemFactory.apply(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix())
    );
    ALL_FRAMED_BLOCKS.add(block);
    return block;
  }

  private static Block registerStandalone(
      String name,
      Function<BlockBehaviour.Properties, Block> factory,
      BlockBehaviour.Properties props
  ) {
    Identifier id = Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, name);
    ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
    ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

    Block block = factory.apply(props.setId(blockKey));
    Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
    Registry.register(
        BuiltInRegistries.ITEM,
        itemKey,
        new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix())
    );
    return block;
  }

  public static List<Block> getAllFramedBlocks() {
    return List.copyOf(ALL_FRAMED_BLOCKS);
  }

  public static void initialize() {
  }

  private ModBlocks() {
  }
}
