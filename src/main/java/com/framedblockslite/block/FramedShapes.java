package com.framedblockslite.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FramedShapes {
  private FramedShapes() {
  }

  public static VoxelShape rotateHorizontal(VoxelShape northShape, Direction target) {
    int turns = switch (target) {
      case EAST -> 1;
      case SOUTH -> 2;
      case WEST -> 3;
      default -> 0;
    };
    VoxelShape result = northShape;
    for (int i = 0; i < turns; i++) {
      VoxelShape[] buffer = new VoxelShape[]{Shapes.empty()};
      result.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
        buffer[0] = Shapes.or(buffer[0], Shapes.create(1.0 - maxZ, minY, minX, 1.0 - minZ, maxY, maxX));
      });
      result = buffer[0];
    }
    return result;
  }

  public static VoxelShape flipVertical(VoxelShape bottomShape) {
    VoxelShape[] buffer = new VoxelShape[]{Shapes.empty()};
    bottomShape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
      buffer[0] = Shapes.or(buffer[0], Shapes.create(minX, 1.0 - maxY, minZ, maxX, 1.0 - minY, maxZ));
    });
    return buffer[0];
  }

  public static VoxelShape orient(VoxelShape northBottom, Direction facing, boolean top) {
    VoxelShape base = top ? flipVertical(northBottom) : northBottom;
    return rotateHorizontal(base, facing);
  }

  public static VoxelShape cornerSlope(Direction facing, boolean top) {
    VoxelShape base = Shapes.or(
        Block.box(0, 0, 0, 16, 4, 16),
        Block.box(0, 4, 0, 12, 8, 12),
        Block.box(0, 8, 0, 8, 12, 8),
        Block.box(0, 12, 0, 4, 16, 4)
    );
    return orient(base, facing, top);
  }

  public static VoxelShape innerCornerSlope(Direction facing, boolean top) {
    VoxelShape base = Shapes.or(
        Block.box(0, 0, 0, 16, 8, 16),
        Block.box(0, 8, 0, 16, 16, 8),
        Block.box(0, 8, 8, 8, 16, 16)
    );
    return orient(base, facing, top);
  }

  public static VoxelShape threewayCorner(Direction facing, boolean top) {
    VoxelShape base = Shapes.or(
        Block.box(0, 0, 0, 16, 4, 16),
        Block.box(0, 4, 0, 12, 8, 12),
        Block.box(0, 8, 0, 8, 12, 8),
        Block.box(0, 12, 0, 4, 16, 4)
    );
    return orient(base, facing, top);
  }

  public static VoxelShape slabEdge(Direction facing, boolean top) {
    return orient(Block.box(0, 0, 0, 16, 8, 8), facing, top);
  }

  public static VoxelShape slabCorner(Direction facing, boolean top) {
    return orient(Block.box(0, 0, 0, 8, 8, 8), facing, top);
  }

  public static VoxelShape halfStairs(Direction facing, boolean top) {
    VoxelShape base = Shapes.or(
        Block.box(0, 0, 0, 8, 8, 16),
        Block.box(0, 8, 0, 8, 16, 8)
    );
    return orient(base, facing, top);
  }

  public static VoxelShape slopeSlab(Direction facing, boolean top) {
    VoxelShape base = Shapes.or(
        Block.box(0, 0, 0, 16, 4, 16),
        Block.box(0, 4, 0, 16, 8, 8)
    );
    return orient(base, facing, top);
  }

  public static VoxelShape verticalStairs(Direction facing) {
    VoxelShape base = Shapes.or(
        Block.box(0, 0, 0, 16, 16, 8),
        Block.box(0, 0, 8, 8, 16, 16)
    );
    return rotateHorizontal(base, facing);
  }

  public static VoxelShape cornerPillar(Direction facing) {
    return rotateHorizontal(Block.box(0, 0, 0, 8, 16, 8), facing);
  }

  public static VoxelShape wallBoard(Direction facing) {
    return rotateHorizontal(Block.box(0, 0, 0, 16, 16, 1), facing);
  }

  public static VoxelShape pyramid(Direction facing) {
    return switch (facing) {
      case DOWN -> Shapes.or(Block.box(0, 8, 0, 16, 16, 16), Block.box(4, 0, 4, 12, 8, 12));
      case NORTH -> Shapes.or(Block.box(0, 0, 8, 16, 16, 16), Block.box(4, 4, 0, 12, 12, 8));
      case SOUTH -> Shapes.or(Block.box(0, 0, 0, 16, 16, 8), Block.box(4, 4, 8, 12, 12, 16));
      case EAST -> Shapes.or(Block.box(0, 0, 0, 8, 16, 16), Block.box(8, 4, 4, 16, 12, 12));
      case WEST -> Shapes.or(Block.box(8, 0, 0, 16, 16, 16), Block.box(0, 4, 4, 8, 12, 12));
      default -> Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(4, 8, 4, 12, 16, 12));
    };
  }

  public static VoxelShape pyramidSlab(Direction facing) {
    return switch (facing) {
      case DOWN -> Block.box(0, 8, 0, 16, 16, 16);
      case NORTH -> Block.box(0, 0, 8, 16, 16, 16);
      case SOUTH -> Block.box(0, 0, 0, 16, 16, 8);
      case EAST -> Block.box(0, 0, 0, 8, 16, 16);
      case WEST -> Block.box(8, 0, 0, 16, 16, 16);
      default -> Block.box(0, 0, 0, 16, 8, 16);
    };
  }

  public static VoxelShape halfPillar(Direction facing) {
    return switch (facing) {
      case DOWN -> Block.box(4, 8, 4, 12, 16, 12);
      case NORTH -> Block.box(4, 4, 8, 12, 12, 16);
      case SOUTH -> Block.box(4, 4, 0, 12, 12, 8);
      case EAST -> Block.box(0, 4, 4, 8, 12, 12);
      case WEST -> Block.box(8, 4, 4, 16, 12, 12);
      default -> Block.box(4, 0, 4, 12, 8, 12);
    };
  }
}
