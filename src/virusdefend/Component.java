package virusdefend;

/**
 * A protected component with independent shield and integrity pools.
 *
 * <p>Damage consumes shield first and carries only the overflow into integrity.
 * For example, with 1 shield and 3 integrity, a 2-damage hit leaves 0 shield
 * and 2 integrity. Only integrity zero means infection. This class is plain
 * Java, so the same component rules can later protect storage or a GPU.
 */
public final class Component {
  public static final int DEFAULT_MAX_SHIELD = 3;
  public static final int DEFAULT_MAX_INTEGRITY = 3;

  private final int maxShield;
  private final int maxIntegrity;
  private int shield;
  private int integrity;

  /** Creates a level-one CPU with three shield and three integrity. */
  public Component() {
    this(DEFAULT_MAX_SHIELD, DEFAULT_MAX_INTEGRITY);
  }

  /** Creates a full component with the supplied maxima. */
  public Component(int maxShield, int maxIntegrity) {
    this(maxShield, maxIntegrity, maxShield, maxIntegrity);
  }

  /** Creates a component with explicit initial and maximum values. */
  public Component(int shield, int integrity, int maxShield, int maxIntegrity) {
    if (maxShield < 0 || maxIntegrity < 0) {
      throw new IllegalArgumentException("Component maxima cannot be negative");
    }
    if (shield < 0 || integrity < 0 || shield > maxShield || integrity > maxIntegrity) {
      throw new IllegalArgumentException("Initial component values must be within their maxima");
    }
    this.maxShield = maxShield;
    this.maxIntegrity = maxIntegrity;
    this.shield = shield;
    this.integrity = integrity;
  }

  public int shield() {
    return shield;
  }

  public int integrity() {
    return integrity;
  }

  public int maxShield() {
    return maxShield;
  }

  public int maxIntegrity() {
    return maxIntegrity;
  }

  public boolean isInfected() {
    return integrity == 0;
  }

  /** Applies damage with shield overflow carried into integrity. */
  public DamageResult takeDamage(int amount) {
    if (amount < 0) {
      throw new IllegalArgumentException("Damage cannot be negative");
    }
    int shieldDamage = Math.min(shield, amount);
    shield -= shieldDamage;
    int remaining = amount - shieldDamage;
    int integrityDamage = Math.min(integrity, remaining);
    integrity -= integrityDamage;
    return new DamageResult(shieldDamage, integrityDamage, shield, integrity, isInfected());
  }

  /** Restores one shield if possible, returning whether anything changed. */
  public boolean repairShield() {
    return repairShield(1) == 1;
  }

  /** Restores up to {@code amount} shield and returns the amount restored. */
  public int repairShield(int amount) {
    if (amount < 0) {
      throw new IllegalArgumentException("Repair cannot be negative");
    }
    int restored = Math.min(amount, maxShield - shield);
    shield += restored;
    return restored;
  }

  /** Restores one integrity if possible, returning whether anything changed. */
  public boolean repairIntegrity() {
    return repairIntegrity(1) == 1;
  }

  /** Restores up to {@code amount} integrity and returns the amount restored. */
  public int repairIntegrity(int amount) {
    if (amount < 0) {
      throw new IllegalArgumentException("Repair cannot be negative");
    }
    int restored = Math.min(amount, maxIntegrity - integrity);
    integrity += restored;
    return restored;
  }

  public ComponentSnapshot snapshot() {
    return new ComponentSnapshot(shield, integrity, maxShield, maxIntegrity, isInfected());
  }

  /** The result of one damage application. */
  public record DamageResult(int shieldDamage, int integrityDamage,
      int shieldRemaining, int integrityRemaining, boolean infected) {}
}
