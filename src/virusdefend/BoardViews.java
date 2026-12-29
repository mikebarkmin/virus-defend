package virusdefend;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;

/**
 * Scratch sprites that display the board without owning the simulation.
 *
 * <p>Maps use stable entity IDs to reuse views between frames. Each sync creates
 * missing views, updates existing ones from the snapshot, and removes views whose
 * entities disappeared. Range indicators and hit effects are presentation only;
 * {@link Game} remains responsible for movement, damage, and rewards.
 */
final class BoardViews {
  private final Stage stage;
  private final Game game;
  private final List<SocketView> socketViews = new ArrayList<>();
  private final Map<Integer, EnemyView> enemyViews = new HashMap<>();
  private final Map<Integer, DefenseView> defenseViews = new HashMap<>();
  private final Map<Integer, ProjectileView> projectileViews = new HashMap<>();
  private final CpuView cpuView;
  private final Sprite rangeView;

  BoardViews(Stage stage, Game game) {
    this.stage = stage;
    this.game = game;

    this.rangeView = new Sprite();
    this.rangeView.addCostume("range", Assets.ui("range"));
    this.rangeView.setLayer(Layer.BACKGROUND);
    this.rangeView.setTransparency(25);
    this.rangeView.disableHitbox();
    this.rangeView.hide();
    stage.add(this.rangeView);

    List<Point> sockets = game.sockets();
    for (int i = 0; i < sockets.size(); i++) {
      SocketView socket = new SocketView(i, sockets.get(i));
      this.socketViews.add(socket);
      stage.add(socket);
    }
    this.cpuView = new CpuView();
    stage.add(this.cpuView);
  }

  /** Updates the board from one immutable snapshot of the simulation. */
  void sync(GameSnapshot state, int hoverSocket, int selectedSocket,
      DefenseType selectedType, boolean paused) {
    this.cpuView.update(state.cpu());
    for (SocketView socket : this.socketViews) {
      socket.setHighlighted(socket.index() == hoverSocket || socket.index() == selectedSocket);
    }

    Defense selected = selectedSocket < 0 ? null : this.game.defenseAt(selectedSocket);
    if (selected != null && !paused) {
      this.showRange(selected.position(), selected.range(), this.rangeColor(selected.type()));
    } else if (selectedType != null && hoverSocket >= 0
        && this.game.defenseAt(hoverSocket) == null && !paused) {
      this.showRange(this.game.level().socket(hoverSocket), selectedType.range(1),
          this.rangeColor(selectedType));
    } else {
      this.rangeView.hide();
    }
    this.syncEntities(state);
  }

  /** Returns the socket nearest to a board position, or -1 when none is close. */
  int socketAt(double x, double y) {
    int best = -1;
    double bestDistance = 18 * 18;
    List<Point> sockets = this.game.sockets();
    for (int i = 0; i < sockets.size(); i++) {
      Point point = sockets.get(i);
      double dx = x - point.x();
      double dy = y - point.y();
      double distance = dx * dx + dy * dy;
      if (distance <= bestDistance) {
        best = i;
        bestDistance = distance;
      }
    }
    return best;
  }

  private void syncEntities(GameSnapshot state) {
    Set<Integer> seen = new HashSet<>();
    for (EnemySnapshot enemy : state.enemies()) {
      seen.add(enemy.id());
      EnemyView view = this.enemyViews.get(enemy.id());
      if (view == null) {
        view = new EnemyView(enemy);
        this.enemyViews.put(enemy.id(), view);
        this.stage.add(view);
      }
      view.update(enemy, state.routes().get(enemy.routeIndex()));
    }
    this.removeMissing(this.enemyViews, seen);

    seen.clear();
    for (DefenseSnapshot defense : state.defenses()) {
      seen.add(defense.id());
      DefenseView view = this.defenseViews.get(defense.id());
      if (view == null) {
        view = new DefenseView(defense);
        this.defenseViews.put(defense.id(), view);
        this.stage.add(view);
      }
      view.update(defense);
    }
    this.removeMissing(this.defenseViews, seen);

    seen.clear();
    for (ProjectileSnapshot projectile : state.projectiles()) {
      seen.add(projectile.id());
      ProjectileView view = this.projectileViews.get(projectile.id());
      if (view == null) {
        view = new ProjectileView(projectile);
        this.projectileViews.put(projectile.id(), view);
        this.stage.add(view);
      }
      view.update(projectile, this.enemyPosition(state, projectile.targetId()));
    }
    this.removeMissing(this.projectileViews, seen);
  }

  /**
   * Removes views whose IDs are absent from the latest snapshot.
   * Iterate over a copied key list because removing through a live map iterator
   * is unreliable in Codebude and can also cause concurrent-modification errors.
   */
  private <T extends Sprite> void removeMissing(Map<Integer, T> views, Set<Integer> seen) {
    for (Integer id : new ArrayList<>(views.keySet())) {
      if (!seen.contains(id)) {
        T view = views.get(id);
        views.remove(id);
        if (view != null) {
          view.remove();
        }
      }
    }
  }

  private Point enemyPosition(GameSnapshot state, int id) {
    for (EnemySnapshot enemy : state.enemies()) {
      if (enemy.id() == id) {
        return enemy.position();
      }
    }
    return null;
  }

  private Color rangeColor(DefenseType type) {
    return type == DefenseType.EMP ? Style.GOLD_LIGHT : Style.CYAN;
  }

  private void showRange(Point position, double range, Color color) {
    this.rangeView.setWidth(range * 2);
    this.rangeView.setHeight(range * 2);
    this.rangeView.setPosition(View.x(position), View.y(position));
    this.rangeView.setTint(color);
    this.rangeView.show();
  }

  void setEnemyWalking(boolean walking) {
    for (EnemyView view : this.enemyViews.values()) {
      view.setWalking(walking);
    }
  }

  void aimDefense(GameEvent event) {
    DefenseView view = this.defenseViews.get(event.sourceId());
    if (view != null) {
      view.aimAt(event.targetPosition());
    }
  }

  void empBlast(GameEvent event) {
    Defense defense = this.game.defenseById(event.sourceId());
    double radius = defense == null ? 42 : defense.blastRadius();
    this.stage.add(new EffectView("range", event.targetPosition(), 12, radius * 2,
        24, Style.CYAN, 0));
  }

  void projectileHit(GameEvent event) {
    EnemyView hit = this.enemyViews.get(event.targetId());
    if (hit != null) {
      hit.hit();
    }
    this.stage.add(new EffectView("white", event.position(), 4, 14, 12, Style.GOLD_LIGHT, 0));
  }

  void deathEffect(GameEvent event) {
    this.stage.add(new EffectView("white", event.position(), 6, 24, 18,
        event.enemyType() == EnemyType.WORM ? Style.LIME : Style.MAGENTA, 0.25));
  }

  void cpuHit() {
    this.cpuView.hit();
    this.stage.add(new EffectView("range", Level.CPU_CENTER, 30, 100, 30, Style.MAGENTA, 0));
  }
}
