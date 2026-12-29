package virusdefend;

/**
 * Immutable homing-projectile state for rendering.
 * Stable source/target IDs let BoardViews find the corresponding sprites
 * without retaining mutable model objects.
 */
public record ProjectileSnapshot(int id, int sourceId, int targetId, Point position,
    double speed, int damage) {}
