package virusdefend;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * An immutable polyline plus a mutable cursor for following it.
 *
 * <p>The waypoints and cumulative segment lengths are shared by all viruses.
 * Each virus receives its own {@link Cursor}, so one virus's distance travelled
 * never changes another's. {@link #sample(double)} clamps distances to the
 * route endpoints and reports both position and normalized progress.
 */
public final class Route {
  private final List<Point> waypoints;
  /** cumulative[i] is the distance at waypoint i. */
  private final double[] cumulative;
  private final double length;

  public Route(List<Point> waypoints) {
    if (waypoints == null || waypoints.size() < 2) {
      throw new IllegalArgumentException("A route needs at least two waypoints");
    }
    List<Point> copy = new ArrayList<>(waypoints.size());
    for (Point point : waypoints) {
      if (point == null) {
        throw new IllegalArgumentException("Route waypoints cannot be null");
      }
      copy.add(point);
    }
    this.waypoints = Collections.unmodifiableList(copy);
    this.cumulative = new double[copy.size()];
    for (int i = 1; i < copy.size(); i++) {
      double segment = copy.get(i - 1).distanceTo(copy.get(i));
      if (segment == 0) {
        throw new IllegalArgumentException("Consecutive route waypoints must differ");
      }
      cumulative[i] = cumulative[i - 1] + segment;
    }
    this.length = cumulative[cumulative.length - 1];
  }

  public Route(Point... waypoints) {
    this(Arrays.asList(waypoints));
  }

  public List<Point> waypoints() {
    return waypoints;
  }

  public Point start() {
    return waypoints.get(0);
  }

  public Point end() {
    return waypoints.get(waypoints.size() - 1);
  }

  public double length() {
    return length;
  }

  /** Samples the route at a distance in pixels, clamped to its endpoints. */
  public Sample sample(double distance) {
    if (Double.isNaN(distance) || Double.isInfinite(distance)) {
      throw new IllegalArgumentException("Distance must be finite");
    }
    double clamped = Math.max(0, Math.min(length, distance));
    int segment = 0;
    while (segment < waypoints.size() - 2 && clamped > cumulative[segment + 1]) {
      segment++;
    }
    double offset = clamped - cumulative[segment];
    Point position = waypoints.get(segment).moveTowards(waypoints.get(segment + 1), offset);
    boolean complete = clamped >= length;
    return new Sample(position, segment, offset, clamped,
        length == 0 ? 1 : clamped / length, complete);
  }

  public Point pointAt(double distance) {
    return sample(distance).position();
  }

  public double progressAt(double distance) {
    return sample(distance).progress();
  }

  public Cursor cursor() {
    return new Cursor(this);
  }

  /** A mutable position on one route; the route itself remains shared and immutable. */
  public static final class Cursor {
    private final Route route;
    private double distance;

    private Cursor(Route route) {
      this.route = route;
    }

    /** Advances in pixels and returns true when the final waypoint has been reached. */
    public boolean advance(double amount) {
      if (amount < 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
        throw new IllegalArgumentException("Movement must be finite and non-negative");
      }
      distance = Math.min(route.length, distance + amount);
      return isComplete();
    }

    public Point position() {
      return route.pointAt(distance);
    }

    public double distance() {
      return distance;
    }

    public double progress() {
      return route.progressAt(distance);
    }

    public double remaining() {
      return route.length - distance;
    }

    public boolean isComplete() {
      return distance >= route.length;
    }

    public Sample sample() {
      return route.sample(distance);
    }
  }

  /** Immutable route sample used by movement code and rendering adapters. */
  public record Sample(Point position, int segmentIndex, double segmentOffset,
      double distance, double progress, boolean complete) {}

  @Override
  public String toString() {
    return "Route" + waypoints;
  }
}
