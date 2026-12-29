package virusdefend;

/**
 * Defense content and its three levels. Upgrade cost is indexed by the level
 * being upgraded from; level-one numbers are the agreed design values.
 */
public enum DefenseType {
  PULSE(
      50,
      new double[] {92, 100, 108},
      new int[] {1, 2, 3},
      new double[] {0.55, 0.48, 0.40},
      new double[] {1, 1, 1},
      new double[] {0, 0, 0},
      new int[] {40, 80},
      new double[] {260, 280, 300}),
  FIREWALL(
      70,
      new double[] {78, 88, 98},
      new int[] {0, 0, 0},
      new double[] {0, 0, 0},
      new double[] {0.55, 0.45, 0.35},
      new double[] {0, 0, 0},
      new int[] {55, 110},
      new double[] {0, 0, 0}),
  EMP(
      90,
      new double[] {76, 86, 96},
      new int[] {2, 3, 4},
      new double[] {2.2, 1.95, 1.70},
      new double[] {1, 1, 1},
      new double[] {42, 46, 50},
      new int[] {70, 140},
      new double[] {0, 0, 0});

  public static final int MAX_LEVEL = 3;

  private final int cost;
  private final double[] ranges;
  private final int[] damage;
  private final double[] reloads;
  private final double[] slowFactors;
  private final double[] blastRadii;
  private final int[] upgradeCosts;
  private final double[] projectileSpeeds;

  DefenseType(int cost, double[] ranges, int[] damage, double[] reloads,
      double[] slowFactors, double[] blastRadii, int[] upgradeCosts,
      double[] projectileSpeeds) {
    this.cost = cost;
    this.ranges = ranges;
    this.damage = damage;
    this.reloads = reloads;
    this.slowFactors = slowFactors;
    this.blastRadii = blastRadii;
    this.upgradeCosts = upgradeCosts;
    this.projectileSpeeds = projectileSpeeds;
  }

  private static void checkLevel(int level) {
    if (level < 1 || level > MAX_LEVEL) {
      throw new IllegalArgumentException("Defense level must be 1..3: " + level);
    }
  }

  public int cost() {
    return cost;
  }

  public double range(int level) {
    checkLevel(level);
    return ranges[level - 1];
  }

  public int damage(int level) {
    checkLevel(level);
    return damage[level - 1];
  }

  /** Reload in seconds; firewall has no direct attack and therefore returns zero. */
  public double reload(int level) {
    checkLevel(level);
    return reloads[level - 1];
  }

  /** Multiplier applied to movement speed; lower is stronger. */
  public double slowFactor(int level) {
    checkLevel(level);
    return slowFactors[level - 1];
  }

  public double blastRadius(int level) {
    checkLevel(level);
    return blastRadii[level - 1];
  }

  public double projectileSpeed(int level) {
    checkLevel(level);
    return projectileSpeeds[level - 1];
  }

  /** Cost to upgrade from {@code currentLevel}; zero means already maxed. */
  public int upgradeCost(int currentLevel) {
    checkLevel(currentLevel);
    return currentLevel == MAX_LEVEL ? 0 : upgradeCosts[currentLevel - 1];
  }
}
