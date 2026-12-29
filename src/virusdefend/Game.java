package virusdefend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Deterministic plain-Java simulation for Virus Defend.
 *
 * <p>This is the <strong>model</strong>: it has no wall-clock, random,
 * graphics, or Scratch dependency. The no-argument {@link #tick()} advances
 * exactly 1/60 second. {@link #tick(double)} is an explicit-delta entry point
 * for deterministic scenarios; {@link #advance(double)} accumulates time into
 * fixed 1/60 steps for a front end.
 *
 * <p>The order inside {@link #tick(double)} is deliberate: spawn due viruses,
 * update defenses, move projectiles, remove dead viruses, move viruses, remove
 * dead viruses again, and finally check wave completion. Thus a projectile can
 * kill a virus before that virus moves, and an infection stops later processing
 * immediately. Do not reorder these steps without running the wave tests.
 *
 * <p>Mutable entity lists are exposed as read-only copies. Rendering should use
 * {@link #snapshot()}, which takes an immutable photo of the complete state.
 */
public final class Game {
  public static final int TICKS_PER_SECOND = 60;
  public static final double FIXED_DELTA = 1.0 / TICKS_PER_SECOND;
  public static final int STARTING_CREDITS = Level.STARTING_CREDITS;
  public static final int SHIELD_REPAIR_COST = 20;
  public static final int INTEGRITY_REPAIR_COST = 35;
  public static final double PROJECTILE_HIT_RADIUS = 4;

  private static final double EPSILON = 1e-9;

  private final Level level;
  private final Component cpu;
  private final List<Enemy> enemies = new ArrayList<>();
  private final List<Defense> defenses = new ArrayList<>();
  private final List<Projectile> projectiles = new ArrayList<>();
  private final List<GameEvent> events = new ArrayList<>();
  private final Defense[] socketDefenses;

  private Phase phase;
  private int credits;
  /** One-based next wave in BUILD, active wave in RUNNING, final wave in WON/LOST. */
  private int wave = 1;
  private int activeWave = 1;
  private int completedWaves;
  private int nextSpawnIndex;
  private int spawnedThisWave;
  private double waveTime;
  private double elapsedTime;
  private long tickCount;
  private double advanceAccumulator;

  private int nextEnemyId = 1;
  private int nextDefenseId = 1;
  private int nextProjectileId = 1;
  private int totalSpawned;
  private int totalKills;
  private int totalLeaks;
  private int waveKills;
  private int waveLeaks;

  public Game() {
    this(Level.standard(), new Component(), STARTING_CREDITS);
  }

  public Game(int startingCredits) {
    this(Level.standard(), new Component(), startingCredits);
  }

  public Game(Level level) {
    this(level, new Component(), STARTING_CREDITS);
  }

  public Game(Level level, int startingCredits) {
    this(level, new Component(), startingCredits);
  }

  public Game(Level level, Component cpu, int startingCredits) {
    if (level == null || cpu == null) {
      throw new IllegalArgumentException("Level and CPU are required");
    }
    if (startingCredits < 0) {
      throw new IllegalArgumentException("Starting credits cannot be negative");
    }
    this.level = level;
    this.cpu = cpu;
    this.credits = startingCredits;
    this.socketDefenses = new Defense[level.sockets().size()];
    this.phase = cpu.isInfected() ? Phase.LOST : Phase.BUILD;
  }

  public Level level() {
    return level;
  }

  public Component cpu() {
    return cpu;
  }

  public Phase phase() {
    return phase;
  }

  public int wave() {
    return wave;
  }

  public int activeWave() {
    return activeWave;
  }

  public int completedWaves() {
    return completedWaves;
  }

  public int credits() {
    return credits;
  }

  public long tickCount() {
    return tickCount;
  }

  public double time() {
    return elapsedTime;
  }

  public int totalSpawned() {
    return totalSpawned;
  }

  public int totalKills() {
    return totalKills;
  }

  public int totalLeaks() {
    return totalLeaks;
  }

  public int waveKills() {
    return waveKills;
  }

  public int waveLeaks() {
    return waveLeaks;
  }

  public boolean isBuildPhase() {
    return phase == Phase.BUILD;
  }

  public boolean isRunning() {
    return phase == Phase.RUNNING;
  }

  public boolean isWon() {
    return phase == Phase.WON;
  }

  public boolean isLost() {
    return phase == Phase.LOST;
  }

  public boolean isGameOver() {
    return phase.isGameOver();
  }

  public List<Route> routes() {
    return level.routes();
  }

  public List<Point> sockets() {
    return level.sockets();
  }

  /** Read-only copy of the mutable entities; prefer snapshots for rendering. */
  public List<Enemy> enemies() {
    return Collections.unmodifiableList(new ArrayList<>(enemies));
  }

  public List<Defense> defenses() {
    return Collections.unmodifiableList(new ArrayList<>(defenses));
  }

  public List<Projectile> projectiles() {
    return Collections.unmodifiableList(new ArrayList<>(projectiles));
  }

  /** Returns a read-only copy without clearing the event queue. */
  public List<GameEvent> events() {
    return Collections.unmodifiableList(new ArrayList<>(events));
  }

  /** Returns all facts in emission order and atomically clears the queue. */
  public List<GameEvent> drainEvents() {
    List<GameEvent> drained = Collections.unmodifiableList(new ArrayList<>(events));
    events.clear();
    return drained;
  }

  public Defense defenseAt(int socketIndex) {
    if (socketIndex < 0 || socketIndex >= socketDefenses.length) {
      return null;
    }
    return socketDefenses[socketIndex];
  }

  public Defense defenseById(int defenseId) {
    for (Defense defense : defenses) {
      if (defense.id() == defenseId) {
        return defense;
      }
    }
    return null;
  }

  public WaveDefinition currentWaveDefinition() {
    int number = phase == Phase.RUNNING || phase == Phase.LOST ? activeWave : wave;
    if (number < 1 || number > level.waveCount()) {
      number = level.waveCount();
    }
    return level.wave(number);
  }

  public int totalEnemies() {
    return currentWaveDefinition().totalEnemies();
  }

  public int remainingSpawns() {
    if (phase == Phase.BUILD) {
      return currentWaveDefinition().totalEnemies();
    }
    return Math.max(0, currentWaveDefinition().totalEnemies() - nextSpawnIndex);
  }

  /**
   * Builds in an empty fixed socket during BUILD or RUNNING.
   *
   * @return true if the defense was built and paid for
   */
  public boolean build(int socketIndex, DefenseType type) {
    if (type == null || (phase != Phase.BUILD && phase != Phase.RUNNING)
        || socketIndex < 0 || socketIndex >= socketDefenses.length
        || socketDefenses[socketIndex] != null || credits < type.cost()) {
      return false;
    }
    credits -= type.cost();
    Defense defense = new Defense(nextDefenseId++, type, level.socket(socketIndex), socketIndex);
    defenses.add(defense);
    socketDefenses[socketIndex] = defense;
    emit(GameEvent.Type.BUILD, defense.id(), -1, -1, socketIndex,
        defense.position(), null, type.cost(), 1, type, null, null,
        null, null, null);
    return true;
  }

  /** Upgrades the defense in a socket during BUILD or RUNNING. */
  public boolean upgrade(int socketIndex) {
    Defense defense = defenseAt(socketIndex);
    if (defense == null || (phase != Phase.BUILD && phase != Phase.RUNNING)
        || defense.isMaxLevel() || credits < defense.upgradeCost()) {
      return false;
    }
    int cost = defense.upgradeCost();
    credits -= cost;
    defense.upgrade();
    emit(GameEvent.Type.UPGRADE, defense.id(), -1, -1, socketIndex,
        defense.position(), null, cost, defense.level(), defense.type(), null,
        null, null, null, null);
    return true;
  }

  /** Upgrades by the stable defense ID rather than by socket index. */
  public boolean upgradeDefense(int defenseId) {
    Defense defense = defenseById(defenseId);
    return defense != null && upgrade(defense.socketIndex());
  }

  /** Starts the next wave; only a BUILD-phase action can do this. */
  public boolean startWave() {
    if (phase != Phase.BUILD || wave < 1 || wave > level.waveCount()) {
      return false;
    }
    activeWave = wave;
    phase = Phase.RUNNING;
    nextSpawnIndex = 0;
    spawnedThisWave = 0;
    waveTime = 0;
    waveKills = 0;
    waveLeaks = 0;
    advanceAccumulator = 0;
    projectiles.clear();
    emit(GameEvent.Type.TRANSITION, -1, -1, -1, -1, null, null, 0, 0,
        null, null, null, Phase.BUILD, Phase.RUNNING, null);
    emit(GameEvent.Type.WAVE_START, -1, -1, -1, -1, null, null, 0, 0,
        null, null, null, null, null, null);
    return true;
  }

  public boolean repairShield() {
    return repair(GameEvent.RepairType.SHIELD);
  }

  public boolean repairIntegrity() {
    return repair(GameEvent.RepairType.INTEGRITY);
  }

  /** Repairs exactly one point during BUILD, if affordable and not full. */
  public boolean repair(GameEvent.RepairType repairType) {
    if (repairType == null || phase != Phase.BUILD) {
      return false;
    }
    int cost = repairType == GameEvent.RepairType.SHIELD
        ? SHIELD_REPAIR_COST : INTEGRITY_REPAIR_COST;
    boolean needed = repairType == GameEvent.RepairType.SHIELD
        ? cpu.shield() < cpu.maxShield() : cpu.integrity() < cpu.maxIntegrity();
    if (!needed || credits < cost) {
      return false;
    }
    credits -= cost;
    if (repairType == GameEvent.RepairType.SHIELD) {
      cpu.repairShield();
    } else {
      cpu.repairIntegrity();
    }
    emit(GameEvent.Type.REPAIR, -1, -1, -1, -1, level.cpuPosition(), null,
        cost, 0, null, null, repairType, null, null, null);
    return true;
  }

  /** Advances exactly one fixed 1/60-second step. */
  public void tick() {
    tick(FIXED_DELTA);
  }

  /**
   * Advances one explicit deterministic step.  No wall clock is read.  A
   * front end should normally use {@link #tick()} or {@link #advance(double)}.
   */
  public void tick(double deltaSeconds) {
    if (deltaSeconds < 0 || Double.isNaN(deltaSeconds) || Double.isInfinite(deltaSeconds)) {
      throw new IllegalArgumentException("Delta must be finite and non-negative");
    }
    if (deltaSeconds == 0 || phase != Phase.RUNNING) {
      return;
    }
    if (cpu.isInfected()) {
      transitionToLost();
      return;
    }

    tickCount++;
    elapsedTime += deltaSeconds;
    waveTime += deltaSeconds;

    // Keep this order stable: attacks resolve before the remaining viruses move.
    spawnDue();
    updateDefenses(deltaSeconds);
    updateProjectiles(deltaSeconds);
    cleanupEnemies();
    if (phase != Phase.RUNNING) {
      return;
    }
    updateEnemies(deltaSeconds);
    cleanupEnemies();
    if (phase != Phase.RUNNING) {
      return;
    }
    checkWaveCompletion();
  }

  /** Accumulates seconds and runs fixed 1/60-second ticks. */
  public void advance(double seconds) {
    if (seconds < 0 || Double.isNaN(seconds) || Double.isInfinite(seconds)) {
      throw new IllegalArgumentException("Time must be finite and non-negative");
    }
    if (seconds == 0 || phase != Phase.RUNNING) {
      return;
    }
    advanceAccumulator += seconds;
    while (advanceAccumulator + EPSILON >= FIXED_DELTA && phase == Phase.RUNNING) {
      tick(FIXED_DELTA);
      advanceAccumulator -= FIXED_DELTA;
      if (advanceAccumulator < 0) {
        advanceAccumulator = 0;
      }
    }
  }

  private void spawnDue() {
    WaveDefinition definition = level.wave(activeWave);
    while (phase == Phase.RUNNING && nextSpawnIndex < definition.spawns().size()) {
      SpawnDefinition spawn = definition.spawns().get(nextSpawnIndex);
      if (spawn.time() > waveTime + EPSILON) {
        break;
      }
      spawnEnemy(spawn.type(), spawn.routeIndex());
      nextSpawnIndex++;
      spawnedThisWave++;
    }
  }

  /** Internal deterministic spawn entry point; scenarios in this package may use it. */
  Enemy spawnEnemy(EnemyType type, int routeIndex) {
    if (type == null || routeIndex < 0 || routeIndex >= level.routes().size()) {
      throw new IllegalArgumentException("Invalid enemy spawn");
    }
    Route route = level.route(routeIndex);
    Enemy enemy = new Enemy(nextEnemyId++, type, route, routeIndex);
    enemies.add(enemy);
    totalSpawned++;
    emit(GameEvent.Type.SPAWN, enemy.id(), -1, routeIndex, -1,
        enemy.position(), null, 0, 0, null, type, null, null, null, null);
    return enemy;
  }

  private void updateDefenses(double deltaSeconds) {
    // The list order is construction/socket activation order, never hash order.
    for (Defense defense : defenses) {
      if (defense.type() == DefenseType.FIREWALL) {
        continue;
      }
      double remaining = defense.cooldown() - deltaSeconds;
      if (remaining > EPSILON) {
        defense.setCooldown(remaining);
        continue;
      }
      Enemy target = selectTarget(defense);
      if (target == null) {
        defense.setCooldown(0);
        continue;
      }
      if (defense.type() == DefenseType.PULSE) {
        firePulse(defense, target);
      } else if (defense.type() == DefenseType.EMP) {
        fireEmp(defense, target);
      }
      // Carry a small negative remainder into the next reload for stable rates.
      defense.setCooldown(Math.max(0, defense.reload() + remaining));
    }
  }

  private void firePulse(Defense defense, Enemy target) {
    Projectile projectile = new Projectile(nextProjectileId++, defense.id(), target.id(),
        defense.position(), defense.projectileSpeed(), defense.damage());
    projectiles.add(projectile);
    emit(GameEvent.Type.SHOT, defense.id(), target.id(), target.routeIndex(),
        defense.socketIndex(), defense.position(), target.position(), defense.damage(),
        defense.level(), defense.type(), target.type(), null, null, null, null);
  }

  private void fireEmp(Defense defense, Enemy target) {
    Point blastCenter = target.position();
    emit(GameEvent.Type.EMP_BLAST, defense.id(), target.id(), target.routeIndex(),
        defense.socketIndex(), defense.position(), blastCenter, defense.damage(),
        defense.level(), defense.type(), target.type(), null, null, null, null);
    double radiusSquared = defense.blastRadius() * defense.blastRadius();
    // Copy the list because damage can mark entities dead and emit facts.
    for (Enemy enemy : new ArrayList<>(enemies)) {
      if (enemy.isAlive() && blastCenter.distanceSquaredTo(enemy.position())
          <= radiusSquared + EPSILON) {
        damageEnemy(enemy, defense.damage(), defense.id());
      }
    }
  }

  private void updateProjectiles(double deltaSeconds) {
    Iterator<Projectile> iterator = projectiles.iterator();
    while (iterator.hasNext()) {
      Projectile projectile = iterator.next();
      Enemy target = findLivingEnemy(projectile.targetId());
      if (target == null) {
        // A homing shot cannot damage a virus that already died or leaked.
        iterator.remove();
        continue;
      }
      boolean hit = projectile.advance(target.position(), deltaSeconds, PROJECTILE_HIT_RADIUS);
      if (!hit) {
        continue;
      }
      iterator.remove();
      Defense source = defenseById(projectile.sourceId());
      emit(GameEvent.Type.PROJECTILE_HIT, projectile.sourceId(), target.id(),
          target.routeIndex(), source == null ? -1 : source.socketIndex(),
          projectile.position(), target.position(), projectile.damage(),
          source == null ? 0 : source.level(),
          DefenseType.PULSE, target.type(), null, null, null, null);
      damageEnemy(target, projectile.damage(), projectile.sourceId());
    }
  }

  private void updateEnemies(double deltaSeconds) {
    // Spawn/list order is the deterministic tie order for simultaneous CPU hits.
    for (Enemy enemy : enemies) {
      if (!enemy.isAlive()) {
        continue;
      }
      enemy.setSlowFactor(firewallSlowAt(enemy.position()));
      enemy.advance(deltaSeconds);
      if (enemy.isAtCpu()) {
        hitCpu(enemy);
        if (phase != Phase.RUNNING) {
          // Infection is immediate: no later virus or wave-clear processing.
          break;
        }
      }
    }
  }

  private void hitCpu(Enemy enemy) {
    Component.DamageResult result = cpu.takeDamage(enemy.cpuDamage());
    // Every contacting virus is removed, whether shield or integrity absorbed it.
    enemy.kill();
    totalLeaks++;
    waveLeaks++;
    emit(GameEvent.Type.CPU_HIT, enemy.id(), -1, enemy.routeIndex(), -1,
        enemy.position(), level.cpuPosition(), enemy.cpuDamage(), 0, null,
        enemy.type(), null, null, null, result);
    if (result.infected()) {
      transitionToLost();
    }
  }

  private void transitionToLost() {
    if (phase == Phase.LOST) {
      return;
    }
    Phase previous = phase;
    phase = Phase.LOST;
    advanceAccumulator = 0;
    emit(GameEvent.Type.TRANSITION, -1, -1, -1, -1, null, null, 0, 0,
        null, null, null, previous, Phase.LOST, null);
  }

  private void damageEnemy(Enemy enemy, int amount, int sourceId) {
    if (!enemy.isAlive() || amount <= 0) {
      return;
    }
    boolean dead = enemy.takeDamage(amount);
    if (!dead) {
      return;
    }
    credits += enemy.reward();
    totalKills++;
    waveKills++;
    emit(GameEvent.Type.DEATH, sourceId, enemy.id(), enemy.routeIndex(), -1,
        enemy.position(), null, enemy.reward(), 0, null, enemy.type(),
        null, null, null, null);
  }

  private Enemy findLivingEnemy(int id) {
    for (Enemy enemy : enemies) {
      if (enemy.id() == id && enemy.isAlive()) {
        return enemy;
      }
    }
    return null;
  }

  private void cleanupEnemies() {
    Iterator<Enemy> iterator = enemies.iterator();
    while (iterator.hasNext()) {
      if (!iterator.next().isAlive()) {
        iterator.remove();
      }
    }
  }

  private void checkWaveCompletion() {
    WaveDefinition definition = level.wave(activeWave);
    if (nextSpawnIndex < definition.spawns().size() || !enemies.isEmpty()) {
      return;
    }
    int clearedWave = activeWave;
    credits += definition.clearBonus();
    emit(GameEvent.Type.WAVE_CLEAR, -1, -1, -1, -1, null, null,
        definition.clearBonus(), 0, null, null, null, null, null, null);
    Phase previous = phase;
    Phase next = clearedWave >= level.waveCount() ? Phase.WON : Phase.BUILD;
    phase = next;
    completedWaves = clearedWave;
    projectiles.clear();
    advanceAccumulator = 0;
    // Emit the transition while wave still names the wave just cleared.
    emit(GameEvent.Type.TRANSITION, -1, -1, -1, -1, null, null, 0, 0,
        null, null, null, previous, next, null);
    if (next == Phase.BUILD) {
      wave = clearedWave + 1;
      activeWave = wave;
    } else {
      wave = clearedWave;
      activeWave = clearedWave;
    }
    waveTime = 0;
  }

  /**
   * Selects the living in-range virus with greatest normalized route progress.
   * Ties go to the lowest spawn ID, making targeting independent of hash order.
   */
  public Enemy selectTarget(Defense defense) {
    if (defense == null) {
      return null;
    }
    Enemy best = null;
    double bestProgress = -1;
    double rangeSquared = defense.range() * defense.range();
    for (Enemy enemy : enemies) {
      if (!enemy.isAlive() || enemy.isAtCpu()
          || defense.position().distanceSquaredTo(enemy.position()) > rangeSquared + EPSILON) {
        continue;
      }
      double progress = enemy.progress();
      if (best == null || progress > bestProgress
          || (progress == bestProgress && enemy.id() < best.id())) {
        best = enemy;
        bestProgress = progress;
      }
    }
    return best;
  }

  public Enemy selectTarget(int socketIndex) {
    return selectTarget(defenseAt(socketIndex));
  }

  /** Strongest firewall multiplier at a point; 1 means no firewall field. */
  public double firewallSlowAt(Point position) {
    double result = 1;
    for (Defense defense : defenses) {
      if (defense.type() == DefenseType.FIREWALL
          && defense.position().distanceSquaredTo(position)
              <= defense.range() * defense.range() + EPSILON) {
        result = Math.min(result, defense.slowFactor());
      }
    }
    return result;
  }

  /** Immutable rendering snapshot with copied, unmodifiable entity lists. */
  public GameSnapshot snapshot() {
    List<EnemySnapshot> enemySnapshots = new ArrayList<>(enemies.size());
    for (Enemy enemy : enemies) {
      enemySnapshots.add(enemy.snapshot());
    }
    List<DefenseSnapshot> defenseSnapshots = new ArrayList<>(defenses.size());
    for (Defense defense : defenses) {
      defenseSnapshots.add(defense.snapshot());
    }
    List<ProjectileSnapshot> projectileSnapshots = new ArrayList<>(projectiles.size());
    for (Projectile projectile : projectiles) {
      projectileSnapshots.add(projectile.snapshot());
    }
    WaveDefinition definition = currentWaveDefinition();
    int spawned = phase == Phase.BUILD ? 0 : spawnedThisWave;
    int remaining = phase == Phase.BUILD
        ? definition.totalEnemies()
        : Math.max(0, definition.totalEnemies() - nextSpawnIndex);
    return new GameSnapshot(tickCount, elapsedTime, phase, wave, activeWave,
        completedWaves, credits, cpu.snapshot(), level.cpuPosition(), level.routes(),
        level.sockets(), enemySnapshots, defenseSnapshots, projectileSnapshots,
        spawned, definition.totalEnemies(), remaining);
  }

  private void emit(GameEvent.Type type, int sourceId, int targetId,
      int routeIndex, int socketIndex, Point position, Point targetPosition,
      int amount, int level, DefenseType defenseType, EnemyType enemyType,
      GameEvent.RepairType repairType, Phase fromPhase, Phase toPhase,
      Component.DamageResult damageResult) {
    events.add(new GameEvent(type, tickCount, elapsedTime, wave, sourceId, targetId,
        routeIndex, socketIndex, position, targetPosition, amount, credits, level,
        defenseType, enemyType, repairType, fromPhase, toPhase,
        damageResult == null ? 0 : damageResult.shieldDamage(),
        damageResult == null ? 0 : damageResult.integrityDamage(), cpu.snapshot()));
  }
}
