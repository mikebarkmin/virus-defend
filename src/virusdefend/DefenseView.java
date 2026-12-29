package virusdefend;

import java.util.Locale;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;

/**
 * Scratch view of a defense with a fixed base and upgrade pips.
 *
 * <p>The Pulse head is a separate child sprite because rotating the complete
 * tower would tilt its mounting plate. Only that head uses ALL_AROUND; the base
 * always uses DONT. EMP and Firewall have no rotating head. Child sprites are
 * added/removed with the parent in the stage callbacks below.
 */
public final class DefenseView extends Sprite {
  private final DefenseType type;
  private final Sprite head;
  private final Sprite[] pips = new Sprite[DefenseType.MAX_LEVEL];
  private Point position;

  public DefenseView(DefenseSnapshot defense) {
    this.type = defense.type();
    this.position = defense.position();
    String base = this.type == DefenseType.PULSE
        ? "pulse_base" : this.type.name().toLowerCase(Locale.ROOT);
    this.addCostume("base", Assets.sprite(base));
    // Never rotate the mounting plate or socket. Only the separate Pulse head aims.
    this.setRotationStyle(RotationStyle.DONT);
    this.setPosition(View.x(this.position), View.y(this.position));
    this.disableHitbox();

    if (this.type == DefenseType.PULSE) {
      this.head = new Sprite();
      this.head.addCostume("head", Assets.sprite("pulse_head"));
      this.head.setRotationStyle(RotationStyle.ALL_AROUND);
      // Pixel-inspected joint centre in the 32×32 costume; Scratch positions by this origin.
      this.head.setRotationCenter(18, 16);
      this.head.setDirection(90);
      this.head.setPosition(this.getX(), this.getY());
      this.head.disableHitbox();
    } else {
      this.head = null;
    }

    for (int i = 0; i < this.pips.length; i++) {
      Sprite pip = new Sprite();
      pip.addCostume("pixel", Assets.ui("white"));
      pip.setWidth(4);
      pip.setHeight(4);
      pip.setTint(Style.GOLD_LIGHT);
      pip.setLayer(Layer.FOREGROUND);
      pip.disableHitbox();
      pip.setPosition(this.getX() + (i - 1) * 6, this.getY() - 19);
      pip.hide();
      this.pips[i] = pip;
    }
  }

  @Override
  public void whenAddedToStage() {
    if (this.head != null) {
      this.getStage().add(this.head);
    }
    for (Sprite pip : this.pips) {
      this.getStage().add(pip);
    }
  }

  @Override
  public void whenRemovedFromStage() {
    if (this.head != null) {
      this.head.remove();
    }
    for (Sprite pip : this.pips) {
      pip.remove();
    }
  }

  public void update(DefenseSnapshot defense) {
    this.position = defense.position();
    this.setPosition(View.x(this.position), View.y(this.position));
    if (this.head != null) {
      this.head.setPosition(this.getX(), this.getY());
    }
    for (int i = 0; i < this.pips.length; i++) {
      this.pips[i].setPosition(this.getX() + (i - 1) * 6, this.getY() - 19);
      if (i < defense.level()) {
        this.pips[i].show();
      } else {
        this.pips[i].hide();
      }
    }
  }

  public void aimAt(Point target) {
    if (this.type == DefenseType.PULSE && this.head != null && target != null) {
      this.head.setDirection(View.direction(this.position, target));
    }
  }
}
