package virusdefend;

import org.openpatch.scratch.Sprite;

/**
 * One fixed build socket and its hover/selection highlight.
 * The socket never moves or rotates; GameStage hit-testing uses its board
 * position and stable index, while this class only displays the highlight.
 */
public final class SocketView extends Sprite {
  private final int index;
  private final Point position;
  private final Sprite highlight;

  public SocketView(int index, Point position) {
    this.index = index;
    this.position = position;
    this.addCostume("socket", Assets.sprite("socket"));
    this.setPosition(View.x(position), View.y(position));
    this.disableHitbox();
    this.highlight = new Sprite();
    this.highlight.addCostume("highlight", Assets.ui("socket_highlight"));
    this.highlight.setPosition(View.x(position), View.y(position));
    this.highlight.disableHitbox();
    this.highlight.hide();
  }

  public int index() {
    return this.index;
  }

  public Point position() {
    return this.position;
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.highlight);
  }

  @Override
  public void whenRemovedFromStage() {
    this.highlight.remove();
  }

  public void setHighlighted(boolean highlighted) {
    if (highlighted) {
      this.highlight.show();
    } else {
      this.highlight.hide();
    }
  }
}
