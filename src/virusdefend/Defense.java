package virusdefend;

/**
 * Mutable model entity for a defense occupying one fixed socket.
 * Position and socket index stay fixed; level and cooldown can change. Stats
 * come from DefenseType, while Game.upgrade enforces phase and credit rules.
 */
public final class Defense {
  private final int id;
  private final DefenseType type;
  private final Point position;
  private final int socketIndex;
  private int level;
  private double cooldown;

  public Defense(int id, DefenseType type, Point position, int socketIndex) {
    this(id, type, position, socketIndex, 1);
  }

  public Defense(int id, DefenseType type, Point position, int socketIndex, int level) {
    if (type == null || position == null) {
      throw new IllegalArgumentException("Defense type and position are required");
    }
    if (socketIndex < -1) {
      throw new IllegalArgumentException("Invalid socket index");
    }
    if (level < 1 || level > DefenseType.MAX_LEVEL) {
      throw new IllegalArgumentException("Defense level must be 1..3");
    }
    this.id = id;
    this.type = type;
    this.position = position;
    this.socketIndex = socketIndex;
    this.level = level;
  }

  public int id() {
    return id;
  }

  public DefenseType type() {
    return type;
  }

  public Point position() {
    return position;
  }

  public int socketIndex() {
    return socketIndex;
  }

  public int level() {
    return level;
  }

  public double range() {
    return type.range(level);
  }

  public int damage() {
    return type.damage(level);
  }

  public double reload() {
    return type.reload(level);
  }

  public double slowFactor() {
    return type.slowFactor(level);
  }

  public double blastRadius() {
    return type.blastRadius(level);
  }

  public double projectileSpeed() {
    return type.projectileSpeed(level);
  }

  public double cooldown() {
    return cooldown;
  }

  public int upgradeCost() {
    return type.upgradeCost(level);
  }

  public boolean isMaxLevel() {
    return level >= DefenseType.MAX_LEVEL;
  }

  /** Raises the level without handling credits; players use Game.upgrade(int). */
  boolean upgrade() {
    if (isMaxLevel()) {
      return false;
    }
    level++;
    return true;
  }

  void setCooldown(double cooldown) {
    this.cooldown = Math.max(0, cooldown);
  }

  public DefenseSnapshot snapshot() {
    return new DefenseSnapshot(id, type, position, socketIndex, level, range(), damage(),
        reload(), cooldown, slowFactor(), blastRadius(), projectileSpeed(), upgradeCost());
  }
}
