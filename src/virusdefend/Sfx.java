package virusdefend;

import java.util.HashMap;
import java.util.Map;
import org.openpatch.scratch.Stage;

/**
 * Loads and plays the synthesized sound set through Scratch's Stage API.
 * playSoundCopy allows overlapping effects; the short per-name throttle avoids
 * an unpleasant stack of identical sounds when many shots happen together.
 */
public final class Sfx {
  private static final String[] NAMES = {"click", "error", "build", "upgrade", "repair",
    "shot", "emp", "kill", "leak", "wave", "win", "lose"};
  private static final Map<String, Long> LAST = new HashMap<>();

  private Sfx() {}

  public static void load(Stage stage) {
    for (String name : NAMES) {
      stage.addSound(name, Assets.sfx(name));
    }
  }

  public static void play(Stage stage, String name, double volume) {
    if (stage == null) {
      return;
    }
    long now = System.nanoTime();
    Long previous = LAST.get(name);
    long minimumGap = name.equals("shot") ? 45_000_000L : 25_000_000L;
    if (previous != null && now - previous < minimumGap) {
      return;
    }
    LAST.put(name, now);
    stage.playSoundCopy(name, volume);
  }
}
