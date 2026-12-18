package com.framedblockslite.block;

import net.minecraft.util.StringRepresentable;

public enum GlowSaturation implements StringRepresentable {
  LOW("low"),
  MEDIUM("medium"),
  HIGH("high");

  private final String serializedName;

  GlowSaturation(String serializedName) {
    this.serializedName = serializedName;
  }

  @Override
  public String getSerializedName() {
    return this.serializedName;
  }

  public static float computeSaturation(int rgb) {
    if (rgb < 0) {
      return 0.0F;
    }
    int r = (rgb >> 16) & 0xFF;
    int g = (rgb >> 8) & 0xFF;
    int b = rgb & 0xFF;
    int max = Math.max(r, Math.max(g, b));
    if (max == 0) {
      return 0.0F;
    }
    int min = Math.min(r, Math.min(g, b));
    return (max - min) / (float) max;
  }

  public static GlowSaturation fromRgb(int rgb) {
    float sat = computeSaturation(rgb);
    if (sat < 0.40F) {
      return LOW;
    }
    if (sat < 0.75F) {
      return MEDIUM;
    }
    return HIGH;
  }
}
