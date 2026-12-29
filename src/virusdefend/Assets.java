package virusdefend;

/**
 * Classpath asset paths shared by desktop and Codebude.
 * Keeping path construction here means sprite code does not duplicate folder
 * names or depend on the machine's absolute installation directory.
 */
public final class Assets {
  public static final String BOARD = "assets/backgrounds/board.png";
  public static final String TITLE = "assets/backgrounds/title.png";

  private Assets() {}

  public static String sprite(String name) {
    return "assets/sprites/" + name + ".png";
  }

  public static String ui(String name) {
    return "assets/ui/" + name + ".png";
  }

  public static String sfx(String name) {
    return "assets/sfx/" + name + ".ogg";
  }
}
