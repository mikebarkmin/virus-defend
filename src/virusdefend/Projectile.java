package virusdefend;

/**
 * Mutable model entity for a homing Pulse projectile.
 * Stable source/target IDs connect it to a defense and virus. advance() only
 * moves toward the target and reports a hit; Game applies the actual damage.
 */
public final class Projectile {
  private final int id;
  private final int sourceId;
  private final int targetId;
  private final double speed;
  private final int damage;
  private Point position;

  public Projectile(int id, int sourceId, int targetId, Point position,
      double speed, int damage) {
    if (position == null) {
      throw new IllegalArgumentException("Projectile position is required");
    }
    if (speed <= 0 || Double.isNaN(speed) || Double.isInfinite(speed)) {
      throw new IllegalArgumentException("Projectile speed must be finite and positive");
    }
    if (damage < 0) {
      throw new IllegalArgumentException("Projectile damage cannot be negative");
    }
    this.id = id;
    this.sourceId = sourceId;
    this.targetId = targetId;
    this.position = position;
    this.speed = speed;
    this.damage = damage;
  }

  public int id() {
    return id;
  }

  public int sourceId() {
    return sourceId;
  }

  public int targetId() {
    return targetId;
  }

  public Point position() {
    return position;
  }

  public double speed() {
    return speed;
  }

  public int damage() {
    return damage;
  }

  /** Moves toward the target's current position and reports collision. */
  boolean advance(Point target, double seconds, double hitRadius) {
    double step = speed * seconds;
    double distance = position.distanceTo(target);
    if (distance <= step + hitRadius) {
      position = target;
      return true;
    }
    position = position.moveTowards(target, step);
    return false;
  }

  public ProjectileSnapshot snapshot() {
    return new ProjectileSnapshot(id, sourceId, targetId, position, speed, damage);
  }
}
