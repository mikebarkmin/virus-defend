package virusdefend;

import java.util.List;

/** Package-private scenario helpers; production spawning remains wave-driven. */
final class CoreTestFixtures {
  private CoreTestFixtures() {}

  static Game runningGame(Route route, Point socket) {
    return runningGame(List.of(route), List.of(socket));
  }

  static Game runningGame(List<Route> routes, List<Point> sockets) {
    // A far-future scheduled spawn keeps the scenario in RUNNING after a
    // manually placed scenario enemy dies.  It never fires in these tests.
    WaveDefinition pending = WaveDefinition.of(1,
        List.of(new SpawnDefinition(EnemyType.BIT_BUG, 0, 10_000)), 1, 0);
    Level level = new Level(routes, sockets, new Point(10_000, 0), List.of(pending));
    Game game = new Game(level, 10_000);
    if (!game.startWave()) {
      throw new AssertionError("Scenario could not start");
    }
    game.drainEvents();
    return game;
  }

  static Enemy spawn(Game game, EnemyType type, int routeIndex, double distance) {
    Enemy enemy = game.spawnEnemy(type, routeIndex);
    enemy.move(distance);
    return enemy;
  }

  static Route straightRoute() {
    return new Route(new Point(0, 0), new Point(1_000, 0));
  }

  static long count(Game game, GameEvent.Type type) {
    return game.events().stream().filter(event -> event.type() == type).count();
  }
}
