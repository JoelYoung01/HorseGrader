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

  public static boolean isEnableGui() {
    return enableGui;
  }

  public static void setEnableGui(boolean value) {
    enableGui = value;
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
    } catch (IOException e) {
      // Use defaults if loading fails
    }
  }

  public static void save() {
    Properties props = new Properties();
    props.setProperty("enableGui", String.valueOf(enableGui));
    try {
      FileWriter writer = new FileWriter(CONFIG_FILE);
      props.store(writer, "Horse Grader Configuration");
      writer.close();
    } catch (IOException e) {
      // Ignore save errors
    }
  }
}
