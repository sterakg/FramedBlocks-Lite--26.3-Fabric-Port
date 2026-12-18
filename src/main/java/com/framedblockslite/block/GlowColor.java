package com.framedblockslite.block;

import net.minecraft.util.StringRepresentable;

public enum GlowColor implements StringRepresentable {
  DEFAULT("default", 0xFFFFFF),
  WHITE("white", 0xFFFFFF),
  WARM_WHITE("warm_white", 0xFFE4B5),
  RED("red", 0xFF3333),
  ORANGE("orange", 0xFF8822),
  YELLOW("yellow", 0xFFEE33),
  LIME("lime", 0x66FF44),
  GREEN("green", 0x22CC44),
  CYAN("cyan", 0x22EEFF),
  LIGHT_BLUE("light_blue", 0x55BBFF),
  BLUE("blue", 0x3366FF),
  PURPLE("purple", 0x9944FF),
  MAGENTA("magenta", 0xEE44FF),
  PINK("pink", 0xFF77CC);

  private final String serializedName;
  private final int rgb;

  GlowColor(String serializedName, int rgb) {
    this.serializedName = serializedName;
    this.rgb = rgb;
  }

  @Override
  public String getSerializedName() {
    return this.serializedName;
  }

  public int getRgb() {
    return this.rgb;
  }

  public static GlowColor nearest(int rgb) {
    if (rgb < 0) {
      return DEFAULT;
    }
    float sat = GlowSaturation.computeSaturation(rgb);
    if (sat < 0.12F) {
      return WHITE;
    }

    int r = (rgb >> 16) & 0xFF;
    int g = (rgb >> 8) & 0xFF;
    int b = rgb & 0xFF;

    // Normalize color to full brightness/saturation for hue matching when moderately saturated
    float[] hsv = rgbToHsv(r, g, b);
    if (sat < 0.35F && hsv[0] >= 25.0F && hsv[0] <= 55.0F) {
      return WARM_WHITE;
    }

    int normRgb = hsvToRgb(hsv[0], Math.max(sat, 0.70F), 1.0F);
    int nr = (normRgb >> 16) & 0xFF;
    int ng = (normRgb >> 8) & 0xFF;
    int nb = normRgb & 0xFF;

    GlowColor best = WHITE;
    int bestDist = Integer.MAX_VALUE;
    for (GlowColor candidate : values()) {
      if (candidate == DEFAULT || candidate == WHITE || candidate == WARM_WHITE) {
        continue;
      }
      int cr = (candidate.rgb >> 16) & 0xFF;
      int cg = (candidate.rgb >> 8) & 0xFF;
      int cb = candidate.rgb & 0xFF;
      int dr = nr - cr;
      int dg = ng - cg;
      int db = nb - cb;
      int dist = dr * dr + dg * dg + db * db;
      if (dist < bestDist) {
        bestDist = dist;
        best = candidate;
      }
    }
    return best;
  }

  public static float[] rgbToHsv(int r, int g, int b) {
    float rf = r / 255.0F;
    float gf = g / 255.0F;
    float bf = b / 255.0F;
    float max = Math.max(rf, Math.max(gf, bf));
    float min = Math.min(rf, Math.min(gf, bf));
    float delta = max - min;

    float h = 0.0F;
    if (delta > 0.0001F) {
      if (max == rf) {
        h = 60.0F * (((gf - bf) / delta) % 6.0F);
      } else if (max == gf) {
        h = 60.0F * (((bf - rf) / delta) + 2.0F);
      } else {
        h = 60.0F * (((rf - gf) / delta) + 4.0F);
      }
      if (h < 0.0F) {
        h += 360.0F;
      }
    }
    float s = max <= 0.0001F ? 0.0F : (delta / max);
    return new float[] { h, s, max };
  }

  public static int hsvToRgb(float h, float s, float v) {
    float c = v * s;
    float x = c * (1.0F - Math.abs(((h / 60.0F) % 2.0F) - 1.0F));
    float m = v - c;
    float rf, gf, bf;
    if (h < 60.0F) {
      rf = c; gf = x; bf = 0.0F;
    } else if (h < 120.0F) {
      rf = x; gf = c; bf = 0.0F;
    } else if (h < 180.0F) {
      rf = 0.0F; gf = c; bf = x;
    } else if (h < 240.0F) {
      rf = 0.0F; gf = x; bf = c;
    } else if (h < 300.0F) {
      rf = x; gf = 0.0F; bf = c;
    } else {
      rf = c; gf = 0.0F; bf = x;
    }
    int r = Math.clamp(Math.round((rf + m) * 255.0F), 0, 255);
    int g = Math.clamp(Math.round((gf + m) * 255.0F), 0, 255);
    int b = Math.clamp(Math.round((bf + m) * 255.0F), 0, 255);
    return (r << 16) | (g << 8) | b;
  }
}
