package virusdefend;

import java.util.Arrays;
import java.util.List;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;

/**
 * Entry point for the game, similar to Scratch's green flag.
 *
 * <p>Pixel-art mode must be selected <strong>before</strong> the {@code Window}
 * is constructed so its renderer uses nearest-neighbour scaling. The optional
 * arguments only choose the initial screen or starting credits; they do not
 * change the rules. From here, read {@link GameStage} for the running game and
 * {@link TitleStage} for the normal first screen.
 */
public final class Main {
  private Main() {}

  public static void main(String[] args) {
    // Set the rendering style before Window creates its renderer.
    Window.usePixelArt();
    Window window = new Window(Style.WIDTH, Style.HEIGHT);
    List<String> arguments = Arrays.asList(args);
    Stage initial;
    if (arguments.contains("--game")) {
      initial = new GameStage(new Game());
    } else if (arguments.contains("--debug")) {
      // Debug starts with extra credits for UI and balance inspection, not invulnerability.
      initial = new GameStage(new Game(Level.standard(), 1000));
    } else if (arguments.contains("--help")) {
      initial = new HelpStage();
    } else {
      initial = new TitleStage();
    }
    window.setStage(initial);
  }
}
