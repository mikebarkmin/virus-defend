package virusdefend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable wave content and its deterministic spawn schedule.
 * The declared virus counts are validated against the spawn list. Each spawn
 * has a zero-based route index and a time in seconds from the wave start; the
 * clear bonus is paid once when every spawn has resolved.
 */
public final class WaveDefinition {
  private final int number;
  private final int bitBugCount;
  private final int wormCount;
  private final double spawnInterval;
  private final int clearBonus;
  private final List<SpawnDefinition> spawns;

  /** Builds a wave using the release's route/type pattern for its number. */
  public WaveDefinition(int number, int bitBugCount, int wormCount,
      double spawnInterval, int clearBonus) {
    this(number, bitBugCount, wormCount, spawnInterval, clearBonus,
        createSpawns(number, bitBugCount, wormCount, spawnInterval));
  }

  /** Builds a wave with an explicit schedule, useful for scenarios and tests. */
  public WaveDefinition(int number, int bitBugCount, int wormCount,
      double spawnInterval, int clearBonus, List<SpawnDefinition> spawns) {
    if (number < 1) {
      throw new IllegalArgumentException("Wave numbers are one-based");
    }
    if (bitBugCount < 0 || wormCount < 0) {
      throw new IllegalArgumentException("Wave counts cannot be negative");
    }
    if (spawnInterval <= 0 || Double.isNaN(spawnInterval) || Double.isInfinite(spawnInterval)) {
      throw new IllegalArgumentException("Spawn interval must be finite and positive");
    }
    if (clearBonus < 0) {
      throw new IllegalArgumentException("Wave bonus cannot be negative");
    }
    if (spawns == null) {
      throw new IllegalArgumentException("Spawns cannot be null");
    }
    List<SpawnDefinition> copy = new ArrayList<>(spawns.size());
    int bits = 0;
    int worms = 0;
    double previousTime = 0;
    for (SpawnDefinition spawn : spawns) {
      if (spawn == null) {
        throw new IllegalArgumentException("Spawn cannot be null");
      }
      if (spawn.time() < previousTime) {
        throw new IllegalArgumentException("Spawn schedule must be sorted by time");
      }
      previousTime = spawn.time();
      if (spawn.type() == EnemyType.BIT_BUG) {
        bits++;
      } else {
        worms++;
      }
      copy.add(spawn);
    }
    if (bits != bitBugCount || worms != wormCount) {
      throw new IllegalArgumentException("Wave counts do not match its spawn schedule");
    }
    this.number = number;
    this.bitBugCount = bitBugCount;
    this.wormCount = wormCount;
    this.spawnInterval = spawnInterval;
    this.clearBonus = clearBonus;
    this.spawns = Collections.unmodifiableList(copy);
  }

  /** Derives the type counts from an explicit schedule. */
  public static WaveDefinition of(int number, List<SpawnDefinition> spawns,
      double spawnInterval, int clearBonus) {
    int bits = 0;
    int worms = 0;
    for (SpawnDefinition spawn : spawns) {
      if (spawn.type() == EnemyType.BIT_BUG) {
        bits++;
      } else {
        worms++;
      }
    }
    return new WaveDefinition(number, bits, worms, spawnInterval, clearBonus, spawns);
  }

  private static List<SpawnDefinition> createSpawns(int number, int bitBugCount,
      int wormCount, double spawnInterval) {
    if (number < 1 || bitBugCount < 0 || wormCount < 0 || spawnInterval <= 0
        || Double.isNaN(spawnInterval) || Double.isInfinite(spawnInterval)) {
      throw new IllegalArgumentException("Invalid wave definition");
    }
    int total = bitBugCount + wormCount;
    List<SpawnDefinition> result = new ArrayList<>(total);
    int bitIndex = 0;
    for (int i = 0; i < total; i++) {
      // Evenly distribute worms instead of putting all of them at the end.
      boolean worm = ((long) (i + 1) * wormCount) / total
          > ((long) i * wormCount) / total;
      EnemyType type = worm ? EnemyType.WORM : EnemyType.BIT_BUG;
      int route;
      if (number == 1) {
        route = i % 2; // upper/middle
      } else if (number == 3 && worm) {
        route = 1; // worms always use the middle lane
      } else if (number == 3) {
        route = bitIndex % 3;
      } else {
        route = i % 3; // rotate/mix through all three lanes
      }
      if (!worm) {
        bitIndex++;
      }
      result.add(new SpawnDefinition(type, route, i * spawnInterval));
    }
    return result;
  }

  public int number() {
    return number;
  }

  public int bitBugCount() {
    return bitBugCount;
  }

  public int wormCount() {
    return wormCount;
  }

  public double spawnInterval() {
    return spawnInterval;
  }

  public int clearBonus() {
    return clearBonus;
  }

  public List<SpawnDefinition> spawns() {
    return spawns;
  }

  public int totalEnemies() {
    return spawns.size();
  }
}
