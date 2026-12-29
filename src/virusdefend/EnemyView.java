package virusdefend;

import java.util.List;
import java.util.Locale;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;

/**
 * Scratch view of a virus: route-facing sprite, eight-frame walk cycle, health
 * bar, and hit flash.
 *
 * <p>{@link #update(EnemySnapshot, Route)} copies model state into the sprite.
 * {@link #run()} is called by Scratch for animation and visual decay; it does
 * not move the virus or change its health. Firewall slow is applied to both
 * movement in the model and the walk interval here.
 */
public final class EnemyView extends Sprite {
  private final Sprite barBack;
  private final Sprite barFill;
  private final double walkInterval;
  private double flash;
  private boolean walking = true;

  public EnemyView(EnemySnapshot enemy) {
    String id = enemy.type().name().toLowerCase(Locale.ROOT);
    this.addCostume("idle", Assets.sprite(id));
    this.addAnimation("walk", Assets.sprite(id + "_walk%d"), 8);
    this.walkInterval = enemy.type() == EnemyType.WORM ? 0.10 : 0.14;
    this.setAnimationInterval(this.walkInterval);
    this.setRotationStyle(RotationStyle.ALL_AROUND);
    this.disableHitbox();
    this.playAnimation("walk");
    this.barBack = bar(26, Style.INK);
    this.barFill = bar(24, Style.LIME);
  }

  private static Sprite bar(double width, Color color) {
    Sprite bar = new Sprite();
    bar.addCostume("pixel", Assets.ui("white"));
    bar.setWidth(width);
    bar.setHeight(3);
    bar.setTint(color);
    bar.setLayer(Layer.FOREGROUND);
    bar.disableHitbox();
    return bar;
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.barBack);
    this.getStage().add(this.barFill);
  }

  @Override
  public void whenRemovedFromStage() {
    this.barBack.remove();
    this.barFill.remove();
  }

  public void update(EnemySnapshot enemy, Route route) {
    this.setPosition(View.x(enemy.position()), View.y(enemy.position()));
    Route.Sample sample = route.sample(enemy.distanceTravelled());
    List<Point> points = route.waypoints();
    int segment = Math.max(0, Math.min(sample.segmentIndex(), points.size() - 2));
    this.setDirection(View.direction(points.get(segment), points.get(segment + 1)));
    // A Firewall slows both movement and the walk cycle by the same factor.
    this.setAnimationInterval(this.walkInterval / Math.max(0.05, enemy.slowFactor()));

    this.barBack.setPosition(this.getX(), this.getY() + 18);
    double width = 24.0 * enemy.health() / Math.max(1, enemy.maxHealth());
    this.barFill.setWidth(width);
    this.barFill.setPosition(this.getX() - (24.0 - width) / 2.0, this.getY() + 18);
    this.barFill.setTint(enemy.slowFactor() < 1.0 ? Style.CYAN
        : enemy.health() * 2 >= enemy.maxHealth() ? Style.LIME : Style.MAGENTA);
  }

  /** Stops the legs on pause/end transitions without resetting the remaining simulation. */
  public void setWalking(boolean walking) {
    if (this.walking == walking) {
      return;
    }
    this.walking = walking;
    if (walking) {
      this.playAnimation("walk");
    } else {
      this.resetAnimation();
      this.switchCostume("idle");
    }
  }

  public void hit() {
    this.flash = 100;
  }

  @Override
  public void run() {
    if (this.walking) {
      this.playAnimation("walk");
    }
    this.flash *= 0.72;
    this.setBrightnessEffect(this.flash);
  }
}
