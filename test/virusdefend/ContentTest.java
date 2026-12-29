package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ContentTest {
  @Test
  void enemyStatsMatchTheDesignTable() {
    assertEquals(3, EnemyType.BIT_BUG.health());
    assertEquals(34, EnemyType.BIT_BUG.speed(), 1e-9);
    assertEquals(12, EnemyType.BIT_BUG.reward());
    assertEquals(1, EnemyType.BIT_BUG.cpuDamage());
    assertEquals(2, EnemyType.WORM.health());
    assertEquals(58, EnemyType.WORM.speed(), 1e-9);
    assertEquals(14, EnemyType.WORM.reward());
    assertEquals(1, EnemyType.WORM.cpuDamage());
  }

  @Test
  void levelOneDefenseStatsMatchTheDesignTable() {
    assertEquals(50, DefenseType.PULSE.cost());
    assertEquals(92, DefenseType.PULSE.range(1), 1e-9);
    assertEquals(1, DefenseType.PULSE.damage(1));
    assertEquals(0.55, DefenseType.PULSE.reload(1), 1e-9);

    assertEquals(70, DefenseType.FIREWALL.cost());
    assertEquals(78, DefenseType.FIREWALL.range(1), 1e-9);
    assertEquals(0.55, DefenseType.FIREWALL.slowFactor(1), 1e-9);
    assertEquals(0, DefenseType.FIREWALL.damage(1));

    assertEquals(90, DefenseType.EMP.cost());
    assertEquals(76, DefenseType.EMP.range(1), 1e-9);
    assertEquals(2, DefenseType.EMP.damage(1));
    assertEquals(2.2, DefenseType.EMP.reload(1), 1e-9);
    assertEquals(42, DefenseType.EMP.blastRadius(1), 1e-9);
  }

  @Test
  void everyDefenseHasThreeImprovingLevelsAndRisingUpgradeCosts() {
    for (DefenseType type : DefenseType.values()) {
      assertTrue(type.range(2) > type.range(1));
      assertTrue(type.range(3) > type.range(2));
      assertTrue(type.upgradeCost(2) > type.upgradeCost(1));
      assertEquals(0, type.upgradeCost(3));
      if (type == DefenseType.FIREWALL) {
        assertTrue(type.slowFactor(2) < type.slowFactor(1));
        assertTrue(type.slowFactor(3) < type.slowFactor(2));
      } else {
        assertTrue(type.damage(2) > type.damage(1));
        assertTrue(type.damage(3) > type.damage(2));
        assertTrue(type.reload(2) < type.reload(1));
        assertTrue(type.reload(3) < type.reload(2));
      }
    }
    assertTrue(DefenseType.EMP.blastRadius(2) > DefenseType.EMP.blastRadius(1));
    assertTrue(DefenseType.EMP.blastRadius(3) > DefenseType.EMP.blastRadius(2));
  }
}
