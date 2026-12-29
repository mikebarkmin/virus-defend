package virusdefend;

/**
 * Mutable model entity for one virus following a shared immutable route.
 * Health, alive state, slow factor, and this virus's own Route.Cursor change
 * during Game ticks. EnemyView reads an EnemySnapshot instead of this object.
 */
public final class Enemy {
  private final int id;
  private final EnemyType type;
  private final Route route;
  private final int routeIndex;
  private final Route.Cursor cursor;
  private int health;
  private boolean alive = true;
  private double slowFactor = 1;

  public Enemy(int id, EnemyType type, Route route, int routeIndex) {
    if (type == null || route == null) {
      throw new IllegalArgumentException("Enemy type and route are required");
    }
    if (routeIndex < 0) {
      throw new IllegalArgumentException("Route index cannot be negative");
    }
    this.id = id;
    this.type = type;
    this.route = route;
    this.routeIndex = routeIndex;
    this.cursor = route.cursor();
    this.health = type.health();
  }

  /** Convenience constructor for small scenarios and tests. */
  public Enemy(int id, EnemyType type, Route route) {
    this(id, type, route, 0);
  }

  /** Convenience constructor for small scenarios and tests. */
  public Enemy(EnemyType type, Route route) {
    this(0, type, route, 0);
  }

  public int id() {
    return id;
  }

  public EnemyType type() {
    return type;
  }

  public Route route() {
    return route;
  }

  public int routeIndex() {
    return routeIndex;
  }

  public Point position() {
    return cursor.position();
  }

  public int health() {
    return health;
  }

  public int maxHealth() {
    return type.health();
  }

  public boolean isAlive() {
    return alive;
  }

  /** Base speed before firewall modifiers, in pixels per second. */
  public double speed() {
    return type.speed();
  }

  public double slowFactor() {
    return slowFactor;
  }

  public double currentSpeed() {
    return speed() * slowFactor;
  }

  public int reward() {
    return type.reward();
  }

  public int cpuDamage() {
    return type.cpuDamage();
  }

  /** Distance travelled in pixels along this route. */
  public double distanceTravelled() {
    return cursor.distance();
  }

  /** Normalized route progress in the range 0..1. */
  public double progress() {
    return cursor.progress();
  }

  public boolean isAtCpu() {
    return cursor.isComplete();
  }

  /** Moves forward by a distance in pixels, following every waypoint. */
  public boolean move(double distancePixels) {
    return cursor.advance(distancePixels);
  }

  /** Advances for a duration using the current firewall speed multiplier. */
  public boolean advance(double seconds) {
    if (seconds < 0 || Double.isNaN(seconds) || Double.isInfinite(seconds)) {
      throw new IllegalArgumentException("Time must be finite and non-negative");
    }
    return move(currentSpeed() * seconds);
  }

  /** Applies damage and returns true when this virus is dead. */
  public boolean takeDamage(int amount) {
    if (amount < 0) {
      throw new IllegalArgumentException("Damage cannot be negative");
    }
    if (!alive) {
      return true;
    }
    health = Math.max(0, health - amount);
    if (health == 0) {
      alive = false;
    }
    return !alive;
  }

  void setSlowFactor(double slowFactor) {
    if (slowFactor <= 0 || slowFactor > 1 || Double.isNaN(slowFactor)) {
      throw new IllegalArgumentException("Slow factor must be in (0, 1]");
    }
    this.slowFactor = slowFactor;
  }

  void kill() {
    health = 0;
    alive = false;
  }

  public EnemySnapshot snapshot() {
    return new EnemySnapshot(id, type, position(), health, maxHealth(), routeIndex,
        distanceTravelled(), progress(), speed(), currentSpeed(), slowFactor,
        reward(), cpuDamage(), alive);
  }
}
