package virusdefend;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * UI text lookup shared by desktop and Codebude.
 * Locale.ROOT selects the base English bundle. The second {@code t} overload
 * replaces numbered placeholders such as {@code {0}} explicitly; String.format would
 * not understand that Scratch-style placeholder syntax.
 */
public final class Lang {
  private static final ResourceBundle BUNDLE =
      ResourceBundle.getBundle("virusdefend.messages", Locale.ROOT);

  private Lang() {}

  public static String t(String key) {
    return BUNDLE.getString(key);
  }

  public static String t(String key, Object... arguments) {
    String text = t(key);
    for (int i = 0; i < arguments.length; i++) {
      text = text.replace("{" + i + "}", String.valueOf(arguments[i]));
    }
    return text;
  }
}
