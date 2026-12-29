package virusdefend;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/**
 * Initial Scratch Stage with clickable Start/Help actions and animated viruses.
 * Button callbacks replace the stage through Window.getInstance().setStage(...).
 * The decorations use the same addAnimation/playAnimation API as EnemyView.
 */
public final class TitleStage extends Stage {
  public TitleStage() {
    Sfx.load(this);
    this.addBackdrop("title", Assets.TITLE, true);
    Sprite panel = panel(320, 184, 400, 238);
    panel.setTransparency(8);
    this.add(panel);
    this.add(text(Lang.t("title.name"), 320, 96, Style.BIG, Style.MAGENTA));
    this.add(text(Lang.t("title.subtitle"), 320, 132, Style.TEXT, Style.CYAN_LIGHT));
    this.add(new Button(Lang.t("title.start"), 320, 190, 200, 38,
        () -> Window.getInstance().setStage(new GameStage(new Game()))));
    this.add(new Button(Lang.t("title.help"), 320, 240, 200, 34, "button_cyan",
        () -> Window.getInstance().setStage(new HelpStage())));
    this.add(text(Lang.t("title.footer"), 320, 330, Style.TEXT, Style.MUTED));

    Sprite cpu = new Sprite();
    cpu.addCostume("cpu", Assets.sprite("cpu"));
    cpu.setPosition(View.x(Level.CPU_CENTER), View.y(Level.CPU_CENTER));
    cpu.disableHitbox();
    this.add(cpu);
    this.add(virus("bit_bug", 72, 82, 0.14));
    this.add(virus("worm", 72, 272, 0.10));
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

  private Sprite virus(String id, double x, double y, double interval) {
    Sprite virus = new Sprite() {
      @Override
      public void run() {
        this.playAnimation("walk");
      }
    };
    virus.addCostume("idle", Assets.sprite(id));
    virus.addAnimation("walk", Assets.sprite(id + "_walk%d"), 8);
    virus.setAnimationInterval(interval);
    virus.setPosition(View.x(x), View.y(y));
    virus.setDirection(90);
    virus.disableHitbox();
    virus.playAnimation("walk");
    return virus;
  }
}
