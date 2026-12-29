package virusdefend;

import java.util.Locale;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * Bottom-bar defense selector with icon, hotkey, cost, and selection corners.
 * It is a Sprite owning several child sprites/text objects; run() updates only
 * their appearance and whenClicked() asks GameStage to select this defense type.
 */
public final class DefenseCard extends Sprite {
  private final DefenseType type;
  private final Runnable action;
  private final Sprite icon;
  private final Sprite selection;
  private final Text hotkey;
  private final Text name;
  private final Text cost;
  private boolean selected;
  private boolean affordable = true;

  public DefenseCard(DefenseType type, int hotkey, double x, double y, Runnable action) {
    this.type = type;
    this.action = action;
    this.addCostume("card", Assets.ui("card"));
    this.setNineSlice(5, 5, 5, 5);
    this.setWidth(104);
    this.setHeight(52);
    this.setPosition(View.x(x), View.y(y));
    this.setLayer(Layer.UI);

    this.selection = new Sprite();
    this.selection.addCostume("selection", Assets.ui("socket_highlight"));
    this.selection.setWidth(104);
    this.selection.setHeight(52);
    this.selection.setPosition(View.x(x), View.y(y));
    this.selection.setLayer(Layer.UI);
    this.selection.disableHitbox();
    this.selection.hide();

    this.icon = new Sprite();
    this.icon.addCostume("icon", Assets.sprite(type.name().toLowerCase(Locale.ROOT)));
    this.icon.setPosition(View.x(x - 28), View.y(y));
    this.icon.setLayer(Layer.UI);
    this.icon.disableHitbox();
    this.hotkey = text(Integer.toString(hotkey), x - 43, y - 17, Style.GOLD_LIGHT);
    this.name = text(Lang.t("defense." + type.name().toLowerCase(Locale.ROOT)),
        x + 20, y - 10, Style.WHITE);
    this.cost = text(Integer.toString(type.cost()), x + 20, y + 12, Style.GOLD_LIGHT);
  }

  private Text text(String value, double x, double y, Color color) {
    Text text = new Text(value, View.x(x), View.y(y), 0);
    text.setTextSize(Style.TEXT);
    text.setTextColor(color);
    text.setAlign(TextAlign.CENTER);
    text.setLayer(Layer.UI);
    return text;
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.selection);
    this.getStage().add(this.icon);
    this.getStage().add(this.hotkey);
    this.getStage().add(this.name);
    this.getStage().add(this.cost);
  }

  @Override
  public void whenRemovedFromStage() {
    this.selection.remove();
    this.icon.remove();
    this.hotkey.remove();
    this.name.remove();
    this.cost.remove();
  }

  public DefenseType type() {
    return this.type;
  }

  public void setSelected(boolean selected) {
    this.selected = selected;
  }

  public void setAffordable(boolean affordable) {
    this.affordable = affordable;
  }

  @Override
  public void run() {
    if (this.selected || this.isTouchingMousePointer()) {
      this.selection.show();
    } else {
      this.selection.hide();
    }
    this.icon.setTransparency(this.affordable ? 0 : 45);
  }

  @Override
  public void whenClicked(MouseCode button) {
    if (button == MouseCode.LEFT && this.action != null) {
      Sfx.play(this.getStage(), "click", 35);
      this.action.run();
    }
  }
}
