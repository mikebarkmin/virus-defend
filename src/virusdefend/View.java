package virusdefend;

/**
 * Converts between the board's top-left coordinates and Scratch's centered,
 * Y-up coordinates.
 *
 * <p>The simulation uses {@code (0, 0)} at the top-left, with Y increasing
 * downwards. Scratch uses {@code (0, 0)} at the center, with Y increasing
 * upwards. For a 640×360 board:
 *
 * <pre>
 * scratchX = boardX - 320
 * scratchY = 180 - boardY
 * boardX   = scratchX + 320
 * boardY   = 180 - scratchY
 * </pre>
 *
 * <p>Use the first two methods when placing sprites and the inverse methods
 * when reading the mouse. Keeping both conversions here prevents the routes,
 * artwork, and input from quietly using different coordinate systems.
 */
public final class View {
  private View() {}

  public static double x(double boardX) {
    return boardX - Style.WIDTH / 2.0;
  }

  public static double y(double boardY) {
    return Style.HEIGHT / 2.0 - boardY;
  }

  public static double x(Point point) {
    return x(point.x());
  }

  public static double y(Point point) {
    return y(point.y());
  }

  public static double boardX(double scratchX) {
    return scratchX + Style.WIDTH / 2.0;
  }

  public static double boardY(double scratchY) {
    return Style.HEIGHT / 2.0 - scratchY;
  }

  /** Scratch direction: 0 up, 90 right, 180 down, 270 left. */
  public static double direction(double dx, double boardDy) {
    // Board Y grows down, while Scratch's zero direction points up: negate Y.
    double angle = Math.toDegrees(Math.atan2(dx, -boardDy));
    return (angle + 360.0) % 360.0;
  }

  public static double direction(Point from, Point to) {
    return direction(to.x() - from.x(), to.y() - from.y());
  }
}
