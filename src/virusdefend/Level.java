package virusdefend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shared board geometry and the five release waves.
 *
 * <p>Coordinates are top-left board coordinates (X right, Y down), not Scratch
 * coordinates; {@link View} performs the conversion. Each route starts just
 * outside the left edge and ends at the CPU's left edge. Socket indices are
 * stable: input, building, rendering, and tests all use the same order.
 *
 * <p>The waypoint and socket values mirror {@code art/board-layout.json}, so
 * the visible copper traces and the simulation follow the same geometry. The
 * default constructor creates the release level; the other constructor is for
 * small custom scenarios and tests.
 */
public final class Level {
  public static final int WIDTH = 640;
  public static final int HEIGHT = 360;
  public static final int WAVE_COUNT = 5;
  public static final int STARTING_CREDITS = 120;

  public static final Point CPU_CENTER = new Point(548, 168);
  public static final int CPU_SPRITE_WIDTH = 64;
  public static final int CPU_SPRITE_HEIGHT = 64;
  public static final int CPU_LEFT_EDGE = 516;

  public static final List<Point> UPPER_WAYPOINTS = List.of(
      new Point(-16, 82), new Point(112, 82), new Point(112, 122),
      new Point(384, 122), new Point(384, 152), new Point(512, 152));
  public static final List<Point> MIDDLE_WAYPOINTS = List.of(
      new Point(-16, 168), new Point(272, 168), new Point(272, 196),
      new Point(448, 196), new Point(448, 168), new Point(512, 168));
  public static final List<Point> LOWER_WAYPOINTS = List.of(
      new Point(-16, 272), new Point(112, 272), new Point(112, 230),
      new Point(384, 230), new Point(384, 184), new Point(512, 184));

  /** Final validated socket centers, in the shared board-layout order. */
  public static final List<Point> SOCKET_CENTERS = List.of(
      new Point(64, 116), new Point(176, 145), new Point(288, 145),
      new Point(432, 116), new Point(224, 199), new Point(336, 148),
      new Point(464, 224), new Point(512, 248), new Point(64, 238),
      new Point(128, 202), new Point(288, 252), new Point(400, 256));

  public static final Route UPPER_ROUTE = new Route(UPPER_WAYPOINTS);
  public static final Route MIDDLE_ROUTE = new Route(MIDDLE_WAYPOINTS);
  public static final Route LOWER_ROUTE = new Route(LOWER_WAYPOINTS);
  public static final List<Route> ROUTES = List.of(UPPER_ROUTE, MIDDLE_ROUTE, LOWER_ROUTE);
  public static final List<Point> SPAWN_PORTS = List.of(
      UPPER_ROUTE.start(), MIDDLE_ROUTE.start(), LOWER_ROUTE.start());

  private static final int[] DEFAULT_CLEAR_BONUSES = {35, 45, 55, 65, 75};

  private final List<Route> routes;
  private final List<Point> sockets;
  private final Point cpuPosition;
  private final List<WaveDefinition> waves;

  public Level() {
    this(ROUTES, SOCKET_CENTERS, CPU_CENTER, defaultWaves());
  }

  /** Creates a custom scenario level; the default constructor is the release level. */
  public Level(List<Route> routes, List<Point> sockets, Point cpuPosition,
      List<WaveDefinition> waves) {
    if (routes == null || routes.isEmpty()) {
      throw new IllegalArgumentException("A level needs at least one route");
    }
    if (sockets == null || cpuPosition == null || waves == null || waves.isEmpty()) {
      throw new IllegalArgumentException("Level sockets, CPU, and waves are required");
    }
    List<Route> routeCopy = new ArrayList<>(routes.size());
    for (Route route : routes) {
      if (route == null) {
        throw new IllegalArgumentException("Route cannot be null");
      }
      routeCopy.add(route);
    }
    List<Point> socketCopy = new ArrayList<>(sockets.size());
    for (Point socket : sockets) {
      if (socket == null) {
        throw new IllegalArgumentException("Socket cannot be null");
      }
      socketCopy.add(socket);
    }
    List<WaveDefinition> waveCopy = new ArrayList<>(waves.size());
    for (WaveDefinition wave : waves) {
      if (wave == null) {
        throw new IllegalArgumentException("Wave cannot be null");
      }
      for (SpawnDefinition spawn : wave.spawns()) {
        if (spawn.routeIndex() >= routeCopy.size()) {
          throw new IllegalArgumentException("Spawn route is not present in this level");
        }
      }
      waveCopy.add(wave);
    }
    this.routes = Collections.unmodifiableList(routeCopy);
    this.sockets = Collections.unmodifiableList(socketCopy);
    this.cpuPosition = cpuPosition;
    this.waves = Collections.unmodifiableList(waveCopy);
  }

  public static Level standard() {
    return new Level();
  }

  public static List<WaveDefinition> defaultWaves() {
    List<WaveDefinition> result = new ArrayList<>(WAVE_COUNT);
    result.add(new WaveDefinition(1, 8, 0, 1.10, DEFAULT_CLEAR_BONUSES[0]));
    result.add(new WaveDefinition(2, 10, 4, 0.90, DEFAULT_CLEAR_BONUSES[1]));
    result.add(new WaveDefinition(3, 14, 8, 0.75, DEFAULT_CLEAR_BONUSES[2]));
    result.add(new WaveDefinition(4, 18, 12, 0.62, DEFAULT_CLEAR_BONUSES[3]));
    result.add(new WaveDefinition(5, 24, 16, 0.50, DEFAULT_CLEAR_BONUSES[4]));
    return Collections.unmodifiableList(result);
  }

  public List<Route> routes() {
    return routes;
  }

  public Route route(int index) {
    return routes.get(index);
  }

  public List<Point> sockets() {
    return sockets;
  }

  public Point socket(int index) {
    return sockets.get(index);
  }

  public Point cpuPosition() {
    return cpuPosition;
  }

  public List<WaveDefinition> waves() {
    return waves;
  }

  /** Returns a wave by its one-based number. */
  public WaveDefinition wave(int number) {
    if (number < 1 || number > waves.size()) {
      throw new IndexOutOfBoundsException("wave " + number);
    }
    return waves.get(number - 1);
  }

  public int waveCount() {
    return waves.size();
  }
}
