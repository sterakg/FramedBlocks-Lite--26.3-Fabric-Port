package com.framedblockslite.client.screen;

import com.framedblockslite.block.GlowColor;
import com.framedblockslite.block.GlowSaturation;
import com.framedblockslite.network.SetGlowColorPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

public class GlowingCubeColorScreen extends Screen {
  private static final int PANEL_WIDTH = 264;
  private static final int PANEL_HEIGHT = 252;

  private static final GlowColor[] PRESETS = {
      GlowColor.WHITE,
      GlowColor.WARM_WHITE,
      GlowColor.RED,
      GlowColor.ORANGE,
      GlowColor.YELLOW,
      GlowColor.LIME,
      GlowColor.GREEN,
      GlowColor.CYAN,
      GlowColor.LIGHT_BLUE,
      GlowColor.BLUE,
      GlowColor.PURPLE,
      GlowColor.MAGENTA,
      GlowColor.PINK
  };

  private final BlockPos blockPos;
  private int red;
  private int green;
  private int blue;
  private float rememberedHue;
  private float rememberedValue;
  private float saturation;

  private ColorChannelSlider redSlider;
  private ColorChannelSlider greenSlider;
  private ColorChannelSlider blueSlider;
  private SaturationSlider saturationSlider;
  private final List<SwatchRegion> swatchRegions = new ArrayList<>();

  public GlowingCubeColorScreen(BlockPos blockPos, int initialRgb) {
    super(Component.translatable("screen.framedblockslite.glow_color.title"));
    this.blockPos = blockPos;
    int startRgb = initialRgb >= 0 ? initialRgb : 0xFFFFFF;
    this.red = (startRgb >> 16) & 0xFF;
    this.green = (startRgb >> 8) & 0xFF;
    this.blue = startRgb & 0xFF;
    syncHsvFromRgb();
  }

  private int getCurrentRgb() {
    return (this.red << 16) | (this.green << 8) | this.blue;
  }

  private void syncHsvFromRgb() {
    float[] hsv = GlowColor.rgbToHsv(this.red, this.green, this.blue);
    if (hsv[1] > 0.01F) {
      this.rememberedHue = hsv[0];
    }
    this.saturation = hsv[1];
    this.rememberedValue = Math.max(hsv[2], 0.05F);
    if (this.saturationSlider != null) {
      this.saturationSlider.setSaturationValue(this.saturation);
    }
  }

  private void onSaturationChanged(double newSat) {
    this.saturation = (float) Math.clamp(newSat, 0.0, 1.0);
    int rgb = GlowColor.hsvToRgb(this.rememberedHue, this.saturation, this.rememberedValue);
    this.red = (rgb >> 16) & 0xFF;
    this.green = (rgb >> 8) & 0xFF;
    this.blue = rgb & 0xFF;
    if (this.redSlider != null) {
      this.redSlider.setChannelValue(this.red);
    }
    if (this.greenSlider != null) {
      this.greenSlider.setChannelValue(this.green);
    }
    if (this.blueSlider != null) {
      this.blueSlider.setChannelValue(this.blue);
    }
  }

  @Override
  protected void init() {
    super.init();
    this.swatchRegions.clear();

    int left = (this.width - PANEL_WIDTH) / 2;
    int top = (this.height - PANEL_HEIGHT) / 2;

    // 13 preset color swatches in one centered row
    int swatchSize = 16;
    int swatchGap = 2;
    int totalSwatchesWidth = PRESETS.length * swatchSize + (PRESETS.length - 1) * swatchGap;
    int swatchStartX = left + (PANEL_WIDTH - totalSwatchesWidth) / 2;
    int swatchY = top + 72;

    for (int i = 0; i < PRESETS.length; i++) {
      GlowColor preset = PRESETS[i];
      int sx = swatchStartX + i * (swatchSize + swatchGap);
      this.swatchRegions.add(new SwatchRegion(sx, swatchY, swatchSize, swatchSize, preset));
      this.addRenderableWidget(Button.builder(Component.empty(), btn -> applyPreset(preset))
          .bounds(sx, swatchY, swatchSize, swatchSize)
          .build());
    }

    // RGB Sliders + Saturation Slider
    int sliderX = left + 16;
    int sliderWidth = PANEL_WIDTH - 32;
    this.redSlider = this.addRenderableWidget(new ColorChannelSlider(
        sliderX, top + 100, sliderWidth, 20, "R", this.red, v -> {
          this.red = v;
          syncHsvFromRgb();
        }
    ));
    this.greenSlider = this.addRenderableWidget(new ColorChannelSlider(
        sliderX, top + 124, sliderWidth, 20, "G", this.green, v -> {
          this.green = v;
          syncHsvFromRgb();
        }
    ));
    this.blueSlider = this.addRenderableWidget(new ColorChannelSlider(
        sliderX, top + 148, sliderWidth, 20, "B", this.blue, v -> {
          this.blue = v;
          syncHsvFromRgb();
        }
    ));
    this.saturationSlider = this.addRenderableWidget(new SaturationSlider(
        sliderX, top + 176, sliderWidth, 20, this.saturation, this::onSaturationChanged
    ));

    // Action buttons: Apply, Reset, Cancel
    int buttonY = top + PANEL_HEIGHT - 32;
    int buttonW = 74;
    int gap = 6;
    int rowStartX = left + (PANEL_WIDTH - (buttonW * 3 + gap * 2)) / 2;

    this.addRenderableWidget(Button.builder(
        Component.translatable("screen.framedblockslite.glow_color.apply"),
        btn -> {
          ClientPlayNetworking.send(new SetGlowColorPayload(this.blockPos, getCurrentRgb()));
          this.onClose();
        }
    ).bounds(rowStartX, buttonY, buttonW, 20).build());

    this.addRenderableWidget(Button.builder(
        Component.translatable("screen.framedblockslite.glow_color.reset"),
        btn -> {
          ClientPlayNetworking.send(new SetGlowColorPayload(this.blockPos, -1));
          this.onClose();
        }
    ).bounds(rowStartX + buttonW + gap, buttonY, buttonW, 20).build());

    this.addRenderableWidget(Button.builder(
        Component.translatable("screen.framedblockslite.glow_color.cancel"),
        btn -> this.onClose()
    ).bounds(rowStartX + (buttonW + gap) * 2, buttonY, buttonW, 20).build());
  }

  private void applyPreset(GlowColor preset) {
    int rgb = preset.getRgb();
    this.red = (rgb >> 16) & 0xFF;
    this.green = (rgb >> 8) & 0xFF;
    this.blue = rgb & 0xFF;
    if (this.redSlider != null) {
      this.redSlider.setChannelValue(this.red);
    }
    if (this.greenSlider != null) {
      this.greenSlider.setChannelValue(this.green);
    }
    if (this.blueSlider != null) {
      this.blueSlider.setChannelValue(this.blue);
    }
    syncHsvFromRgb();
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    int left = (this.width - PANEL_WIDTH) / 2;
    int top = (this.height - PANEL_HEIGHT) / 2;

    // Panel backdrop & border
    graphics.fill(left - 2, top - 2, left + PANEL_WIDTH + 2, top + PANEL_HEIGHT + 2, 0xFF3A3A3A);
    graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE6181818);

    // Title
    graphics.centeredText(this.font, this.title, left + PANEL_WIDTH / 2, top + 10, 0xFFFFFFFF);

    // Color preview box
    int previewX = left + 16;
    int previewY = top + 28;
    int previewW = 54;
    int previewH = 34;
    int currentRgb = getCurrentRgb();
    graphics.fill(previewX - 1, previewY - 1, previewX + previewW + 1, previewY + previewH + 1, 0xFFFFFFFF);
    graphics.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0xFF000000 | currentRgb);

    // Hex + Shader light color & intensity info
    String hex = String.format("#%06X", currentRgb);
    GlowColor shaderMatch = GlowColor.nearest(currentRgb);
    GlowSaturation satTier = GlowSaturation.fromRgb(currentRgb);
    graphics.text(this.font, Component.literal(hex), previewX + previewW + 10, previewY + 4, 0xFFFFFFFF, true);
    graphics.text(
        this.font,
        Component.translatable(
            "screen.framedblockslite.glow_color.shader_light_sat",
            Component.translatable("color.framedblockslite." + shaderMatch.getSerializedName()),
            Component.translatable("saturation.framedblockslite." + satTier.getSerializedName())
        ),
        previewX + previewW + 10,
        previewY + 18,
        0xFFBBBBBB,
        true
    );

    super.extractRenderState(graphics, mouseX, mouseY, a);

    // Paint colored swatch tiles over the swatch buttons
    for (SwatchRegion region : this.swatchRegions) {
      boolean hovered = mouseX >= region.x && mouseX < region.x + region.w
          && mouseY >= region.y && mouseY < region.y + region.h;
      int border = hovered ? 0xFFFFFFFF : 0xFF222222;
      graphics.fill(region.x, region.y, region.x + region.w, region.y + region.h, border);
      graphics.fill(region.x + 1, region.y + 1, region.x + region.w - 1, region.y + region.h - 1,
          0xFF000000 | region.preset.getRgb());
    }
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  private record SwatchRegion(int x, int y, int w, int h, GlowColor preset) {
  }

  private static final class ColorChannelSlider extends AbstractSliderButton {
    private final String label;
    private final IntConsumer onChange;

    ColorChannelSlider(int x, int y, int width, int height, String label, int initial, IntConsumer onChange) {
      super(x, y, width, height, Component.empty(), initial / 255.0);
      this.label = label;
      this.onChange = onChange;
      this.updateMessage();
    }

    void setChannelValue(int channelValue) {
      this.value = Math.clamp(channelValue / 255.0, 0.0, 1.0);
      this.updateMessage();
    }

    @Override
    protected void updateMessage() {
      int v = (int) Math.round(this.value * 255.0);
      this.setMessage(Component.literal(this.label + ": " + v));
    }

    @Override
    protected void applyValue() {
      int v = (int) Math.round(this.value * 255.0);
      this.onChange.accept(v);
    }
  }

  private static final class SaturationSlider extends AbstractSliderButton {
    private final DoubleConsumer onChange;

    SaturationSlider(int x, int y, int width, int height, float initial, DoubleConsumer onChange) {
      super(x, y, width, height, Component.empty(), initial);
      this.onChange = onChange;
      this.updateMessage();
    }

    void setSaturationValue(float sat) {
      this.value = Math.clamp(sat, 0.0, 1.0);
      this.updateMessage();
    }

    @Override
    protected void updateMessage() {
      int pct = (int) Math.round(this.value * 100.0);
      this.setMessage(Component.translatable("screen.framedblockslite.glow_color.saturation", pct));
    }

    @Override
    protected void applyValue() {
      this.onChange.accept(this.value);
    }
  }
}
