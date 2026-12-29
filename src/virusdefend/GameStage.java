package virusdefend;

import java.util.List;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;

/**
 * Scratch frontend controller for the running game.
 *
 * <p>Scratch calls input callbacks, then the stage's {@code run()}, then sprite
 * {@code run()} methods. This class owns selection, pause/end state, and the
 * fixed simulation tick. It asks {@link Hud} to update text/buttons and
 * {@link BoardViews} to update board sprites; those helpers do not decide game
 * rules. {@link Game} remains plain Java and can be tested without a window.
 *
 * <p>Game events are facts such as {@code SHOT} or {@code CPU_HIT}. This class
 * turns those facts into sound, messages, and short visual effects.
 */
public final class GameStage extends Stage {
  private final Game game;
  private final BoardViews boardViews;
  private final Hud hud;

  private DefenseType selectedType = DefenseType.PULSE;
  private int selectedSocket = -1;
  private int hoverSocket = -1;
  private boolean paused;
  private int endCountdown = -1;

  public GameStage(Game game) {
    this.game = game;
    Sfx.load(this);
    this.addBackdrop("board", Assets.BOARD, true);
    this.boardViews = new BoardViews(this, game);
    this.hud = new Hud(this, game);
    this.sync();
  }

  private boolean inputBlocked() {
    return this.paused || this.endCountdown >= 0;
  }

  /** Called by the HUD buttons; package-local keeps the callback wiring small. */
  void setPaused(boolean paused) {
    if (paused && this.endCountdown >= 0) {
      return;
    }
    this.paused = paused;
    this.boardViews.setEnemyWalking(!paused);
    this.hud.setPauseVisible(paused);
    this.sync();
  }

  void selectType(DefenseType type) {
    if (this.inputBlocked()) {
      return;
    }
    this.selectedType = type;
    this.selectedSocket = -1;
    this.sync();
  }

  void startWave() {
    if (this.inputBlocked()) {
      return;
    }
    if (this.game.startWave()) {
      this.selectedSocket = -1;
      this.sync();
    }
  }

  void upgradeSelected() {
    if (this.inputBlocked() || this.selectedSocket < 0) {
      return;
    }
    Defense defense = this.game.defenseAt(this.selectedSocket);
    if (defense == null) {
      return;
    }
    if (!this.game.upgrade(this.selectedSocket)) {
      this.hud.showMessage(this.game.credits() < defense.upgradeCost()
          ? Lang.t("message.noCredits") : Lang.t("button.max"), Style.BAD);
    }
    this.sync();
  }

  void repair(GameEvent.RepairType type) {
    if (this.inputBlocked()) {
      return;
    }
    if (!this.game.repair(type)) {
      int cost = type == GameEvent.RepairType.SHIELD
          ? Game.SHIELD_REPAIR_COST : Game.INTEGRITY_REPAIR_COST;
      this.hud.showMessage(this.game.credits() < cost
          ? Lang.t("message.noCredits") : Lang.t("message.full"), Style.BAD);
    }
    this.sync();
  }

  @Override
  public void whenMouseClicked(MouseCode button) {
    if (this.inputBlocked()) {
      return;
    }
    if (button == MouseCode.RIGHT) {
      this.selectedType = null;
      this.selectedSocket = -1;
      this.sync();
      return;
    }
    if (button != MouseCode.LEFT) {
      return;
    }
    // Mouse input arrives in Scratch coordinates; the model uses board coordinates.
    double x = View.boardX(this.getMouseX());
    double y = View.boardY(this.getMouseY());
    if (y < 44 || y >= 300) {
      return;
    }
    int socket = this.boardViews.socketAt(x, y);
    if (socket < 0) {
      this.selectedSocket = -1;
      this.sync();
      return;
    }
    if (this.game.defenseAt(socket) != null) {
      this.selectedSocket = socket;
      this.selectedType = null;
    } else if (this.selectedType != null) {
      if (!this.game.build(socket, this.selectedType)) {
        this.hud.showMessage(this.game.defenseAt(socket) != null
            ? Lang.t("message.occupied") : Lang.t("message.noCredits"), Style.BAD);
      }
    } else {
      this.selectedSocket = socket;
      this.hud.showMessage(Lang.t("message.selectDefense"), Style.BAD);
    }
    this.sync();
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      if (this.paused) {
        this.setPaused(false);
      } else if (!this.inputBlocked() && (this.selectedType != null || this.selectedSocket >= 0)) {
        this.selectedType = null;
        this.selectedSocket = -1;
        this.sync();
      } else if (!this.inputBlocked()) {
        this.setPaused(true);
      }
      return;
    }
    if (this.inputBlocked()) {
      return;
    }
    if (key == KeyCode.DIGIT_1) {
      this.selectType(DefenseType.PULSE);
    } else if (key == KeyCode.DIGIT_2) {
      this.selectType(DefenseType.FIREWALL);
    } else if (key == KeyCode.DIGIT_3) {
      this.selectType(DefenseType.EMP);
    } else if (key == KeyCode.U) {
      this.upgradeSelected();
    } else if (key == KeyCode.SPACE) {
      this.startWave();
    }
  }

  /**
   * Advances one fixed step when Scratch calls the stage 60 times per second.
   * Pause returns before touching the model. After a win/loss, a short countdown
   * keeps the final board visible before replacing this stage with EndStage.
   */
  @Override
  public void run() {
    if (this.paused) {
      return;
    }
    this.hud.tickMessage();
    if (this.endCountdown >= 0) {
      this.sync();
      if (--this.endCountdown < 0) {
        Window.getInstance().setStage(new EndStage(this.game));
      }
      return;
    }

    this.game.tick();
    this.processEvents(this.game.drainEvents());
    this.updateHover();
    this.sync();
    if (this.game.isGameOver() && this.endCountdown < 0) {
      this.boardViews.setEnemyWalking(false);
      this.endCountdown = 90;
    }
  }

  private void updateHover() {
    double x = View.boardX(this.getMouseX());
    double y = View.boardY(this.getMouseY());
    this.hoverSocket = y < 44 || y >= 300 ? -1 : this.boardViews.socketAt(x, y);
  }

  /** Takes one snapshot and gives the same immutable state to both renderers. */
  private void sync() {
    GameSnapshot state = this.game.snapshot();
    this.hud.sync(state, this.selectedType, this.selectedSocket, this.paused);
    this.boardViews.sync(state, this.hoverSocket, this.selectedSocket,
        this.selectedType, this.paused);
  }

  /** Turns simulation facts into sound, messages, and short sprite effects. */
  private void processEvents(List<GameEvent> events) {
    for (GameEvent event : events) {
      switch (event.type()) {
        case SHOT:
          Sfx.play(this, "shot", 20);
          this.boardViews.aimDefense(event);
          break;
        case EMP_BLAST:
          Sfx.play(this, "emp", 50);
          this.boardViews.aimDefense(event);
          this.boardViews.empBlast(event);
          break;
        case PROJECTILE_HIT:
          this.boardViews.projectileHit(event);
          break;
        case DEATH:
          Sfx.play(this, "kill", 28);
          this.boardViews.deathEffect(event);
          break;
        case CPU_HIT:
          Sfx.play(this, "leak", 55);
          this.boardViews.cpuHit();
          this.hud.showMessage(Lang.t("message.cpuHit"), Style.BAD);
          break;
        case BUILD:
          Sfx.play(this, "build", 45);
          this.hud.showMessage(Lang.t("message.built", Hud.fullName(event.defenseType())),
              Style.CYAN_LIGHT);
          break;
        case UPGRADE:
          Sfx.play(this, "upgrade", 45);
          this.hud.showMessage(Lang.t("message.upgraded", event.level()), Style.GOLD_LIGHT);
          break;
        case REPAIR:
          Sfx.play(this, "repair", 45);
          this.hud.showMessage(Lang.t("message.repaired"), Style.CYAN_LIGHT);
          break;
        case WAVE_START:
          Sfx.play(this, "wave", 45);
          this.hud.showMessage(Lang.t("message.wave", event.wave()), Style.GOLD_LIGHT);
          break;
        case WAVE_CLEAR:
          Sfx.play(this, "wave", 50);
          this.hud.showMessage(Lang.t("message.waveClear", event.amount()), Style.CYAN_LIGHT);
          break;
        case TRANSITION:
          if (event.toPhase() == Phase.WON || event.toPhase() == Phase.LOST) {
            this.boardViews.setEnemyWalking(false);
            this.endCountdown = 90;
            Sfx.play(this, event.toPhase() == Phase.WON ? "win" : "lose", 55);
          }
          break;
        default:
          break;
      }
    }
  }
}
