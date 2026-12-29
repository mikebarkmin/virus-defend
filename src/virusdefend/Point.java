package virusdefend;

/**
 * An immutable point in board coordinates: X grows right and Y grows down.
 *
 * <p>Records make {@code x()} and {@code y()} read-only accessors; operations
 * such as {@link #moveTowards(Point, double)} return a new point instead of
 * changing this one. Use {@link View} only at the Scratch frontend boundary.
 * Distance-squared comparisons avoid a square root when only range matters.
 */
public record Point(double x, double y) {
  public Point {
    if (Double.isNaN(x) || Double.isInfinite(x) || Double.isNaN(y) || Double.isInfinite(y)) {
      throw new IllegalArgumentException("Point coordinates must be finite");
    }
  }

  public double distanceSquaredTo(Point other) {
    double dx = x - other.x;
    double dy = y - other.y;
    return dx * dx + dy * dy;
  }

  public double distanceTo(Point other) {
    return Math.sqrt(distanceSquaredTo(other));
  }

  /** Moves at most {@code maxDistance} towards {@code target}, without overshooting. */
  public Point moveTowards(Point target, double maxDistance) {
    if (maxDistance < 0 || Double.isNaN(maxDistance) || Double.isInfinite(maxDistance)) {
      throw new IllegalArgumentException("Distance must be finite and non-negative");
    }
    double distance = distanceTo(target);
    if (distance == 0 || distance <= maxDistance) {
      return target;
    }
    if (maxDistance == 0) {
      return this;
    }
    double ratio = maxDistance / distance;
    return new Point(x + (target.x - x) * ratio, y + (target.y - y) * ratio);
  }
}
