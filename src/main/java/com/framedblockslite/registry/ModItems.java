package com.framedblockslite.registry;

import com.framedblockslite.FramedBlocksLite;
import com.framedblockslite.item.FramedHammerItem;
import com.framedblockslite.item.FramedWrenchItem;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Function;

public final class ModItems {
  public static final Item FRAMED_HAMMER = register(
      "framed_hammer",
      FramedHammerItem::new,
      new Item.Properties().stacksTo(1)
  );
  public static final Item FRAMED_WRENCH = register(
      "framed_wrench",
      FramedWrenchItem::new,
      new Item.Properties().stacksTo(1)
  );

  public static final CreativeModeTab CREATIVE_TAB = Registry.register(
      BuiltInRegistries.CREATIVE_MODE_TAB,
      Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, "main"),
      FabricCreativeModeTab.builder()
          .title(Component.translatable("itemGroup.framedblockslite.main"))
          .icon(() -> new ItemStack(ModBlocks.FRAMED_CUBE))
          .displayItems((params, output) -> {
            // Row 1: Core full blocks (priority base first) -> Slabs & thin layer
            output.accept(ModBlocks.FRAMED_CUBE);
            output.accept(ModBlocks.FRAMED_DOUBLE_BLOCK);
            output.accept(ModBlocks.FRAMED_GLOWING_CUBE);
            output.accept(ModBlocks.FRAMED_REDSTONE_BLOCK);
            output.accept(ModBlocks.COPYCAT_GHOST_BLOCK);
            output.accept(ModBlocks.FRAMED_SLAB);
            output.accept(ModBlocks.FRAMED_CENTERED_SLAB);
            output.accept(ModBlocks.FRAMED_SLAB_EDGE);
            output.accept(ModBlocks.COPYCAT_LAYER);

            // Row 2: Stairs -> Slopes -> Panels (large to small)
            output.accept(ModBlocks.FRAMED_STAIRS);
            output.accept(ModBlocks.FRAMED_VERTICAL_STAIRS);
            output.accept(ModBlocks.FRAMED_HALF_STAIRS);
            output.accept(ModBlocks.COPYCAT_SLOPE);
            output.accept(ModBlocks.COPYCAT_VERTICAL_SLOPE);
            output.accept(ModBlocks.COPYCAT_SLOPE_LAYER);
            output.accept(ModBlocks.FRAMED_PANEL);
            output.accept(ModBlocks.FRAMED_CENTERED_PANEL);
            output.accept(ModBlocks.COPYCAT_HALF_PANEL);

            // Row 3: Pillars & Steps -> Micro cubes & slices (large to small)
            output.accept(ModBlocks.FRAMED_PILLAR);
            output.accept(ModBlocks.COPYCAT_BEAM);
            output.accept(ModBlocks.FRAMED_CORNER_PILLAR);
            output.accept(ModBlocks.COPYCAT_VERTICAL_STEP);
            output.accept(ModBlocks.COPYCAT_BYTE);
            output.accept(ModBlocks.COPYCAT_SLICE);
            output.accept(ModBlocks.COPYCAT_VERTICAL_SLICE);
            output.accept(ModBlocks.COPYCAT_CORNER_SLICE);
            output.accept(ModBlocks.COPYCAT_BYTE_PANEL);

            // Row 4: Boards -> Panes & Bars -> Walls, Fences & Ladder
            output.accept(ModBlocks.FRAMED_WALL_BOARD);
            output.accept(ModBlocks.COPYCAT_BOARD);
            output.accept(ModBlocks.FRAMED_PANE);
            output.accept(ModBlocks.FRAMED_HORIZONTAL_PANE);
            output.accept(ModBlocks.FRAMED_BARS);
            output.accept(ModBlocks.FRAMED_WALL);
            output.accept(ModBlocks.FRAMED_FENCE);
            output.accept(ModBlocks.FRAMED_FENCE_GATE);
            output.accept(ModBlocks.FRAMED_LADDER);

            // Row 5: Doors & Trapdoors -> Redstone -> Tools
            output.accept(ModBlocks.FRAMED_DOOR);
            output.accept(ModBlocks.COPYCAT_IRON_DOOR);
            output.accept(ModBlocks.FRAMED_TRAPDOOR);
            output.accept(ModBlocks.COPYCAT_IRON_TRAPDOOR);
            output.accept(ModBlocks.FRAMED_PRESSURE_PLATE);
            output.accept(ModBlocks.FRAMED_BUTTON);
            output.accept(ModBlocks.FRAMED_LEVER);
            output.accept(FRAMED_HAMMER);
            output.accept(FRAMED_WRENCH);
          })
          .build()
  );

  private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
    Identifier id = Identifier.fromNamespaceAndPath(FramedBlocksLite.MOD_ID, name);
    ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
    Item item = factory.apply(props.setId(key));
    return Registry.register(BuiltInRegistries.ITEM, key, item);
  }

  public static void initialize() {
  }

  private ModItems() {
  }
}
