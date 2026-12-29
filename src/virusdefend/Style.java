package virusdefend;

import org.openpatch.scratch.Color;

/**
 * Shared stage size, pixel-font sizes, and the 20-colour pixel-art palette.
 * Views use these constants instead of introducing slightly different colours
 * or dimensions in each screen.
 */
public final class Style {
  public static final int WIDTH = 640;
  public static final int HEIGHT = 360;

  public static final double TEXT = 18.67;
  public static final double BIG = 37.34;
  public static final double HUGE = 56.0;

  public static final Color INK = rgb(0x0d1b1e);
  public static final Color BOARD = rgb(0x102a2a);
  public static final Color GREEN = rgb(0x1d5c3f);
  public static final Color GREEN_LIGHT = rgb(0x2d7b4f);
  public static final Color COPPER = rgb(0x8f5b2d);
  public static final Color GOLD = rgb(0xd59a45);
  public static final Color GOLD_LIGHT = rgb(0xffd77a);
  public static final Color MUTED = rgb(0x8fa3a3);
  public static final Color WHITE = rgb(0xd8e3d7);
  public static final Color CYAN_DARK = rgb(0x1c6e8c);
  public static final Color CYAN = rgb(0x39c6d6);
  public static final Color CYAN_LIGHT = rgb(0xa4f4eb);
  public static final Color MAGENTA_DARK = rgb(0x7a1f5c);
  public static final Color MAGENTA = rgb(0xe33d8f);
  public static final Color LIME = rgb(0x9dcf4a);
  public static final Color LIME_LIGHT = rgb(0xe2f56b);
  public static final Color BAD = MAGENTA;

  private Style() {}

  public static Color rgb(int value) {
    return new Color(value >> 16 & 0xff, value >> 8 & 0xff, value & 0xff);
  }
}
