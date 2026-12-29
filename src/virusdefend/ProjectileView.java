package virusdefend;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;

/**
 * Scratch view of a homing pulse projectile.
 * The model supplies each new position; this class only converts coordinates
 * and aims the costume toward the target (or along its latest movement).
 */
public final class ProjectileView extends Sprite {
  private Point previous;

  public ProjectileView(ProjectileSnapshot projectile) {
    this.previous = projectile.position();
    this.addCostume("shot", Assets.sprite("pulse_shot"));
    this.setRotationStyle(RotationStyle.ALL_AROUND);
    this.setLayer(Layer.FOREGROUND);
    this.setPosition(View.x(this.previous), View.y(this.previous));
    this.disableHitbox();
  }

  public void update(ProjectileSnapshot projectile, Point target) {
    Point current = projectile.position();
    this.setPosition(View.x(current), View.y(current));
    Point aim = target != null ? target : current;
    if (aim.distanceSquaredTo(current) > 0.01) {
      this.setDirection(View.direction(current, aim));
    } else if (current.distanceSquaredTo(this.previous) > 0.01) {
      this.setDirection(View.direction(this.previous, current));
    }
    this.previous = current;
  }
}
