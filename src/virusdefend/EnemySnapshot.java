package virusdefend;

/**
 * Immutable enemy state copied from the model for rendering.
 * Position, health, route progress, and slow factor are values from one tick,
 * not live references to a mutable {@link Enemy}.
 */
public record EnemySnapshot(int id, EnemyType type, Point position, int health,
    int maxHealth, int routeIndex, double distanceTravelled, double progress,
    double speed, double currentSpeed, double slowFactor, int reward,
    int cpuDamage, boolean alive) {}
