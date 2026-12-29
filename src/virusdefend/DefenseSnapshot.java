package virusdefend;

/**
 * Immutable defense state for the board and upgrade panel.
 * Derived values such as range and upgrade cost are copied too, so views do not
 * need to mutate or recalculate the model's {@link Defense}.
 */
public record DefenseSnapshot(int id, DefenseType type, Point position, int socketIndex,
    int level, double range, int damage, double reload, double cooldown,
    double slowFactor, double blastRadius, double projectileSpeed, int upgradeCost) {}
