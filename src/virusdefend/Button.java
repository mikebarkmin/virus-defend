package virusdefend;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * A pixel button built as a Scratch Sprite with a separate Text label.
 * run() chooses hover/normal costumes, while whenClicked() forwards a left
 * click to the supplied action. The label is added and removed with the button
 * so stage transitions do not leave orphaned text behind.
 */
public class Button extends Sprite {
  private final Text label;
  private final Runnable action;
  private boolean enabled = true;

  public Button(String text, double x, double y, double width, double height, Runnable action) {
    this(text, x, y, width, height, "button", action);
  }

  public Button(String text, double x, double y, double width, double height,
      String look, Runnable action) {
    this.action = action;
    this.addCostume("normal", Assets.ui(look));
    this.addCostume("hover", Assets.ui(look + "_hover"));
    this.addCostume("pressed", Assets.ui("button_pressed"));
    this.addCostume("disabled", Assets.ui("button_disabled"));
    this.setNineSlice(4, 4, 4, 4);
    this.setWidth(width);
    this.setHeight(height);
    this.setLayer(Layer.UI);

    // Text is a Scratch for Java object too; it needs the same UI setup as a sprite.
    this.label = new Text(text, View.x(x), View.y(y + 2), 0);
    this.label.setTextSize(Style.TEXT);
    this.label.setTextColor(Style.WHITE);
    this.label.setAlign(TextAlign.CENTER);
    this.label.setLayer(Layer.UI);
    this.setPosition(View.x(x), View.y(y));
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
  }

  @Override
  public void setPosition(double x, double y) {
    super.setPosition(x, y);
    if (this.label != null) {
      this.label.setPosition(x, y - 2);
    }
  }

  public void setText(String text) {
    this.label.showText(text);
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
    this.switchCostume(enabled ? "normal" : "disabled");
  }

  public void setShown(boolean shown) {
    if (shown) {
      this.show();
      this.label.show();
    } else {
      this.hide();
      this.label.hide();
    }
  }

  @Override
  public void run() {
    if (this.enabled && this.isVisible()) {
      this.switchCostume(this.isTouchingMousePointer() ? "hover" : "normal");
    }
  }

  @Override
  public void whenClicked(MouseCode button) {
    if (button == MouseCode.LEFT && this.enabled && this.isVisible() && this.action != null) {
      Sfx.play(this.getStage(), "click", 35);
      this.action.run();
    }
  }
}
