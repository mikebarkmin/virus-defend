package virusdefend;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/**
 * One-screen rules and controls reference built from direct Scratch Text/Sprite
 * objects. Text comes from Lang/messages.properties; Back returns to TitleStage.
 */
public final class HelpStage extends Stage {
  public HelpStage() {
    Sfx.load(this);
    this.addBackdrop("help", Assets.TITLE, true);
    this.add(panel(320, 180, 570, 292));
    this.add(text(Lang.t("help.title"), 320, 56, Style.BIG, Style.GOLD_LIGHT));
    String[] lines = {"help.line1", "help.line2", "help.line3", "help.line4",
      "help.line5", "help.line6", "help.line7"};
    for (int i = 0; i < lines.length; i++) {
      this.add(text(Lang.t(lines[i]), 320, 94 + i * 27, Style.TEXT, Style.WHITE));
    }
    this.add(new Button(Lang.t("button.back"), 320, 296, 180, 34,
        () -> Window.getInstance().setStage(new TitleStage())));
  }

  private Text text(String value, double x, double y, double size, Color color) {
    Text text = new Text(value, View.x(x), View.y(y), 0);
    text.setTextSize(size);
    text.setTextColor(color);
    text.setAlign(TextAlign.CENTER);
    text.setLayer(Layer.UI);
    return text;
  }

  private Sprite panel(double x, double y, double width, double height) {
    Sprite panel = new Sprite();
    panel.addCostume("panel", Assets.ui("panel"));
    panel.setNineSlice(6, 6, 6, 6);
    panel.setWidth(width);
    panel.setHeight(height);
    panel.setPosition(View.x(x), View.y(y));
    panel.setLayer(Layer.UI);
    panel.disableHitbox();
    return panel;
  }
}
