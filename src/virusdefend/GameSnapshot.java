package virusdefend;

import java.util.List;

/**
 * An immutable photo of the complete game at one moment.
 *
 * <p>A Java record gives us read-only accessors such as {@code credits()} and
 * {@code enemies()}. The compact constructor copies every entity list with
 * {@link List#copyOf(List)}. Consequently, later simulation ticks cannot change
 * a snapshot already being drawn, and a view cannot accidentally mutate the
 * model through one of these lists. Entity snapshots are immutable photos too;
 * the mutable objects remain inside {@link Game}.
 */
public record GameSnapshot(long tick, double time, Phase phase, int wave,
    int activeWave, int completedWaves, int credits, ComponentSnapshot cpu,
    Point cpuPosition, List<Route> routes, List<Point> sockets,
    List<EnemySnapshot> enemies, List<DefenseSnapshot> defenses,
    List<ProjectileSnapshot> projectiles, int spawnedEnemies, int totalEnemies,
    int remainingSpawns) {
  public GameSnapshot {
    routes = List.copyOf(routes);
    sockets = List.copyOf(sockets);
    enemies = List.copyOf(enemies);
    defenses = List.copyOf(defenses);
    projectiles = List.copyOf(projectiles);
  }
}
