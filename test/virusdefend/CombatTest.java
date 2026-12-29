package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CombatTest {
  @Test
  void targetingPrefersTheFurthestAlongRouteAndBreaksTiesById() {
    Game game = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(500, 0));
    game.build(0, DefenseType.PULSE);
    Enemy earlier = CoreTestFixtures.spawn(game, EnemyType.BIT_BUG, 0, 450);
    Enemy further = CoreTestFixtures.spawn(game, EnemyType.WORM, 0, 500);
    assertSame(further, game.selectTarget(0));
    assertSame(further, game.selectTarget(game.defenseAt(0)));

    Game tied = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(500, 0));
    tied.build(0, DefenseType.PULSE);
    Enemy first = CoreTestFixtures.spawn(tied, EnemyType.BIT_BUG, 0, 500);
    CoreTestFixtures.spawn(tied, EnemyType.BIT_BUG, 0, 500);
    assertSame(first, tied.selectTarget(0));
    assertTrue(earlier.isAlive());
  }

  @Test
  void targetingIgnoresOutOfRangeAndDeadViruses() {
    Game game = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(500, 0));
    game.build(0, DefenseType.PULSE);
    Enemy outside = CoreTestFixtures.spawn(game, EnemyType.BIT_BUG, 0, 100);
    assertNull(game.selectTarget(0));
    Enemy inside = CoreTestFixtures.spawn(game, EnemyType.BIT_BUG, 0, 500);
    inside.takeDamage(99);
    assertNull(game.selectTarget(0));
    assertTrue(outside.isAlive());
  }

  @Test
  void pulseFiresHomingProjectilesAndAwardsKillReward() {
    Game game = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(100, 50));
    game.build(0, DefenseType.PULSE);
    Enemy target = CoreTestFixtures.spawn(game, EnemyType.BIT_BUG, 0, 100);
    game.drainEvents();

    game.tick(0.01);
    assertEquals(1, CoreTestFixtures.count(game, GameEvent.Type.SHOT));
    assertEquals(1, game.projectiles().size());
    Projectile projectile = game.projectiles().get(0);
    assertEquals(target.id(), projectile.targetId());
    assertEquals(100, projectile.position().x(), 1e-9);
    assertTrue(projectile.position().y() < 50);
    game.tick(0.01);
    assertTrue(projectile.position().x() > 100);

    for (int i = 0; i < 300 && target.isAlive(); i++) {
      game.tick(0.01);
    }
    assertFalse(target.isAlive());
    assertEquals(1, game.totalKills());
    assertEquals(0, game.totalLeaks());
    assertEquals(10_000 - 50 + 12, game.credits());
    assertEquals(1, CoreTestFixtures.count(game, GameEvent.Type.DEATH));
    assertTrue(game.projectiles().isEmpty());
  }

  @Test
  void empDamagesEveryVirusAroundTheTargetNotJustTheTarget() {
    Game game = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(100, 0));
    game.build(0, DefenseType.EMP);
    Enemy target = CoreTestFixtures.spawn(game, EnemyType.BIT_BUG, 0, 150);
    Enemy near = CoreTestFixtures.spawn(game, EnemyType.WORM, 0, 180);
    Enemy outside = CoreTestFixtures.spawn(game, EnemyType.WORM, 0, 200);
    game.drainEvents();

    game.tick(0.001);
    assertEquals(1, CoreTestFixtures.count(game, GameEvent.Type.EMP_BLAST));
    assertEquals(1, target.health());
    assertFalse(near.isAlive());
    assertEquals(2, outside.health());
    assertEquals(1, game.totalKills());
    assertEquals(10_000 - 90 + 14, game.credits());
    GameEvent blast = game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.EMP_BLAST).findFirst().orElseThrow();
    assertEquals(target.id(), blast.targetId());
    assertEquals(new Point(150, 0), blast.targetPosition());
  }

  @Test
  void firewallSlowsInsideItsFieldWithoutDoingDamage() {
    Game game = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(100, 50));
    game.build(0, DefenseType.FIREWALL);
    Enemy worm = CoreTestFixtures.spawn(game, EnemyType.WORM, 0, 100);
    game.drainEvents();

    game.tick(0.1);
    assertEquals(100 + 58 * 0.55 * 0.1, worm.distanceTravelled(), 1e-6);
    assertEquals(2, worm.health());
    assertEquals(0.55, game.firewallSlowAt(worm.position()), 1e-9);
    assertEquals(0, CoreTestFixtures.count(game, GameEvent.Type.SHOT));
    assertEquals(0, CoreTestFixtures.count(game, GameEvent.Type.DEATH));
  }

  @Test
  void firewallUpgradesStrengthenSlowAndOutsideFieldIsUnaffected() {
    Game game = CoreTestFixtures.runningGame(CoreTestFixtures.straightRoute(), new Point(100, 50));
    game.build(0, DefenseType.FIREWALL);
    game.upgrade(0);
    game.upgrade(0);
    Enemy inside = CoreTestFixtures.spawn(game, EnemyType.WORM, 0, 100);
    Enemy outside = CoreTestFixtures.spawn(game, EnemyType.WORM, 0, 500);
    game.tick(0.1);
    assertEquals(100 + 58 * 0.35 * 0.1, inside.distanceTravelled(), 1e-6);
    assertEquals(500 + 58 * 0.1, outside.distanceTravelled(), 1e-6);
    assertEquals(0.35, game.firewallSlowAt(inside.position()), 1e-9);
    assertEquals(1, game.firewallSlowAt(outside.position()), 1e-9);
  }

  @Test
  void cpuContactRemovesOneVirusAndConsumesShieldFirst() {
    Game game = contactGame(new Component(), 1);
    game.tick(1);
    assertEquals(2, game.cpu().shield());
    assertEquals(3, game.cpu().integrity());
    assertTrue(game.enemies().isEmpty());
    assertEquals(1, game.totalLeaks());
    assertEquals(0, game.totalKills());
    assertEquals(Phase.BUILD, game.phase());
    assertEquals(1, CoreTestFixtures.count(game, GameEvent.Type.CPU_HIT));
    assertEquals(0, CoreTestFixtures.count(game, GameEvent.Type.DEATH));
    GameEvent hit = game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.CPU_HIT).findFirst().orElseThrow();
    assertEquals(1, hit.shieldDamage());
    assertEquals(0, hit.integrityDamage());
    assertEquals(new Point(10, 0), hit.position());
  }

  @Test
  void cpuContactOverflowCarriesFromShieldIntoIntegrity() {
    Game game = contactGame(new Component(1, 1, 3, 3), 2);
    game.tick(1);
    assertEquals(Phase.LOST, game.phase());
    assertEquals(2, game.totalLeaks());
    assertTrue(game.enemies().isEmpty());
    List<GameEvent> hits = game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.CPU_HIT).toList();
    assertEquals(2, hits.size());
    assertEquals(1, hits.get(0).shieldDamage());
    assertEquals(0, hits.get(0).integrityDamage());
    assertEquals(0, hits.get(1).shieldDamage());
    assertEquals(1, hits.get(1).integrityDamage());
    assertEquals(1, hits.get(0).component().integrity());
    assertEquals(0, hits.get(1).component().integrity());
  }

  @Test
  void infectionLossIsImmediateAndStopsLaterContactAndWaveClear() {
    Game game = contactGame(new Component(0, 1, 3, 3), 2);
    game.tick(1);
    assertEquals(Phase.LOST, game.phase());
    assertTrue(game.cpu().isInfected());
    assertEquals(0, game.cpu().integrity());
    assertEquals(1, game.totalLeaks());
    assertEquals(1, game.enemies().size());
    assertEquals(1, CoreTestFixtures.count(game, GameEvent.Type.CPU_HIT));
    assertEquals(0, CoreTestFixtures.count(game, GameEvent.Type.WAVE_CLEAR));
    assertEquals(1, game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.TRANSITION && e.toPhase() == Phase.LOST).count());

    long tick = game.tickCount();
    Point remainingPosition = game.enemies().get(0).position();
    game.tick(1);
    assertEquals(tick, game.tickCount());
    assertEquals(remainingPosition, game.enemies().get(0).position());
    assertFalse(game.startWave());
  }

  private static Game contactGame(Component cpu, int enemyCount) {
    Route route = new Route(new Point(0, 0), new Point(10, 0));
    List<SpawnDefinition> spawns = new ArrayList<>();
    for (int i = 0; i < enemyCount; i++) {
      spawns.add(new SpawnDefinition(EnemyType.BIT_BUG, 0, 0));
    }
    WaveDefinition first = new WaveDefinition(1, enemyCount, 0, 1, 0, spawns);
    WaveDefinition second = new WaveDefinition(2, 0, 0, 1, 0);
    Level level = new Level(List.of(route), List.of(), new Point(10, 0), List.of(first, second));
    Game game = new Game(level, cpu, 0);
    assertTrue(game.startWave());
    game.drainEvents();
    return game;
  }
}
