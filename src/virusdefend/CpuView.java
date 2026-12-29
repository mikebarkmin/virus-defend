package virusdefend;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/**
 * Scratch view of the CPU, its shield ring, hit flash, and infected tint.
 * {@link #update(ComponentSnapshot)} applies model state; {@link #run()} only
 * animates the ring and fades the flash, so ambient motion cannot change damage.
 */
public final class CpuView extends Sprite {
  private final Sprite shieldRing;
  private double flash;
  private int ticks;
  private boolean infected;

  public CpuView() {
    this.addCostume("cpu", Assets.sprite("cpu"));
    this.setPosition(View.x(Level.CPU_CENTER), View.y(Level.CPU_CENTER));
    this.disableHitbox();
    this.shieldRing = new Sprite();
    this.shieldRing.addCostume("ring", Assets.ui("range"));
    this.shieldRing.setWidth(82);
    this.shieldRing.setHeight(82);
    this.shieldRing.setPosition(View.x(Level.CPU_CENTER), View.y(Level.CPU_CENTER));
    this.shieldRing.setLayer(Layer.BACKGROUND);
    this.shieldRing.setTint(Style.CYAN);
    this.shieldRing.disableHitbox();
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.shieldRing);
  }

  @Override
  public void whenRemovedFromStage() {
    this.shieldRing.remove();
  }

  public void update(ComponentSnapshot cpu) {
    this.infected = cpu.infected();
    this.setTint(this.infected ? Style.MAGENTA : new Color(255, 255, 255));
    if (cpu.shield() > 0 && !this.infected) {
      this.shieldRing.show();
    } else {
      this.shieldRing.hide();
    }
  }

  public void hit() {
    this.flash = 100;
  }

  @Override
  public void run() {
    this.ticks++;
    this.flash *= 0.78;
    this.setBrightnessEffect(this.flash);
    this.shieldRing.setTransparency(28 + 12 * Math.sin(this.ticks * 0.09));
    if (this.infected) {
      this.shieldRing.hide();
    }
  }
}
