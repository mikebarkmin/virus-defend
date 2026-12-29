package virusdefend;

/**
 * One deterministic spawn: virus kind, zero-based route index, and time in
 * seconds from the start of the wave. Record accessors are type(), routeIndex(),
 * and time(); the compact constructor rejects invalid values.
 */
public record SpawnDefinition(EnemyType type, int routeIndex, double time) {
  public SpawnDefinition {
    if (type == null) {
      throw new IllegalArgumentException("Spawn type cannot be null");
    }
    if (routeIndex < 0) {
      throw new IllegalArgumentException("Route index cannot be negative");
    }
    if (time < 0 || Double.isNaN(time) || Double.isInfinite(time)) {
      throw new IllegalArgumentException("Spawn time must be finite and non-negative");
    }
  }
}
