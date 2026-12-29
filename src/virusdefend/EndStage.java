package virusdefend;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/**
 * Win/loss summary built from the final Game state.
 * It reads the CPU snapshot and run statistics, then offers Retry with a fresh
 * Game or a return to TitleStage; it does not continue the simulation.
 */
public final class EndStage extends Stage {
  public EndStage(Game game) {
    Sfx.load(this);
    this.addBackdrop("board", Assets.BOARD, true);
    CpuView cpu = new CpuView();
    this.add(cpu);
    cpu.update(game.cpu().snapshot());
    boolean won = game.isWon();
    this.add(panel(320, 180, 460, 248));
    this.add(text(Lang.t(won ? "end.win" : "end.lose"), 320, 82, Style.BIG,
        won ? Style.CYAN_LIGHT : Style.MAGENTA));
    this.add(text(Lang.t(won ? "end.winSub" : "end.loseSub"), 320, 122,
        Style.TEXT, Style.WHITE));
    this.add(text(Lang.t("end.stats", game.completedWaves(), Level.WAVE_COUNT,
        game.totalKills(), game.totalLeaks()), 320, 158, Style.TEXT, Style.GOLD_LIGHT));
    this.add(new Button(Lang.t("button.retry"), 320, 208, 200, 36,
        () -> Window.getInstance().setStage(new GameStage(new Game()))));
    this.add(new Button(Lang.t("button.title"), 320, 254, 200, 34, "button_cyan",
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
