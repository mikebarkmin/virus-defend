package virusdefend;

/**
 * Virus content for the first release. Enum constructor arguments are health,
 * speed in board pixels/second, kill reward in credits, and CPU damage.
 * Change these values to balance the model, not the sprite views.
 */
public enum EnemyType {
  BIT_BUG(3, 34, 12, 1),
  WORM(2, 58, 14, 1);

  private final int health;
  private final double speed;
  private final int reward;
  private final int cpuDamage;

  EnemyType(int health, double speed, int reward, int cpuDamage) {
    this.health = health;
    this.speed = speed;
    this.reward = reward;
    this.cpuDamage = cpuDamage;
  }

  public int health() {
    return health;
  }

  /** Base movement speed in board pixels per second. */
  public double speed() {
    return speed;
  }

  public int reward() {
    return reward;
  }

  public int cpuDamage() {
    return cpuDamage;
  }
}
