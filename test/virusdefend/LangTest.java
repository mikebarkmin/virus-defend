package virusdefend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Prevents raw {0} placeholders from reaching the rendered HUD. */
class LangTest {
  @Test
  void replacesNumberedPlaceholders() {
    assertEquals("WAVE 2/5", Lang.t("hud.wave", 2, 5));
    assertEquals("UPGRADE 40", Lang.t("button.upgrade", 40));
    assertEquals("PULSE TURRET LV2 R100",
        Lang.t("selection.info", Lang.t("defense.pulse.full"), 2, 100));
  }
}
