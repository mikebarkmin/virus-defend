package virusdefend;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ComponentTest {
  @Test
  void cpuStartsWithThreeShieldAndThreeIntegrity() {
    Component cpu = new Component();
    assertEquals(3, cpu.shield());
    assertEquals(3, cpu.integrity());
    assertEquals(3, cpu.maxShield());
    assertEquals(3, cpu.maxIntegrity());
    assertFalse(cpu.isInfected());
  }

  @Test
  void shieldAbsorbsDamageBeforeIntegrity() {
    Component cpu = new Component();
    Component.DamageResult first = cpu.takeDamage(2);
    assertEquals(2, first.shieldDamage());
    assertEquals(0, first.integrityDamage());
    assertEquals(1, cpu.shield());
    assertEquals(3, cpu.integrity());
    Component.DamageResult second = cpu.takeDamage(1);
    assertEquals(1, second.shieldDamage());
    assertEquals(0, second.integrityDamage());
    assertEquals(0, cpu.shield());
    assertEquals(3, cpu.integrity());
    assertFalse(cpu.isInfected());
  }

  @Test
  void shieldOverflowCarriesIntoIntegrityAndClampsOverkill() {
    Component cpu = new Component(1, 2, 3, 3);
    Component.DamageResult result = cpu.takeDamage(99);
    assertEquals(1, result.shieldDamage());
    assertEquals(2, result.integrityDamage());
    assertEquals(0, cpu.shield());
    assertEquals(0, cpu.integrity());
    assertTrue(cpu.isInfected());
    assertTrue(result.infected());
    assertEquals(0, cpu.takeDamage(1).integrityDamage());
  }

  @Test
  void onlyZeroIntegrityInfects() {
    Component cpu = new Component();
    cpu.takeDamage(3);
    assertEquals(0, cpu.shield());
    assertEquals(3, cpu.integrity());
    assertFalse(cpu.isInfected());
    cpu.takeDamage(2);
    assertEquals(1, cpu.integrity());
    assertFalse(cpu.isInfected());
    cpu.takeDamage(1);
    assertTrue(cpu.isInfected());
    assertTrue(cpu.isInfected());
  }

  @Test
  void repairsRestoreOnePointAndNeverExceedMaxima() {
    Component cpu = new Component();
    cpu.takeDamage(2);
    assertTrue(cpu.repairShield());
    assertEquals(2, cpu.shield());
    assertTrue(cpu.repairShield());
    assertEquals(3, cpu.shield());
    assertFalse(cpu.repairShield());
    cpu.takeDamage(4);
    assertEquals(0, cpu.shield());
    assertEquals(2, cpu.integrity());
    assertTrue(cpu.repairIntegrity());
    assertEquals(3, cpu.integrity());
    assertFalse(cpu.repairIntegrity());
    assertEquals(2, cpu.repairShield(2));
    assertEquals(2, cpu.shield());
    assertEquals(1, cpu.repairShield(99));
    assertEquals(3, cpu.shield());
  }

  @Test
  void negativeDamageAndRepairsAreRejected() {
    Component cpu = new Component();
    assertThrows(IllegalArgumentException.class, () -> cpu.takeDamage(-1));
    assertThrows(IllegalArgumentException.class, () -> cpu.repairShield(-1));
    assertThrows(IllegalArgumentException.class, () -> cpu.repairIntegrity(-1));
  }
}
