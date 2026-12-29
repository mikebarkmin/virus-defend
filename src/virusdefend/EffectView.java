package virusdefend;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/**
 * A short expanding/fading pixel effect that removes itself at end of life.
 * Age is measured in Scratch run() calls, making this a visual effect rather
 * than a second simulation clock.
 */
public final class EffectView extends Sprite {
  private final int lifetime;
  private final double startSize;
  private final double endSize;
  private final double rise;
  private int age;

  public EffectView(String costume, Point position, double startSize, double endSize,
      int lifetime, Color tint, double rise) {
    this.lifetime = lifetime;
    this.startSize = startSize;
    this.endSize = endSize;
    this.rise = rise;
    this.addCostume("effect", Assets.ui(costume));
    this.setWidth(startSize);
    this.setHeight(startSize);
    this.setPosition(View.x(position), View.y(position));
    this.setTint(tint);
    this.setLayer(Layer.FOREGROUND);
    this.disableHitbox();
  }

  @Override
  public void run() {
    this.age++;
    double progress = Math.min(1.0, (double) this.age / this.lifetime);
    double size = this.startSize + (this.endSize - this.startSize) * progress;
    this.setWidth(size);
    this.setHeight(size);
    this.setTransparency(100.0 * progress);
    this.changeY(this.rise);
    if (this.age >= this.lifetime) {
      this.remove();
    }
  }
}
