package virusdefend;

/**
 * An immutable fact emitted by the simulation for animation, sound, and HUD
 * adapters.  The model never draws or plays the fact itself.
 *
 * <p>{@code amount} is damage for shot/hit/blast facts, the kill reward for
 * {@link Type#DEATH}, CPU damage for {@link Type#CPU_HIT}, the cost for
 * build/upgrade/repair facts, and the bonus for {@link Type#WAVE_CLEAR}.
 * {@code credits} is the balance immediately after the fact.  IDs are -1
 * when a fact has no source/target; route and socket indices are -1 when not
 * applicable.  {@code component} is the CPU state immediately after the fact.
 */
public final class GameEvent {
  public enum Type {
    SPAWN,
    SHOT,
    PROJECTILE_HIT,
    EMP_BLAST,
    DEATH,
    CPU_HIT,
    BUILD,
    UPGRADE,
    REPAIR,
    WAVE_START,
    WAVE_CLEAR,
    TRANSITION
  }

  public enum RepairType {
    SHIELD,
    INTEGRITY
  }

  private final Type type;
  private final long tick;
  private final double time;
  private final int wave;
  private final int sourceId;
  private final int targetId;
  private final int routeIndex;
  private final int socketIndex;
  private final Point position;
  private final Point targetPosition;
  private final int amount;
  private final int credits;
  private final int level;
  private final DefenseType defenseType;
  private final EnemyType enemyType;
  private final RepairType repairType;
  private final Phase fromPhase;
  private final Phase toPhase;
  private final int shieldDamage;
  private final int integrityDamage;
  private final ComponentSnapshot component;

  GameEvent(Type type, long tick, double time, int wave, int sourceId, int targetId,
      int routeIndex, int socketIndex, Point position, Point targetPosition,
      int amount, int credits, int level, DefenseType defenseType, EnemyType enemyType,
      RepairType repairType, Phase fromPhase, Phase toPhase, int shieldDamage,
      int integrityDamage, ComponentSnapshot component) {
    if (type == null) {
      throw new IllegalArgumentException("Event type is required");
    }
    if (tick < 0 || time < 0 || Double.isNaN(time) || Double.isInfinite(time)) {
      throw new IllegalArgumentException("Invalid event time");
    }
    this.type = type;
    this.tick = tick;
    this.time = time;
    this.wave = wave;
    this.sourceId = sourceId;
    this.targetId = targetId;
    this.routeIndex = routeIndex;
    this.socketIndex = socketIndex;
    this.position = position;
    this.targetPosition = targetPosition;
    this.amount = amount;
    this.credits = credits;
    this.level = level;
    this.defenseType = defenseType;
    this.enemyType = enemyType;
    this.repairType = repairType;
    this.fromPhase = fromPhase;
    this.toPhase = toPhase;
    this.shieldDamage = shieldDamage;
    this.integrityDamage = integrityDamage;
    this.component = component;
  }

  public Type type() {
    return type;
  }

  public long tick() {
    return tick;
  }

  public double time() {
    return time;
  }

  public int wave() {
    return wave;
  }

  public int sourceId() {
    return sourceId;
  }

  public int targetId() {
    return targetId;
  }

  public int routeIndex() {
    return routeIndex;
  }

  public int socketIndex() {
    return socketIndex;
  }

  public Point position() {
    return position;
  }

  public Point targetPosition() {
    return targetPosition;
  }

  public int amount() {
    return amount;
  }

  public int credits() {
    return credits;
  }

  public int level() {
    return level;
  }

  public DefenseType defenseType() {
    return defenseType;
  }

  public EnemyType enemyType() {
    return enemyType;
  }

  public RepairType repairType() {
    return repairType;
  }

  public Phase fromPhase() {
    return fromPhase;
  }

  public Phase toPhase() {
    return toPhase;
  }

  public int shieldDamage() {
    return shieldDamage;
  }

  public int integrityDamage() {
    return integrityDamage;
  }

  public ComponentSnapshot component() {
    return component;
  }

  @Override
  public String toString() {
    return "GameEvent{" + type + ", tick=" + tick + ", wave=" + wave
        + ", source=" + sourceId + ", target=" + targetId + ", amount=" + amount + "}";
  }
}
