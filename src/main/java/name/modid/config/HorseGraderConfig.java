package name.modid.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;

public class HorseGraderConfig {
  private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(),
      "horse-grader.properties");
  private static boolean enableGui = true;
  private static String statsMode = "internal";
  private static boolean enableHeaderGrade = true;

  public static boolean isEnableGui() {
    return enableGui;
  }

  public static void setEnableGui(boolean value) {
    enableGui = value;
    save();
  }

  public static String getStatsMode() {
    return statsMode;
  }

  public static void setStatsMode(String value) {
    statsMode = value;
    save();
  }

  public static boolean isEnableHeaderGrade() {
    return enableHeaderGrade;
  }

  public static void setEnableHeaderGrade(boolean value) {
    enableHeaderGrade = value;
    save();
  }

  public static void load() {
    if (!CONFIG_FILE.exists()) {
      save();
      return;
    }

    Properties props = new Properties();
    try {
      props.load(Files.newInputStream(CONFIG_FILE.toPath()));
      enableGui = Boolean.parseBoolean(props.getProperty("enableGui", "true"));
      statsMode = props.getProperty("statsMode", "internal");
      enableHeaderGrade = Boolean.parseBoolean(props.getProperty("enableHeaderGrade", "true"));
    } catch (IOException e) {
      // Use defaults if loading fails
    }
  }

  public static void save() {
    Properties props = new Properties();
    props.setProperty("enableGui", String.valueOf(enableGui));
    props.setProperty("statsMode", statsMode);
    props.setProperty("enableHeaderGrade", String.valueOf(enableHeaderGrade));
    try {
      FileWriter writer = new FileWriter(CONFIG_FILE);
      props.store(writer, "Horse Grader Configuration");
      writer.close();
    } catch (IOException e) {
      // Ignore save errors
    }
  }
}
