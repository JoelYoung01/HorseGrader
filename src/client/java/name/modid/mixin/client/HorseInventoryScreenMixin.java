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

  /**
   * Normalizes a value to a 0-1 range based on min/max values.
   * Matches the TypeScript implementation: clamp before normalization.
   */
  private double normalize(double value, double min, double max) {
    if (max <= min)
      return 0.0;
    if (value < min)
      return 0.0;
    if (value > max)
      return 1.0;
    return (value - min) / (max - min);
  }

  private String gradeNormalized(double normalized) {
    if (normalized > 0.98) {
      return "S";
    } else if (normalized > 0.95) {
      return "A";
    } else if (normalized > 0.90) {
      return "B";
    } else if (normalized > 0.80) {
      return "C";
    } else if (normalized > 0.70) {
      return "D";
    } else {
      return "F";
    }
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
    // Check if GUI is enabled
    if (!HorseGraderConfig.isEnableGui()) {
      return;
    }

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

    String healthDisplay = String.format("Health: %.2f", health);
    String jumpDisplay = String.format("Jump: %.4f", jump);
    String speedDisplay = String.format("Speed: %.4f", speed);

    String statsMode = HorseGraderConfig.getStatsMode();
    if (statsMode.equals("internal")) {
      // This is the default mode. Do nothing.
    } else if (statsMode.equals("literal")) {
      double jumpConverted = calculateJumpHeight(jump);
      double speedConverted = convertSpeed(speed);
      healthDisplay = String.format("Health: %.2f ❤️", health);
      jumpDisplay = String.format("Jump: %.3f m", jumpConverted);
      speedDisplay = String.format("Speed: %.3f m/s", speedConverted);
    } else if (statsMode.equals("score")) {
      double normalizedHealth = normalize(health, HEALTH_MIN, HEALTH_MAX) * 100;
      double normalizedJump = normalize(jump, JUMP_MIN, JUMP_MAX) * 100;
      double normalizedSpeed = normalize(speed, SPEED_MIN, SPEED_MAX) * 100;
      healthDisplay = String.format("Health: %.2f", normalizedHealth);
      jumpDisplay = String.format("Jump: %.2f", normalizedJump);
      speedDisplay = String.format("Speed: %.2f", normalizedSpeed);
    } else if (statsMode.equals("grade")) {
      double normalizedHealth = normalize(health, HEALTH_MIN, HEALTH_MAX);
      double normalizedJump = normalize(jump, JUMP_MIN, JUMP_MAX);
      double normalizedSpeed = normalize(speed, SPEED_MIN, SPEED_MAX);
      String gradedHealth = gradeNormalized(normalizedHealth);
      String gradedJump = gradeNormalized(normalizedJump);
      String gradedSpeed = gradeNormalized(normalizedSpeed);
      healthDisplay = String.format("Health: %s", gradedHealth);
      jumpDisplay = String.format("Jump: %s", gradedJump);
      speedDisplay = String.format("Speed: %s", gradedSpeed);
    }

    // Access leftPos and topPos from the parent class AbstractContainerScreen via
    // reflection
    AbstractContainerScreen<HorseInventoryMenu> containerScreen = (AbstractContainerScreen<HorseInventoryMenu>) screen;
    int leftPos = getIntField(containerScreen, "leftPos", 0);
    int topPos = getIntField(containerScreen, "topPos", 0);

    int statsBoxWidth = 86;
    int statsBoxHeight = 50;
    int x = leftPos + 82;
    int y = topPos + 20;

    // Get font renderer
    var font = Minecraft.getInstance().font;

    // Draw background for better readability (semi-transparent black)
    guiGraphics.fill(x - 2, y - 2, x + statsBoxWidth, y + statsBoxHeight, 0x80000000);

    // Draw stats text using GuiGraphics.drawString
    // IMPORTANT: Minecraft 1.21.6+ requires ARGB format (0xAARRGGBB) instead of RGB
    // RGB values will render transparent! Alpha channel must be FF for opaque text
    guiGraphics.drawString(
        font,
        Component.literal(healthDisplay),
        x,
        y + 0,
        0xFFFFFFFF, // White (ARGB)
        false);

    guiGraphics.drawString(
        font,
        Component.literal(jumpDisplay),
        x,
        y + 12,
        0xFFFFFFFF, // White (ARGB)
        false);

    guiGraphics.drawString(
        font,
        Component.literal(speedDisplay),
        x,
        y + 24,
        0xFFFFFFFF, // White (ARGB)
        false);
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
}
