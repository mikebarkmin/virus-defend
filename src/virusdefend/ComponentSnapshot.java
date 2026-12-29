package virusdefend;

/**
 * Immutable shield/integrity state carried by events and rendering snapshots.
 * Events and views therefore describe the same component values at one moment.
 */
public record ComponentSnapshot(int shield, int integrity, int maxShield,
    int maxIntegrity, boolean infected) {}
