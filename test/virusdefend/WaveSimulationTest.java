package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WaveSimulationTest {
  @Test
  void allFiveWaveTransitionsReachBuildThenWin() {
    List<WaveDefinition> waves = new ArrayList<>();
    for (int i = 1; i <= 5; i++) {
      waves.add(new WaveDefinition(i, 0, 0, 1, 10 + i));
    }
    Level level = new Level(Level.ROUTES, Level.SOCKET_CENTERS, Level.CPU_CENTER, waves);
    Game game = new Game(level, 0);
    for (int i = 1; i <= 5; i++) {
      assertEquals(Phase.BUILD, game.phase());
      assertEquals(i, game.wave());
      assertTrue(game.startWave());
      assertEquals(Phase.RUNNING, game.phase());
      game.tick();
      assertEquals(i, game.completedWaves());
      if (i < 5) {
        assertEquals(Phase.BUILD, game.phase());
        assertEquals(i + 1, game.wave());
      } else {
        assertEquals(Phase.WON, game.phase());
        assertEquals(5, game.wave());
      }
    }
    assertFalse(game.startWave());
    assertEquals(5, game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.WAVE_CLEAR).count());
    assertEquals(10, game.events().stream()
        .filter(e -> e.type() == GameEvent.Type.TRANSITION).count());
    assertEquals(11 + 12 + 13 + 14 + 15, game.credits());
  }

  @Test
  void waveClearBonusIsPaidOnceAndKillRewardsAreNotPaidForLeaks() {
    Route route = new Route(new Point(0, 0), new Point(10, 0));
    WaveDefinition first = new WaveDefinition(1, 1, 0, 1, 17,
        List.of(new SpawnDefinition(EnemyType.BIT_BUG, 0, 0)));
    WaveDefinition second = new WaveDefinition(2, 0, 0, 1, 0);
    Level level = new Level(List.of(route), List.of(), new Point(10, 0), List.of(first, second));
    Game game = new Game(level, 4);
    game.startWave();
    game.tick(1);
    assertEquals(Phase.BUILD, game.phase());
    assertEquals(21, game.credits());
    assertEquals(1, game.totalLeaks());
    assertEquals(0, game.totalKills());
    assertEquals(1, CoreTestFixtures.count(game, GameEvent.Type.WAVE_CLEAR));
    int credits = game.credits();
    game.tick();
    assertEquals(credits, game.credits());
  }

  @Test
  void noDefenseRunLosesImmediatelyWhenIntegrityReachesZero() {
    Game game = new Game();
    game.startWave();
    int ticks = 0;
    while (game.phase() == Phase.RUNNING && ticks < 20_000) {
      game.tick();
      ticks++;
    }
    assertEquals(Phase.LOST, game.phase());
    assertTrue(game.cpu().isInfected());
    assertEquals(0, game.cpu().integrity());
    assertEquals(6, game.totalLeaks());
    assertEquals(0, game.totalKills());
    assertTrue(ticks < 20_000);
  }

  @Test
  void deterministicReleaseStrategyWinsAllFiveRealWaves() {
    Game first = new Game();
    Game second = new Game();
    playReleaseStrategy(first);
    playReleaseStrategy(second);

    assertEquals(Phase.WON, first.phase());
    assertEquals(Phase.WON, second.phase());
    assertEquals(5, first.completedWaves());
    assertEquals(114, first.totalKills());
    assertEquals(0, first.totalLeaks());
    assertEquals(3, first.cpu().shield());
    assertEquals(3, first.cpu().integrity());
    assertEquals(first.snapshot(), second.snapshot());
    assertEquals(first.credits(), second.credits());
    assertEquals(first.tickCount(), second.tickCount());
  }

  @Test
  void fixedAdvanceAndRepeatedFixedTicksProduceTheSameResult() {
    Game stepped = new Game();
    Game accumulated = new Game();
    stepped.build(1, DefenseType.PULSE);
    accumulated.build(1, DefenseType.PULSE);
    stepped.build(9, DefenseType.FIREWALL);
    accumulated.build(9, DefenseType.FIREWALL);
    stepped.startWave();
    accumulated.startWave();
    for (int i = 0; i < 120; i++) {
      stepped.tick();
    }
    accumulated.advance(2);
    assertEquals(stepped.snapshot(), accumulated.snapshot());
  }

  /** A fixed, human-plausible opening and purchase order used as a balance bot. */
  private static void playReleaseStrategy(Game game) {
    assertTrue(game.build(1, DefenseType.PULSE));
    assertTrue(game.build(9, DefenseType.FIREWALL));
    int[] purchaseOrder = {4, 10, 2, 5, 0, 8, 3, 6, 11, 7};
    for (int wave = 1; wave <= 5; wave++) {
      assertEquals(Phase.BUILD, game.phase());
      assertTrue(game.startWave());
      int ticks = 0;
      while (game.phase() == Phase.RUNNING && ticks < 20_000) {
        game.tick();
        ticks++;
      }
      assertTrue(ticks < 20_000, "wave did not finish");
      if (game.phase() == Phase.WON) {
        break;
      }
      assertEquals(Phase.BUILD, game.phase());
      for (int socket : purchaseOrder) {
        if (game.credits() >= DefenseType.PULSE.cost() && game.defenseAt(socket) == null) {
          assertTrue(game.build(socket, DefenseType.PULSE));
        }
      }
      for (int socket = 0; socket < Level.SOCKET_CENTERS.size(); socket++) {
        Defense defense = game.defenseAt(socket);
        if (defense != null && defense.type() == DefenseType.PULSE) {
          game.upgrade(socket);
          game.upgrade(socket);
        }
      }
    }
  }
}
