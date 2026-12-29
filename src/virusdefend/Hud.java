package virusdefend;

import java.util.Locale;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/**
 * The text, buttons, and meters around the board, built directly with Scratch
 * {@link Text} and {@link Sprite} objects.
 *
 * <p>This class only presents state and forwards button actions to GameStage.
 * {@link #sync(GameSnapshot, DefenseType, int, boolean)} copies one immutable
 * snapshot into the widgets; it does not advance the simulation or change rules.
 */
final class Hud {
  private final GameStage stage;
  private final Game game;
  private final DefenseCard[] cards = new DefenseCard[3];

  private Text creditsLabel;
  private Text waveLabel;
  private Text shieldValue;
  private Text integrityValue;
  private Sprite[] shieldMeter;
  private Sprite[] integrityMeter;
  private Button startButton;
  private Button upgradeButton;
  private Button repairShieldButton;
  private Button repairIntegrityButton;
  private Sprite selectionPanel;
  private Text selectionLabel;
  private Sprite messagePanel;
  private Text messageLabel;
  private Sprite pausePanel;
  private Text pauseLabel;
  private Button resumeButton;
  private Button restartButton;
  private Button titleButton;
  private int messageTicks;

  Hud(GameStage stage, Game game) {
    this.stage = stage;
    this.game = game;
    this.buildHud();
    this.buildPauseMenu();
  }

  private Text text(String value, double x, double y, double size, Color color) {
    return this.text(value, x, y, size, color, TextAlign.CENTER);
  }

  private Text text(String value, double x, double y, double size, Color color, TextAlign align) {
    Text text = new Text(value, View.x(x), View.y(y), 0);
    text.setTextSize(size);
    text.setTextColor(color);
    text.setAlign(align);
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

  private Sprite icon(String name, double x, double y, double size) {
    Sprite icon = new Sprite();
    icon.addCostume("icon", Assets.ui(name));
    icon.setWidth(size);
    icon.setHeight(size);
    icon.setPosition(View.x(x), View.y(y));
    icon.setLayer(Layer.UI);
    icon.disableHitbox();
    this.stage.add(icon);
    return icon;
  }

  private void hudBar(double centerY, double height, Color color) {
    Sprite bar = new Sprite();
    bar.addCostume("pixel", Assets.ui("white"));
    bar.setWidth(Style.WIDTH);
    bar.setHeight(height);
    bar.setPosition(View.x(320), View.y(centerY));
    bar.setTint(color);
    bar.setLayer(Layer.UI);
    bar.disableHitbox();
    this.stage.add(bar);
  }

  /** Makes three hard-edged pixel segments and adds them to the stage. */
  private Sprite[] meter(double centerX, double centerY, int maximum) {
    Sprite[] segments = new Sprite[maximum];
    double totalWidth = maximum * 12 + (maximum - 1) * 3;
    for (int i = 0; i < maximum; i++) {
      Sprite segment = new Sprite();
      segment.addCostume("pixel", Assets.ui("white"));
      segment.setWidth(12);
      segment.setHeight(5);
      segment.setLayer(Layer.UI);
      segment.disableHitbox();
      double x = centerX - totalWidth / 2 + 6 + i * 15;
      segment.setPosition(View.x(x), View.y(centerY));
      this.stage.add(segment);
      segments[i] = segment;
    }
    return segments;
  }

  private void setMeter(Sprite[] segments, int value, Color filled) {
    for (int i = 0; i < segments.length; i++) {
      segments[i].setTint(i < value ? filled : Style.rgb(0x52616b));
    }
  }

  private void buildHud() {
    // Opaque UI bars also clip world-space range rings at the playfield edges.
    this.hudBar(21, 42, Style.INK);
    this.hudBar(330, 60, Style.INK);
    this.hudBar(42, 2, Style.GREEN_LIGHT);
    this.hudBar(300, 2, Style.GREEN_LIGHT);
    this.icon("credit", 18, 21, 12);
    this.creditsLabel = this.text("0", 34, 21, Style.TEXT, Style.GOLD_LIGHT, TextAlign.LEFT);
    this.stage.add(this.creditsLabel);
    this.waveLabel = this.text("", 242, 21, Style.TEXT, Style.WHITE);
    this.stage.add(this.waveLabel);

    this.icon("shield", 346, 13, 16);
    this.stage.add(this.text(Lang.t("hud.shield"), 358, 13, Style.TEXT,
        Style.CYAN_LIGHT, TextAlign.LEFT));
    this.shieldValue = this.text("", 470, 13, Style.TEXT, Style.CYAN_LIGHT);
    this.stage.add(this.shieldValue);
    this.shieldMeter = this.meter(414, 33, 3);

    this.icon("integrity", 500, 13, 16);
    this.stage.add(this.text(Lang.t("hud.integrity"), 512, 13, Style.TEXT,
        Style.GOLD_LIGHT, TextAlign.LEFT));
    this.integrityValue = this.text("", 614, 13, Style.TEXT, Style.GOLD_LIGHT);
    this.stage.add(this.integrityValue);
    this.integrityMeter = this.meter(562, 33, 3);

    DefenseType[] types = {DefenseType.PULSE, DefenseType.FIREWALL, DefenseType.EMP};
    for (int i = 0; i < types.length; i++) {
      DefenseType type = types[i];
      this.cards[i] = new DefenseCard(type, i + 1, 58 + i * 106, 330,
          () -> this.stage.selectType(type));
      this.stage.add(this.cards[i]);
    }
    this.startButton = new Button(Lang.t("button.startWave"), 568, 330, 128, 52,
        "button_cyan", this.stage::startWave);
    this.stage.add(this.startButton);
    this.upgradeButton = new Button("", 416, 317, 156, 24, this.stage::upgradeSelected);
    this.stage.add(this.upgradeButton);
    this.repairShieldButton = new Button(Lang.t("button.repairShield", Game.SHIELD_REPAIR_COST),
        377, 343, 76, 24, () -> this.stage.repair(GameEvent.RepairType.SHIELD));
    this.stage.add(this.repairShieldButton);
    this.repairIntegrityButton = new Button(Lang.t("button.repairIntegrity", Game.INTEGRITY_REPAIR_COST),
        455, 343, 76, 24, () -> this.stage.repair(GameEvent.RepairType.INTEGRITY));
    this.stage.add(this.repairIntegrityButton);

    this.selectionPanel = this.panel(416, 288, 176, 22);
    this.selectionLabel = this.text("", 416, 288, Style.TEXT, Style.GOLD_LIGHT);
    this.stage.add(this.selectionPanel);
    this.stage.add(this.selectionLabel);
    this.selectionPanel.hide();
    this.selectionLabel.hide();

    this.messagePanel = this.panel(320, 56, 360, 24);
    this.messageLabel = this.text("", 320, 56, Style.TEXT, Style.WHITE);
    this.stage.add(this.messagePanel);
    this.stage.add(this.messageLabel);
    this.messagePanel.hide();
    this.messageLabel.hide();
  }

  private void buildPauseMenu() {
    this.pausePanel = this.panel(320, 180, 320, 230);
    this.pauseLabel = this.text(Lang.t("pause.title"), 320, 100, Style.BIG, Style.GOLD_LIGHT);
    this.resumeButton = new Button(Lang.t("button.resume"), 320, 154, 190, 36,
        () -> this.stage.setPaused(false));
    this.restartButton = new Button(Lang.t("button.restart"), 320, 202, 190, 36,
        () -> Window.getInstance().setStage(new GameStage(new Game())));
    this.titleButton = new Button(Lang.t("button.title"), 320, 248, 190, 34, "button_cyan",
        () -> Window.getInstance().setStage(new TitleStage()));
    this.stage.add(this.pausePanel);
    this.stage.add(this.pauseLabel);
    this.stage.add(this.resumeButton);
    this.stage.add(this.restartButton);
    this.stage.add(this.titleButton);
    this.setPauseVisible(false);
  }

  /** Copies the changing values from the snapshot into the Scratch text and sprites. */
  void sync(GameSnapshot state, DefenseType selectedType, int selectedSocket, boolean paused) {
    this.creditsLabel.showText(Integer.toString(state.credits()));
    String phase = state.phase() == Phase.BUILD ? Lang.t("hud.build") : Lang.t("hud.running");
    this.waveLabel.showText(Lang.t("hud.wave", state.wave(), Level.WAVE_COUNT) + "  " + phase);
    this.shieldValue.showText(state.cpu().shield() + "/" + state.cpu().maxShield());
    this.integrityValue.showText(state.cpu().integrity() + "/" + state.cpu().maxIntegrity());
    this.setMeter(this.shieldMeter, state.cpu().shield(), Style.CYAN);
    this.setMeter(this.integrityMeter, state.cpu().integrity(), Style.GOLD);

    for (int i = 0; i < this.cards.length; i++) {
      DefenseType type = this.cards[i].type();
      this.cards[i].setSelected(type == selectedType);
      this.cards[i].setAffordable(state.credits() >= type.cost());
    }

    boolean build = state.phase() == Phase.BUILD && !paused;
    this.startButton.setEnabled(build);
    this.startButton.setText(Lang.t(state.phase() == Phase.RUNNING
        ? "button.waveRunning" : "button.startWave"));
    this.repairShieldButton.setShown(build);
    this.repairIntegrityButton.setShown(build);
    this.repairShieldButton.setEnabled(build && state.cpu().shield() < state.cpu().maxShield()
        && state.credits() >= Game.SHIELD_REPAIR_COST);
    this.repairIntegrityButton.setEnabled(build && state.cpu().integrity() < state.cpu().maxIntegrity()
        && state.credits() >= Game.INTEGRITY_REPAIR_COST);

    Defense selected = selectedSocket < 0 ? null : this.game.defenseAt(selectedSocket);
    boolean showSelected = selected != null && !paused;
    if (showSelected) {
      this.selectionPanel.show();
      this.selectionLabel.show();
      this.selectionLabel.showText(Lang.t("selection.info", fullName(selected.type()),
          selected.level(), (int) Math.round(selected.range())));
      this.upgradeButton.setShown(true);
      this.upgradeButton.setEnabled(!selected.isMaxLevel() && state.credits() >= selected.upgradeCost());
      this.upgradeButton.setText(selected.isMaxLevel() ? Lang.t("button.max")
          : Lang.t("button.upgrade", selected.upgradeCost()));
    } else {
      this.selectionPanel.hide();
      this.selectionLabel.hide();
      this.upgradeButton.setShown(false);
    }
  }

  void showMessage(String text, Color color) {
    this.messageLabel.showText(text);
    this.messageLabel.setTextColor(color);
    this.messagePanel.show();
    this.messageLabel.show();
    this.messageTicks = 120;
  }

  void tickMessage() {
    if (this.messageTicks > 0 && --this.messageTicks == 0) {
      this.messagePanel.hide();
      this.messageLabel.hide();
    }
  }

  void setPauseVisible(boolean paused) {
    if (paused) {
      this.pausePanel.show();
      this.pauseLabel.show();
      this.resumeButton.setShown(true);
      this.restartButton.setShown(true);
      this.titleButton.setShown(true);
    } else {
      this.pausePanel.hide();
      this.pauseLabel.hide();
      this.resumeButton.setShown(false);
      this.restartButton.setShown(false);
      this.titleButton.setShown(false);
    }
  }

  static String fullName(DefenseType type) {
    return Lang.t("defense." + type.name().toLowerCase(Locale.ROOT) + ".full");
  }
}
