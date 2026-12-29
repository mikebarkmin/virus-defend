package virusdefend;

/**
 * The run phase: BUILD accepts wave starts and repairs, RUNNING advances the
 * simulation, and WON/LOST are terminal. CPU integrity, not a separate global
 * lives pool, determines infection and defeat.
 */
public enum Phase {
  BUILD,
  RUNNING,
  WON,
  LOST;

  public boolean isGameOver() {
    return this == WON || this == LOST;
  }
}
