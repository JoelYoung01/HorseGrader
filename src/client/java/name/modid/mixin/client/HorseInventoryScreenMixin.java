package name.modid.mixin.client;

import name.modid.HorseGrader;
import name.modid.config.HorseGraderConfig;
import name.modid.util.HorseStatsUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.HorseInventoryScreen;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HorseInventoryScreen.class)
public class HorseInventoryScreenMixin {
  private static final double HEALTH_MIN = 15.0;
  private static final double HEALTH_MAX = 30.0;
  private static final double JUMP_MIN = 0.4;
  private static final double JUMP_MAX = 1.0;
  private static final double SPEED_MIN = 0.1125;
  private static final double SPEED_MAX = 0.3375;

  // Grade text colors (ARGB format for Minecraft 1.21.6+)
  private static final int COLOR_S_TIER = 0xFF9D4EDD; // Purple
  private static final int COLOR_A_TIER = 0xFFDAA520; // Darker Gold (Goldenrod)
  private static final int COLOR_B_TIER = 0xFF708090; // Slate Gray (more visible silver)
  private static final int COLOR_C_TIER = 0xFFB87333; // Copper
  private static final int COLOR_D_TIER = 0xFF808080; // Gray
  private static final int COLOR_F_TIER = 0xFFFF0000; // Red

  /**
   * Normalizes a value to a 0-1 range based on min/max values.
   * Matches the TypeScript implementation: clamp before normalization.
   */
  private double normalize(double value, double min, double max) {
    return normalize(value, min, max, false);
  }

  /**
   * Normalizes a value to a 0-1 range based on min/max values.
   * If roundValue is true, the value is rounded before normalization.
   * This is useful for health which gets rounded by Minecraft.
   * 
   * @param value      The value to normalize
   * @param min        Minimum value
   * @param max        Maximum value
   * @param roundValue If true, round the value before normalization
   * @return Normalized value between 0.0 and 1.0
   */
  private double normalize(double value, double min, double max, boolean roundValue) {
    if (max <= min)
      return 0.0;

    // Round the value if requested (for health that gets rounded by Minecraft)
    double processedValue = roundValue ? Math.round(value) : value;

    if (processedValue < min)
      return 0.0;
    if (processedValue > max)
      return 1.0;
    return (processedValue - min) / (max - min);
  }

  /**
   * Converts a normalized value (0.0-1.0) to a grade integer.
   * Returns: 0=S, 1=A, 2=B, 3=C, 4=D, 5=F
   * Lower numbers are better grades.
   */
  private int gradeNormalizedToInt(double normalized) {
    if (normalized > 0.99) {
      return 0; // S
    } else if (normalized > 0.95) {
      return 1; // A
    } else if (normalized > 0.90) {
      return 2; // B
    } else if (normalized > 0.80) {
      return 3; // C
    } else if (normalized > 0.70) {
      return 4; // D
    } else {
      return 5; // F
    }
  }

  /**
   * Converts a normalized health value (0.0-1.0) to a grade integer.
   * Uses different thresholds for health due to Minecraft rounding.
   * Returns: 0=S, 1=A, 2=B, 3=C, 4=D, 5=F
   */
  private int gradeNormalizedHealthToInt(double normalized) {
    if (normalized > .9666666666666667) {
      return 0; // S
    } else if (normalized > .90) {
      return 1; // A
    } else if (normalized > .8333333333333334) {
      return 2; // B
    } else if (normalized > .7666666666666667) {
      return 3; // C
    } else if (normalized > .7) {
      return 4; // D
    } else {
      return 5; // F
    }
  }

  /**
   * Converts a grade integer to its string representation.
   * 0=S, 1=A, 2=B, 3=C, 4=D, 5=F
   */
  private String gradeIntToString(int gradeInt) {
    return switch (gradeInt) {
      case 0 -> "S";
      case 1 -> "A";
      case 2 -> "B";
      case 3 -> "C";
      case 4 -> "D";
      case 5 -> "F";
      default -> "F"; // Default to F if unknown
    };
  }

  /**
   * Calculates the overall grade for a horse based on its stats.
   * Uses the lowest normalized value (worst stat) to determine the overall grade.
   * 
   * @param health Base health value
   * @param jump   Base jump strength value
   * @param speed  Base speed value
   * @return The overall grade integer (0=S, 1=A, 2=B, 3=C, 4=D, 5=F)
   */
  private int calculateOverallGradeInt(double health, double jump, double speed) {
    // Health is rounded by Minecraft, so we round it before normalization
    double healthScore = gradeNormalizedHealthToInt(normalize(health, HEALTH_MIN, HEALTH_MAX));
    double jumpScore = gradeNormalizedToInt(normalize(jump, JUMP_MIN, JUMP_MAX));
    double speedScore = gradeNormalizedToInt(normalize(speed, SPEED_MIN, SPEED_MAX));

    // Use the highest score to determine overall grade (high is bad grade)
    double highestScore = Math.max(Math.max(healthScore, jumpScore), speedScore);

    return (int) highestScore;
  }

  /**
   * Gets the color for a given grade integer.
   * 0=S, 1=A, 2=B, 3=C, 4=D, 5=F
   */
  private int getGradeColor(int gradeInt) {
    return switch (gradeInt) {
      case 0 -> COLOR_S_TIER;
      case 1 -> COLOR_A_TIER;
      case 2 -> COLOR_B_TIER;
      case 3 -> COLOR_C_TIER;
      case 4 -> COLOR_D_TIER;
      case 5 -> COLOR_F_TIER;
      default -> COLOR_F_TIER; // Default to F Tier color if unknown
    };
  }

  /**
   * Gets the formatted text component for a grade tier.
   * S-Tier (0) and A-Tier (1) are bold.
   */
  private Component getGradeText(int gradeInt) {
    String grade = gradeIntToString(gradeInt);
    String text = grade + " Tier";
    int color = getGradeColor(gradeInt);
    boolean isBold = gradeInt == 0 || gradeInt == 1; // S or A tier

    Style style = Style.EMPTY
        .withColor(TextColor.fromRgb(color & 0x00FFFFFF)) // Remove alpha channel for TextColor
        .withBold(isBold);

    return Component.literal(text).withStyle(style);
  }

  /**
   * Creates a styled Component for a stat display based on its grade integer.
   * The color matches the tier, and S/A tiers (0/1) are bold.
   */
  private Component getStyledStatText(String displayText, int gradeInt) {
    int color = getGradeColor(gradeInt);
    boolean isBold = gradeInt == 0 || gradeInt == 1; // S or A tier

    Style style = Style.EMPTY
        .withColor(TextColor.fromRgb(color & 0x00FFFFFF)) // Remove alpha channel for TextColor
        .withBold(isBold);

    return Component.literal(displayText).withStyle(style);
  }

  /**
   * Calculates the maximum jump height in blocks from a horse's jump strength
   * attribute.
   *
   * The calculation is based on:
   * 1. Converting jump strength attribute to jump velocity using a quadratic
   * formula
   * derived from empirical measurements (0.4→1.09375, 0.7→3.09375, 1.0→5.90625
   * blocks)
   * 2. Using physics to calculate maximum height: h = v² / (2g)
   * where g = 0.08 blocks/tick² (Minecraft's gravity constant)
   *
   * @param jumpStrength The jump strength attribute value (typically 0.4 to 1.0)
   * @return The maximum jump height in blocks
   */
  private double calculateJumpHeight(double jumpStrength) {
    // Calculate jump velocity from jump strength attribute
    // Quadratic fit: v = a*jump² + b*jump + c
    // Coefficients: a ≈ -0.09333, b ≈ 1.05367, c ≈ 0.01177
    double jumpVelocity = -0.09333 * jumpStrength * jumpStrength + 1.05367 * jumpStrength + 0.01177;
    double GRAVITY = 0.08;

    // Calculate maximum jump height using physics: h = v² / (2g)
    // Where g = 0.08 blocks/tick²
    return (jumpVelocity * jumpVelocity) / (2.0 * GRAVITY);
  }

  private double convertSpeed(double speed) {
    return speed * 43.171815466666658 - 0.000000339999999;
  }

  @Inject(method = "render", at = @At("TAIL"))
  private void renderHorseStats(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
    // Access the screen instance and get the menu from the parent class
    HorseInventoryScreen screen = (HorseInventoryScreen) (Object) this;
    HorseInventoryMenu menu = ((AbstractContainerScreen<HorseInventoryMenu>) screen).getMenu();

    if (menu == null) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: menu is null");
      return;
    }

    // Access the horse entity through reflection
    AbstractHorse horse = getHorseFromMenu(menu);

    if (horse == null) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: horse is null");
      return;
    }

    if (!horse.isAlive()) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: horse is not alive");
      return;
    }

    // Get base stats
    double health = HorseStatsUtil.getBaseHealth(horse);
    double jump = HorseStatsUtil.getBaseJumpStrength(horse);
    double speed = HorseStatsUtil.getBaseSpeed(horse);

    // Render header grade badge if enabled
    if (HorseGraderConfig.isEnableHeaderGrade()) {
      renderHeaderGrade(guiGraphics, screen, health, jump, speed);
    }

    // Check if GUI stats are enabled
    if (!HorseGraderConfig.isEnableGui()) {
      return;
    }

    // Calculate normalized values and grades for each stat (for color coding)
    // Health is rounded by Minecraft, so we round it before normalization
    double normalizedHealth = normalize(health, HEALTH_MIN, HEALTH_MAX, true);
    double normalizedJump = normalize(jump, JUMP_MIN, JUMP_MAX);
    double normalizedSpeed = normalize(speed, SPEED_MIN, SPEED_MAX);
    int healthGradeInt = gradeNormalizedHealthToInt(normalizedHealth);
    int jumpGradeInt = gradeNormalizedToInt(normalizedJump);
    int speedGradeInt = gradeNormalizedToInt(normalizedSpeed);

    // Define icon strings
    String healthIcon = "❤ : ";
    String jumpIcon = "↑ : ";
    String speedIcon = "» : ";

    // Build value strings based on stats mode
    String healthValue = String.format("%.2f", health);
    String jumpValue = String.format("%.4f", jump);
    String speedValue = String.format("%.4f", speed);

    String statsMode = HorseGraderConfig.getStatsMode();
    if (statsMode.equals("internal")) {
      // This is the default mode. Do nothing.
    } else if (statsMode.equals("literal")) {
      double jumpConverted = calculateJumpHeight(jump);
      double speedConverted = convertSpeed(speed);
      healthValue = String.format("%.0f", health);
      jumpValue = String.format("%.3f m", jumpConverted);
      speedValue = String.format("%.3f m/s", speedConverted);
    } else if (statsMode.equals("score")) {
      double normalizedHealthScore = normalizedHealth * 100;
      double normalizedJumpScore = normalizedJump * 100;
      double normalizedSpeedScore = normalizedSpeed * 100;
      healthValue = String.format("%.2f", normalizedHealthScore);
      jumpValue = String.format("%.2f", normalizedJumpScore);
      speedValue = String.format("%.2f", normalizedSpeedScore);
    } else if (statsMode.equals("grade")) {
      healthValue = gradeIntToString(healthGradeInt);
      jumpValue = gradeIntToString(jumpGradeInt);
      speedValue = gradeIntToString(speedGradeInt);
    }

    // Create styled Components for icons (black, not bold)
    Component healthIconComponent = Component.literal(healthIcon)
        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x000000)));
    Component jumpIconComponent = Component.literal(jumpIcon)
        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x000000)));
    Component speedIconComponent = Component.literal(speedIcon)
        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x000000)));

    // Create styled Components for values (colored based on grade, bold if S/A)
    Component healthValueComponent = getStyledStatText(healthValue, healthGradeInt);
    Component jumpValueComponent = getStyledStatText(jumpValue, jumpGradeInt);
    Component speedValueComponent = getStyledStatText(speedValue, speedGradeInt);

    // Access leftPos and topPos from the parent class AbstractContainerScreen via
    // reflection
    AbstractContainerScreen<HorseInventoryMenu> containerScreen = (AbstractContainerScreen<HorseInventoryMenu>) screen;
    int leftPos = getIntField(containerScreen, "leftPos", 0);
    int topPos = getIntField(containerScreen, "topPos", 0);

    int x = leftPos + 82;
    int y = topPos + 20;

    // Get font renderer
    var font = Minecraft.getInstance().font;

    // Draw background for better readability (semi-transparent black)
    // guiGraphics.fill(x - 2, y - 2, x + statsBoxWidth, y + statsBoxHeight,
    // 0x80000000);

    // Calculate the maximum icon width to align values vertically
    int maxIconWidth = Math.max(
        Math.max(font.width(healthIconComponent), font.width(jumpIconComponent)),
        font.width(speedIconComponent));
    int valueStartX = x + maxIconWidth;

    // Draw icons (black, not bold) and values (colored, bold if S/A) separately
    // Health
    guiGraphics.drawString(font, healthIconComponent, x, y + 0, 0xFFFFFFFF, false);
    guiGraphics.drawString(font, healthValueComponent, valueStartX, y + 0, 0xFFFFFFFF, false);

    // Jump
    guiGraphics.drawString(font, jumpIconComponent, x, y + 12, 0xFFFFFFFF, false);
    guiGraphics.drawString(font, jumpValueComponent, valueStartX, y + 12, 0xFFFFFFFF, false);

    // Speed
    guiGraphics.drawString(font, speedIconComponent, x, y + 24, 0xFFFFFFFF, false);
    guiGraphics.drawString(font, speedValueComponent, valueStartX, y + 24, 0xFFFFFFFF, false);
  }

  // Helper method to get int field value from parent class via reflection
  private int getIntField(Object obj, String fieldName, int defaultValue) {
    try {
      // Try to get the field from the object's class hierarchy
      Class<?> clazz = obj.getClass();
      while (clazz != null) {
        try {
          var field = clazz.getDeclaredField(fieldName);
          field.setAccessible(true);
          return field.getInt(obj);
        } catch (NoSuchFieldException e) {
          clazz = clazz.getSuperclass();
        }
      }
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Field {} not found in class hierarchy", fieldName);
      return defaultValue;
    } catch (Exception e) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Could not access field {}: {}", fieldName, e.getMessage());
      return defaultValue;
    }
  }

  // Helper method to access horse using reflection
  private AbstractHorse getHorseFromMenu(HorseInventoryMenu menu) {
    // Try getHorse method first (most common in newer versions)
    try {
      var method = menu.getClass().getMethod("getHorse");
      AbstractHorse horse = (AbstractHorse) method.invoke(menu);
      if (horse != null) {
        HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Found horse via getHorse()");
        return horse;
      }
    } catch (Exception e) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: getHorse() failed: {}", e.getMessage());
    }

    // Try getEntity method
    try {
      var method = menu.getClass().getMethod("getEntity");
      AbstractHorse horse = (AbstractHorse) method.invoke(menu);
      if (horse != null) {
        HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Found horse via getEntity()");
        return horse;
      }
    } catch (Exception e) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: getEntity() failed: {}", e.getMessage());
    }

    // Try accessing horse field directly
    try {
      var field = menu.getClass().getDeclaredField("horse");
      field.setAccessible(true);
      AbstractHorse horse = (AbstractHorse) field.get(menu);
      if (horse != null) {
        HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Found horse via field access");
        return horse;
      }
    } catch (Exception e) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Field access failed: {}", e.getMessage());
    }

    // Try all declared fields
    try {
      for (var field : menu.getClass().getDeclaredFields()) {
        if (AbstractHorse.class.isAssignableFrom(field.getType())) {
          field.setAccessible(true);
          Object value = field.get(menu);
          if (value instanceof AbstractHorse horse) {
            HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Found horse via field: {}", field.getName());
            return horse;
          }
        }
      }
    } catch (Exception e) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Field search failed: {}", e.getMessage());
    }

    HorseGrader.LOGGER.warn("HorseInventoryScreenMixin: Could not find horse entity");
    return null;
  }

  /**
   * Renders the grade text in the horse GUI header.
   * Positioned in the top-right area of the header, next to the title.
   * S-Tier and A-Tier are rendered in bold.
   */
  private void renderHeaderGrade(GuiGraphics guiGraphics, HorseInventoryScreen screen, double health, double jump,
      double speed) {
    // Calculate overall grade as integer
    int gradeInt = calculateOverallGradeInt(health, jump, speed);

    // Get screen position
    AbstractContainerScreen<HorseInventoryMenu> containerScreen = (AbstractContainerScreen<HorseInventoryMenu>) screen;
    int leftPos = getIntField(containerScreen, "leftPos", 0);
    int topPos = getIntField(containerScreen, "topPos", 0);

    // Get font renderer
    var font = Minecraft.getInstance().font;

    // Get the formatted grade text component
    Component gradeText = getGradeText(gradeInt);

    // Calculate text width to position it on the right side
    int textWidth = font.width(gradeText);
    int gradeX = leftPos + 176 - textWidth - 4; // Right side with 4px margin
    int gradeY = topPos + 6; // Align with title

    // Draw the grade text
    guiGraphics.drawString(
        font,
        gradeText,
        gradeX,
        gradeY,
        0xFFFFFFFF, // Color is handled by the Component's style
        false); // No shadow
  }
}
