package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class WaveDefinitionTest {
  @Test
  void releaseWaveTableMatchesDesignCountsAndIntervals() {
    List<WaveDefinition> waves = Level.defaultWaves();
    assertEquals(5, waves.size());
    int[] bits = {8, 10, 14, 18, 24};
    int[] worms = {0, 4, 8, 12, 16};
    double[] intervals = {1.10, 0.90, 0.75, 0.62, 0.50};
    for (int i = 0; i < waves.size(); i++) {
      WaveDefinition wave = waves.get(i);
      assertEquals(i + 1, wave.number());
      assertEquals(bits[i], wave.bitBugCount());
      assertEquals(worms[i], wave.wormCount());
      assertEquals(bits[i] + worms[i], wave.totalEnemies());
      assertEquals(intervals[i], wave.spawnInterval(), 1e-9);
      assertEquals(bits[i] + worms[i], wave.spawns().size());
      assertTrue(wave.clearBonus() > 0);
    }
  }

  @Test
  void routePatternsAreDeterministicAndFollowLaneRules() {
    List<WaveDefinition> waves = Level.defaultWaves();
    for (int i = 0; i < waves.get(0).spawns().size(); i++) {
      assertEquals(i % 2, waves.get(0).spawns().get(i).routeIndex());
      assertEquals(EnemyType.BIT_BUG, waves.get(0).spawns().get(i).type());
    }
    for (int i = 0; i < waves.get(1).spawns().size(); i++) {
      assertEquals(i % 3, waves.get(1).spawns().get(i).routeIndex());
    }
    for (SpawnDefinition spawn : waves.get(2).spawns()) {
      if (spawn.type() == EnemyType.WORM) {
        assertEquals(1, spawn.routeIndex());
      }
    }
    for (int waveIndex = 3; waveIndex < 5; waveIndex++) {
      boolean[] seen = new boolean[3];
      for (SpawnDefinition spawn : waves.get(waveIndex).spawns()) {
        seen[spawn.routeIndex()] = true;
      }
      assertArrayEquals(new boolean[] {true, true, true}, seen);
    }
    assertEquals(waves.get(4).spawns(), Level.defaultWaves().get(4).spawns());
  }

  @Test
  void spawnTimesUseTheSpecifiedFixedInterval() {
    WaveDefinition wave = Level.defaultWaves().get(0);
    for (int i = 0; i < wave.spawns().size(); i++) {
      assertEquals(i * 1.10, wave.spawns().get(i).time(), 1e-9);
    }
  }

  @Test
  void explicitSchedulesValidateCountsAndOrdering() {
    assertThrows(IllegalArgumentException.class, () -> new WaveDefinition(1, 1, 0, 1, 0,
        List.of(new SpawnDefinition(EnemyType.WORM, 0, 0))));
    assertThrows(IllegalArgumentException.class, () -> WaveDefinition.of(1,
        List.of(
            new SpawnDefinition(EnemyType.BIT_BUG, 0, 2),
            new SpawnDefinition(EnemyType.BIT_BUG, 0, 1)), 1, 0));
  }
}
