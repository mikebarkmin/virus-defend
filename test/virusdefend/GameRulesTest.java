package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class GameRulesTest {
  @Test
  void initialStateIsBuildPhaseWithStartingEconomyAndSharedLayout() {
    Game game = new Game();
    assertEquals(Phase.BUILD, game.phase());
    assertEquals(1, game.wave());
    assertEquals(0, game.completedWaves());
    assertEquals(120, game.credits());
    assertEquals(3, game.cpu().shield());
    assertEquals(3, game.cpu().integrity());
    assertEquals(3, game.routes().size());
    assertEquals(12, game.sockets().size());
    assertTrue(game.enemies().isEmpty());
    assertTrue(game.defenses().isEmpty());
    assertTrue(game.projectiles().isEmpty());
    assertEquals(Level.CPU_CENTER, game.snapshot().cpuPosition());
  }

  @Test
  void buildingChargesCostOccupiesSocketAndEmitsFact() {
    Game game = new Game();
    assertTrue(game.build(0, DefenseType.PULSE));
    assertEquals(70, game.credits());
    assertNotNull(game.defenseAt(0));
    assertEquals(DefenseType.PULSE, game.defenseAt(0).type());
    assertFalse(game.build(0, DefenseType.EMP));
    assertTrue(game.build(1, DefenseType.FIREWALL));
    assertEquals(0, game.credits());
    assertFalse(game.build(2, DefenseType.EMP));
    assertFalse(game.build(-1, DefenseType.PULSE));
    assertFalse(game.build(12, DefenseType.PULSE));

    List<GameEvent> events = game.drainEvents();
    assertEquals(2, events.stream().filter(e -> e.type() == GameEvent.Type.BUILD).count());
    GameEvent first = events.get(0);
    assertEquals(GameEvent.Type.BUILD, first.type());
    assertEquals(50, first.amount());
    assertEquals(70, first.credits());
    assertEquals(0, first.socketIndex());
    assertEquals(DefenseType.PULSE, first.defenseType());
    assertTrue(game.events().isEmpty());
  }

  @Test
  void upgradesHaveThreeLevelsRisingCostsAndBetterStats() {
    Game game = new Game(1_000);
    assertTrue(game.build(0, DefenseType.PULSE));
    Defense defense = game.defenseAt(0);
    int id = defense.id();
    double range1 = defense.range();
    double reload1 = defense.reload();
    assertEquals(1, defense.damage());
    assertTrue(game.upgradeDefense(id));
    assertEquals(2, defense.level());
    assertEquals(2, defense.damage());
    assertTrue(defense.range() > range1);
    assertTrue(defense.reload() < reload1);
    int cost2 = defense.upgradeCost();
    assertTrue(game.upgrade(0));
    assertEquals(3, defense.level());
    assertEquals(3, defense.damage());
    assertEquals(0, defense.upgradeCost());
    assertFalse(game.upgrade(0));
    assertTrue(cost2 > DefenseType.PULSE.upgradeCost(1));
    assertEquals(2, game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.UPGRADE).count());
    assertEquals(3, game.events().get(game.events().size() - 1).level());
  }

  @Test
  void buildingAndUpgradingAreAllowedWhileRunningButWaveStartIsNot() {
    Game game = new Game();
    assertTrue(game.startWave());
    assertEquals(Phase.RUNNING, game.phase());
    assertFalse(game.startWave());
    assertTrue(game.build(0, DefenseType.PULSE));
    assertTrue(game.upgrade(0));
    assertEquals(2, game.defenseAt(0).level());
    game.cpu().takeDamage(1);
    assertFalse(game.repairShield());
    assertFalse(game.repairIntegrity());
  }

  @Test
  void repairsAreBuildOnlyChargeTheDesignCostsAndCapAtFull() {
    Game game = new Game();
    game.cpu().takeDamage(1);
    assertTrue(game.repairShield());
    assertEquals(100, game.credits());
    assertEquals(3, game.cpu().shield());
    assertFalse(game.repairShield());

    game.cpu().takeDamage(4);
    assertEquals(0, game.cpu().shield());
    assertEquals(2, game.cpu().integrity());
    assertTrue(game.repairIntegrity());
    assertEquals(65, game.credits());
    assertEquals(3, game.cpu().integrity());
    assertFalse(game.repairIntegrity());

    GameEvent repair = game.events().get(game.events().size() - 1);
    assertEquals(GameEvent.Type.REPAIR, repair.type());
    assertEquals(GameEvent.RepairType.INTEGRITY, repair.repairType());
    assertEquals(35, repair.amount());
    assertEquals(65, repair.credits());

    Game poor = new Game(0);
    poor.cpu().takeDamage(1);
    assertFalse(poor.repairShield());
    assertEquals(2, poor.cpu().shield());
  }

  @Test
  void shieldDoesNotRegenerateAutomaticallyBetweenWaves() {
    WaveDefinition empty = new WaveDefinition(1, 0, 0, 1, 0);
    Level level = new Level(Level.ROUTES, Level.SOCKET_CENTERS, Level.CPU_CENTER,
        List.of(empty));
    Game game = new Game(level);
    game.cpu().takeDamage(1);
    assertEquals(2, game.cpu().shield());
    game.startWave();
    game.tick();
    assertEquals(Phase.WON, game.phase());
    assertEquals(2, game.cpu().shield());
  }

  @Test
  void eventDrainIsOrderedClearingAndReadOnly() {
    Game game = new Game();
    game.build(0, DefenseType.PULSE);
    game.upgrade(0);
    List<GameEvent> drained = game.drainEvents();
    assertEquals(2, drained.size());
    assertEquals(GameEvent.Type.BUILD, drained.get(0).type());
    assertEquals(GameEvent.Type.UPGRADE, drained.get(1).type());
    assertThrows(UnsupportedOperationException.class,
        () -> drained.add(drained.get(0)));
    assertTrue(game.drainEvents().isEmpty());
    assertThrows(UnsupportedOperationException.class,
        () -> game.enemies().add(new Enemy(EnemyType.BIT_BUG, Level.UPPER_ROUTE)));
  }

  @Test
  void snapshotsAreImmutableAndReflectCurrentState() {
    Game game = new Game();
    game.build(0, DefenseType.PULSE);
    GameSnapshot snapshot = game.snapshot();
    assertEquals(70, snapshot.credits());
    assertEquals(1, snapshot.defenses().size());
    assertEquals(Level.SOCKET_CENTERS, snapshot.sockets());
    assertThrows(UnsupportedOperationException.class,
        () -> snapshot.defenses().add(snapshot.defenses().get(0)));
    assertThrows(UnsupportedOperationException.class,
        () -> snapshot.sockets().add(new Point(0, 0)));
    game.upgrade(0);
    assertEquals(1, snapshot.defenses().get(0).level());
    assertEquals(2, game.snapshot().defenses().get(0).level());
  }

  @Test
  void fixedTickSpawnsDeterministicallyAndNeverUsesWallClock() {
    WaveDefinition wave = new WaveDefinition(1, 3, 0, 0.5, 0,
        List.of(
            new SpawnDefinition(EnemyType.BIT_BUG, 0, 0),
            new SpawnDefinition(EnemyType.BIT_BUG, 0, 0.5),
            new SpawnDefinition(EnemyType.BIT_BUG, 0, 1.0)));
    Route route = new Route(new Point(0, 0), new Point(10_000, 0));
    Level level = new Level(List.of(route), List.of(), new Point(10_000, 0), List.of(wave));
    Game game = new Game(level);
    game.startWave();
    assertTrue(game.enemies().isEmpty());
    game.tick(0.1);
    assertEquals(1, game.enemies().size());
    game.tick(0.39);
    assertEquals(1, game.enemies().size());
    game.tick(0.02);
    assertEquals(2, game.enemies().size());
    assertEquals(3, game.tickCount());
    assertEquals(0.51, game.time(), 1e-9);
    assertEquals(EnemyType.BIT_BUG, game.enemies().get(0).type());
  }
}
