package name.modid.mixin.client;

import name.modid.HorseGrader;
import name.modid.config.HorseGraderConfig;
import name.modid.mixin.AbstractContainerScreenAccessor;
import name.modid.mixin.AbstractMountInventoryScreenAccessor;
import name.modid.util.HorseStatsUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.HorseInventoryScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.inventory.HorseInventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(AbstractContainerScreen.class)
public class HorseInventoryScreenMixin {
  private static final double HEALTH_MIN = 15.0;
  private static final double HEALTH_MAX = 30.0;
  private static final double JUMP_MIN = 0.4;
  private static final double JUMP_MAX = 1.0;
  private static final double SPEED_MIN = 0.1125;
  private static final double SPEED_MAX = 0.3375;

  /** Even visual fifths for F → C → B → A → S meter fill. */
  private static final int TIER_BAND_COUNT = 5;

  /**
   * Population-based cutoffs for jump/speed. These are normalized range
   * fractions chosen from the wild spawn distribution, not evenly spaced
   * slices of the min–max range. B/C/F are tertiles of the population below A.
   * See docs/GRADING.md.
   */
  private record TierCutoffs(double s, double a, double b, double c) {
  }

  /** S > 5.80 blocks; A > 5.00 blocks. */
  private static final TierCutoffs JUMP_CUTOFFS =
      new TierCutoffs(0.983136, 0.852082, 0.571203, 0.421860);

  /** S > 14.47 m/s; A > 14.00 m/s. */
  private static final TierCutoffs SPEED_CUTOFFS =
      new TierCutoffs(0.99, 0.941270, 0.575527, 0.424038);

  /** Health is discrete, so these stay in HP rather than normalized fractions. */
  private static final double HEALTH_S_MIN = 29.5; // 30 HP
  private static final double HEALTH_A_MIN = 27.5; // 28–29 HP
  private static final double HEALTH_B_MIN = 23.5; // 24–27 HP
  private static final double HEALTH_C_MIN = 20.5; // 21–23 HP

  private static final int COLOR_S_TIER = 0xFF9D4EDD;
  private static final int COLOR_A_TIER = 0xFFDAA520;
  private static final int COLOR_B_TIER = 0xFF708090;
  private static final int COLOR_C_TIER = 0xFFB87333;
  private static final int COLOR_F_TIER = 0xFFFF0000;

  private static final int COLOR_LABEL = 0xFF404040;
  private static final int COLOR_LABEL_HOVER = 0xFF202020;
  private static final int COLOR_BAR_BG = 0xFF8B8B8B;
  private static final int COLOR_BAR_BORDER = 0xFF373737;
  /** Soft dark wash; reads on the light inventory bevel without looking like a card. */
  private static final int COLOR_ROW_HOVER = 0x33000000;
  /** Focused bar outline: soft gold, readable on the dark wash + inventory gray. */
  private static final int COLOR_BAR_BORDER_FOCUS = 0xFFD4B45C;

  /** Matches the empty chest-slot bevel (vanilla: x+79, ~90 wide). */
  private static final int PANEL_X_OFFSET = 79;
  private static final int PANEL_Y_OFFSET = 18;
  private static final int PANEL_WIDTH = 90;
  /** Inset from the bevel's inner edges. */
  private static final int PANEL_PAD = 2;
  /**
   * Vertical rhythm (MC font is 8px tall):
   * label → 1px → bar → 3px → next label.
   * BAR_Y_OFFSET = 8 + 1; ROW_HEIGHT = BAR_Y_OFFSET + BAR_HEIGHT + 3.
   */
  private static final int ROW_HEIGHT = 17;
  private static final int BAR_HEIGHT = 5;
  private static final int BAR_Y_OFFSET = 9;
  private static final int HEADER_MARGIN = 8;

  private static final int HEART_SIZE = 9;
  private static final int BLOCK_SIZE = 7;
  private static final int ICON_GAP = 2;

  /** Mount/vehicle heart (gold): container border + half fill, same as HUD. */
  private static final Identifier HEART_VEHICLE_CONTAINER = Identifier.withDefaultNamespace("hud/heart/vehicle_container");
  private static final Identifier HEART_VEHICLE_HALF = Identifier.withDefaultNamespace("hud/heart/vehicle_half");

  private enum StatKind {
    HEALTH, JUMP, SPEED
  }

  private double normalize(double value, double min, double max) {
    return normalize(value, min, max, false);
  }

  private double normalize(double value, double min, double max, boolean roundValue) {
    if (max <= min)
      return 0.0;

    double processedValue = roundValue ? Math.round(value) : value;

    if (processedValue < min)
      return 0.0;
    if (processedValue > max)
      return 1.0;
    return (processedValue - min) / (max - min);
  }

  private TierCutoffs cutoffsFor(StatKind stat) {
    return stat == StatKind.JUMP ? JUMP_CUTOFFS : SPEED_CUTOFFS;
  }

  private int gradeNormalizedToInt(double normalized, StatKind stat) {
    TierCutoffs cutoffs = cutoffsFor(stat);
    if (normalized > cutoffs.s()) {
      return 0; // S
    } else if (normalized > cutoffs.a()) {
      return 1; // A
    } else if (normalized > cutoffs.b()) {
      return 2; // B
    } else if (normalized > cutoffs.c()) {
      return 3; // C
    } else {
      return 4; // F
    }
  }

  private int gradeHealthToInt(double health) {
    if (health > HEALTH_S_MIN) {
      return 0; // S
    } else if (health > HEALTH_A_MIN) {
      return 1; // A
    } else if (health > HEALTH_B_MIN) {
      return 2; // B
    } else if (health > HEALTH_C_MIN) {
      return 3; // C
    } else {
      return 4; // F
    }
  }

  /**
   * Maps a value onto evenly spaced tier bands so bar fill aligns with letter
   * grades (same tier ≈ same fill across stats). Progress within a band is
   * linear between that band's value bounds.
   *
   * @param bandIndex 0 = F … 4 = S
   */
  private double tierFill(int bandIndex, double value, double bandLow, double bandHigh) {
    double t = bandHigh > bandLow ? (value - bandLow) / (bandHigh - bandLow) : 1.0;
    t = Math.max(0.0, Math.min(1.0, t));
    return (bandIndex + t) / TIER_BAND_COUNT;
  }

  /** Meter fill for jump/speed using the same cutoffs as {@link #gradeNormalizedToInt}. */
  private double tierFillFromNormalized(double normalized, StatKind stat) {
    double n = Math.max(0.0, Math.min(1.0, normalized));
    TierCutoffs cutoffs = cutoffsFor(stat);
    if (n > cutoffs.s()) {
      return tierFill(4, n, cutoffs.s(), 1.0);
    } else if (n > cutoffs.a()) {
      return tierFill(3, n, cutoffs.a(), cutoffs.s());
    } else if (n > cutoffs.b()) {
      return tierFill(2, n, cutoffs.b(), cutoffs.a());
    } else if (n > cutoffs.c()) {
      return tierFill(1, n, cutoffs.c(), cutoffs.b());
    }
    return tierFill(0, n, 0.0, cutoffs.c());
  }

  /** Meter fill for health using the same cutoffs as {@link #gradeHealthToInt}. */
  private double tierFillFromHealth(double health) {
    double h = Math.max(HEALTH_MIN, Math.min(HEALTH_MAX, health));
    if (health > HEALTH_S_MIN) {
      return tierFill(4, h, HEALTH_S_MIN, HEALTH_MAX);
    } else if (health > HEALTH_A_MIN) {
      return tierFill(3, h, HEALTH_A_MIN, HEALTH_S_MIN);
    } else if (health > HEALTH_B_MIN) {
      return tierFill(2, h, HEALTH_B_MIN, HEALTH_A_MIN);
    } else if (health > HEALTH_C_MIN) {
      return tierFill(1, h, HEALTH_C_MIN, HEALTH_B_MIN);
    }
    return tierFill(0, h, HEALTH_MIN, HEALTH_C_MIN);
  }

  private String gradeIntToString(int gradeInt) {
    return switch (gradeInt) {
      case 0 -> "S";
      case 1 -> "A";
      case 2 -> "B";
      case 3 -> "C";
      case 4 -> "F";
      default -> "F";
    };
  }

  private int calculateOverallGradeInt(double health, double jump, double speed) {
    double healthScore = gradeHealthToInt(health);
    double jumpScore = gradeNormalizedToInt(normalize(jump, JUMP_MIN, JUMP_MAX), StatKind.JUMP);
    double speedScore = gradeNormalizedToInt(normalize(speed, SPEED_MIN, SPEED_MAX), StatKind.SPEED);
    return (int) Math.max(Math.max(healthScore, jumpScore), speedScore);
  }

  private int getGradeColor(int gradeInt) {
    return switch (gradeInt) {
      case 0 -> COLOR_S_TIER;
      case 1 -> COLOR_A_TIER;
      case 2 -> COLOR_B_TIER;
      case 3 -> COLOR_C_TIER;
      case 4 -> COLOR_F_TIER;
      default -> COLOR_F_TIER;
    };
  }

  private Component styledText(String text, int argb, boolean bold) {
    Style style = Style.EMPTY
        .withColor(TextColor.fromRgb(argb & 0x00FFFFFF))
        .withBold(bold);
    return Component.literal(text).withStyle(style);
  }

  private Component getGradeTierText(int gradeInt) {
    return styledText(gradeIntToString(gradeInt) + " Tier", getGradeColor(gradeInt), gradeInt <= 1);
  }

  private Component getStyledStatText(String displayText, int gradeInt) {
    return styledText(displayText, getGradeColor(gradeInt), gradeInt <= 1);
  }

  private double calculateJumpHeight(double jumpStrength) {
    double jumpVelocity = -0.09333 * jumpStrength * jumpStrength + 1.05367 * jumpStrength + 0.01177;
    double GRAVITY = 0.08;
    return (jumpVelocity * jumpVelocity) / (2.0 * GRAVITY);
  }

  private double convertSpeed(double speed) {
    return speed * 43.171815466666658 - 0.000000339999999;
  }

  private String formatHearts(double health) {
    double hearts = health / 2.0;
    if (Math.abs(hearts - Math.rint(hearts)) < 0.001) {
      return String.format("%.0f", hearts);
    }
    return String.format("%.1f", hearts);
  }

  @Inject(method = "extractRenderState", at = @At("TAIL"))
  private void renderHorseStats(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
    int mouseX = guiGraphics.mouseX();
    int mouseY = guiGraphics.mouseY();

    if (!((Object) this instanceof HorseInventoryScreen)) {
      return;
    }

    HorseInventoryScreen screen = (HorseInventoryScreen) (Object) this;
    HorseInventoryMenu menu = ((AbstractContainerScreen<HorseInventoryMenu>) screen).getMenu();

    if (menu == null) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: menu is null");
      return;
    }

    AbstractHorse horse = getHorseFromScreen(screen);

    if (horse == null) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: horse is null");
      return;
    }

    if (!horse.isAlive()) {
      HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: horse is not alive");
      return;
    }

    double health = HorseStatsUtil.getBaseHealth(horse);
    double jump = HorseStatsUtil.getBaseJumpStrength(horse);
    double speed = HorseStatsUtil.getBaseSpeed(horse);

    if (HorseGraderConfig.isEnableHeaderGrade()) {
      renderHeaderGrade(guiGraphics, screen, health, jump, speed);
    }

    if (!HorseGraderConfig.isEnableGui()) {
      return;
    }

    double normalizedHealth = normalize(health, HEALTH_MIN, HEALTH_MAX, true);
    double normalizedJump = normalize(jump, JUMP_MIN, JUMP_MAX);
    double normalizedSpeed = normalize(speed, SPEED_MIN, SPEED_MAX);
    int healthGradeInt = gradeHealthToInt(health);
    int jumpGradeInt = gradeNormalizedToInt(normalizedJump, StatKind.JUMP);
    int speedGradeInt = gradeNormalizedToInt(normalizedSpeed, StatKind.SPEED);
    int overallGradeInt = calculateOverallGradeInt(health, jump, speed);

    // Bars follow tier bands; score mode / tooltips keep linear range fraction.
    double healthBarFill = tierFillFromHealth(health);
    double jumpBarFill = tierFillFromNormalized(normalizedJump, StatKind.JUMP);
    double speedBarFill = tierFillFromNormalized(normalizedSpeed, StatKind.SPEED);

    String healthValue = formatStatValue(StatKind.HEALTH, health, jump, speed, normalizedHealth, healthGradeInt);
    String jumpValue = formatStatValue(StatKind.JUMP, health, jump, speed, normalizedJump, jumpGradeInt);
    String speedValue = formatStatValue(StatKind.SPEED, health, jump, speed, normalizedSpeed, speedGradeInt);

    AbstractContainerScreen<HorseInventoryMenu> containerScreen = (AbstractContainerScreen<HorseInventoryMenu>) screen;
    AbstractContainerScreenAccessor screenAccessor = (AbstractContainerScreenAccessor) containerScreen;
    int leftPos = screenAccessor.getLeftPos();
    int topPos = screenAccessor.getTopPos();

    int panelX = leftPos + PANEL_X_OFFSET;
    // +PANEL_PAD keeps the first label off the top edge of the empty region
    int panelY = topPos + PANEL_Y_OFFSET + PANEL_PAD;
    Font font = Minecraft.getInstance().font;

    renderMeterRow(guiGraphics, font, panelX, panelY, StatKind.HEALTH, "Health", healthValue, health, jump, speed,
        healthBarFill, normalizedHealth, healthGradeInt, overallGradeInt, mouseX, mouseY);
    renderMeterRow(guiGraphics, font, panelX, panelY + ROW_HEIGHT, StatKind.JUMP, "Jump", jumpValue, health, jump,
        speed, jumpBarFill, normalizedJump, jumpGradeInt, overallGradeInt, mouseX, mouseY);
    renderMeterRow(guiGraphics, font, panelX, panelY + ROW_HEIGHT * 2, StatKind.SPEED, "Speed", speedValue, health,
        jump, speed, speedBarFill, normalizedSpeed, speedGradeInt, overallGradeInt, mouseX, mouseY);
  }

  private String formatStatValue(StatKind kind, double health, double jump, double speed, double normalized,
      int gradeInt) {
    String statsMode = HorseGraderConfig.getStatsMode();
    return switch (statsMode) {
      case "literal" -> switch (kind) {
        case HEALTH -> formatHearts(health);
        case JUMP -> String.format("%.1f", calculateJumpHeight(jump));
        case SPEED -> String.format("%.1f m/s", convertSpeed(speed));
      };
      case "score" -> String.format("%.0f", normalized * 100);
      case "grade" -> gradeIntToString(gradeInt);
      default -> switch (kind) {
        case HEALTH -> String.format("%.1f", health);
        case JUMP -> String.format("%.3f", jump);
        case SPEED -> String.format("%.3f", speed);
      };
    };
  }

  private boolean useUnitIcons() {
    return HorseGraderConfig.getStatsMode().equals("literal");
  }

  private int valueIconWidth(StatKind kind) {
    if (!useUnitIcons()) {
      return 0;
    }
    return switch (kind) {
      case HEALTH -> ICON_GAP + HEART_SIZE;
      case JUMP -> ICON_GAP + BLOCK_SIZE;
      case SPEED -> 0;
    };
  }

  private void renderMeterRow(GuiGraphicsExtractor guiGraphics, Font font, int x, int y, StatKind kind, String label,
      String value, double health, double jump, double speed, double barFill, double rangeFraction, int gradeInt,
      int overallGradeInt, int mouseX, int mouseY) {
    int contentX = x + PANEL_PAD;
    int contentWidth = PANEL_WIDTH - PANEL_PAD * 2;
    boolean hovered = mouseX >= x && mouseX < x + PANEL_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT;

    if (hovered) {
      // +2px up, -1px bottom, inset 1px on each side vs the full panel width
      guiGraphics.fill(x + 1, y - 2, x + PANEL_WIDTH - 1, y + ROW_HEIGHT - 1, COLOR_ROW_HOVER);
    }

    Component labelComponent = styledText(label, hovered ? COLOR_LABEL_HOVER : COLOR_LABEL, false);
    Component valueComponent = getStyledStatText(value, gradeInt);

    guiGraphics.text(font, labelComponent, contentX, y, 0xFFFFFFFF, false);

    int iconW = valueIconWidth(kind);
    int valueTextWidth = font.width(valueComponent);
    int totalValueWidth = valueTextWidth + iconW;
    int valueX = contentX + contentWidth - totalValueWidth;
    guiGraphics.text(font, valueComponent, valueX, y, 0xFFFFFFFF, false);

    if (iconW > 0) {
      int iconX = valueX + valueTextWidth + ICON_GAP;
      if (kind == StatKind.HEALTH) {
        renderHeartIcon(guiGraphics, iconX, y - 1);
      } else if (kind == StatKind.JUMP) {
        renderBlockIcon(guiGraphics, iconX, y + 1);
      }
    }

    // label (8px) + 1px → bar; bar + 3px → next label
    int barY = y + BAR_Y_OFFSET;
    int barRight = contentX + contentWidth;
    int barBottom = barY + BAR_HEIGHT;

    guiGraphics.fill(contentX, barY, barRight, barBottom, COLOR_BAR_BG);

    int filledWidth = (int) Math.round(contentWidth * Math.max(0.0, Math.min(1.0, barFill)));
    if (filledWidth > 0) {
      guiGraphics.fill(contentX, barY, contentX + filledWidth, barBottom, getGradeColor(gradeInt));
    }

    int borderColor = hovered ? COLOR_BAR_BORDER_FOCUS : COLOR_BAR_BORDER;
    guiGraphics.outline(contentX, barY, contentWidth, BAR_HEIGHT, borderColor);

    if (hovered) {
      guiGraphics.setTooltipForNextFrame(
          font,
          buildStatTooltip(kind, health, jump, speed, rangeFraction, gradeInt, overallGradeInt),
          Optional.empty(),
          mouseX,
          mouseY);
    }
  }

  private void renderHeartIcon(GuiGraphicsExtractor guiGraphics, int x, int y) {
    guiGraphics.blitSprite(GuiPipeline.TEXTURED, HEART_VEHICLE_CONTAINER, x, y, HEART_SIZE, HEART_SIZE);
    guiGraphics.blitSprite(GuiPipeline.TEXTURED, HEART_VEHICLE_HALF, x, y, HEART_SIZE, HEART_SIZE);
  }

  /** Tiny beveled "block" unit mark (more reliable than emoji in MC font). */
  private void renderBlockIcon(GuiGraphicsExtractor guiGraphics, int x, int y) {
    int s = BLOCK_SIZE;
    guiGraphics.fill(x, y, x + s, y + s, 0xFF6B6B6B);
    guiGraphics.fill(x, y, x + s - 1, y + 1, 0xFFE0E0E0);
    guiGraphics.fill(x, y, x + 1, y + s - 1, 0xFFE0E0E0);
    guiGraphics.fill(x + s - 1, y + 1, x + s, y + s, 0xFF373737);
    guiGraphics.fill(x + 1, y + s - 1, x + s, y + s, 0xFF373737);
    guiGraphics.fill(x + 2, y + 2, x + s - 2, y + s - 2, 0xFF7CBD6B);
  }

  private List<Component> buildStatTooltip(StatKind kind, double health, double jump, double speed,
      double fillAmount, int gradeInt, int overallGradeInt) {
    List<Component> lines = new ArrayList<>();
    String grade = gradeIntToString(gradeInt);
    int score = (int) Math.round(fillAmount * 100);
    String overall = gradeIntToString(overallGradeInt);

    lines.add(titleLine(kind));
    lines.add(Component.empty());
    lines.add(kv("Grade", grade + " Tier", getGradeColor(gradeInt)));
    lines.add(kv("Score", score + " / 100", 0xFFFFFFFF));
    lines.add(Component.empty());

    switch (kind) {
      case HEALTH -> {
        double hearts = health / 2.0;
        lines.add(kv("Hearts", formatHearts(health) + " (" + String.format("%.0f", health) + " HP)", 0xFFFFFFFF));
        lines.add(kv("Max health", String.format("%.2f", health), 0xFFAAAAAA));
        lines.add(kv("Range", String.format("%.0f – %.0f HP", HEALTH_MIN, HEALTH_MAX), 0xFFAAAAAA));
        lines.add(kv("Of max", String.format("%.1f%%", fillAmount * 100), 0xFFAAAAAA));
        lines.add(Component.empty());
        lines.add(hint("1 heart = 2 HP · wild horses roll 15–30"));
        if (hearts >= 15.0) {
          lines.add(hint("Maximum wild health"));
        }
      }
      case JUMP -> {
        double height = calculateJumpHeight(jump);
        lines.add(kv("Jump height", String.format("%.2f blocks", height), 0xFFFFFFFF));
        lines.add(kv("Jump strength", String.format("%.4f", jump), 0xFFAAAAAA));
        lines.add(kv("Range", String.format("%.2f – %.2f", JUMP_MIN, JUMP_MAX), 0xFFAAAAAA));
        lines.add(kv("Of max", String.format("%.1f%%", fillAmount * 100), 0xFFAAAAAA));
        lines.add(Component.empty());
        lines.add(hint("Height from jump strength + gravity (0.08)"));
        if (normalize(jump, JUMP_MIN, JUMP_MAX) >= 0.99) {
          lines.add(hint("At / near maximum jump"));
        }
      }
      case SPEED -> {
        double ms = convertSpeed(speed);
        lines.add(kv("Speed", String.format("%.2f m/s", ms), 0xFFFFFFFF));
        lines.add(kv("Movement speed", String.format("%.4f", speed), 0xFFAAAAAA));
        lines.add(kv("Range", String.format("%.4f – %.4f", SPEED_MIN, SPEED_MAX), 0xFFAAAAAA));
        lines.add(kv("Of max", String.format("%.1f%%", fillAmount * 100), 0xFFAAAAAA));
        lines.add(Component.empty());
        lines.add(hint("Player walk ≈ 4.3 m/s for comparison"));
        if (normalize(speed, SPEED_MIN, SPEED_MAX) >= 0.99) {
          lines.add(hint("At / near maximum speed"));
        }
      }
    }

    lines.add(Component.empty());
    lines.add(kv("Overall", overall + " Tier", getGradeColor(overallGradeInt)));
    lines.add(hint("Overall uses the worst of Health / Jump / Speed"));

    return lines;
  }

  private MutableComponent titleLine(StatKind kind) {
    String name = switch (kind) {
      case HEALTH -> "Health";
      case JUMP -> "Jump";
      case SPEED -> "Speed";
    };
    return Component.literal(name).withStyle(ChatFormatting.GOLD);
  }

  private Component kv(String key, String value, int valueArgb) {
    return Component.literal(key + ": ")
        .withStyle(ChatFormatting.GRAY)
        .append(Component.literal(value)
            .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(valueArgb & 0x00FFFFFF))));
  }

  private Component hint(String text) {
    return Component.literal(text).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
  }

  private AbstractHorse getHorseFromScreen(HorseInventoryScreen screen) {
    LivingEntity mount = ((AbstractMountInventoryScreenAccessor) screen).getMount();
    if (mount instanceof AbstractHorse horse) {
      return horse;
    }
    HorseGrader.LOGGER.warn("HorseInventoryScreenMixin: Mount is not an AbstractHorse: {}",
        mount == null ? "null" : mount.getClass().getName());
    return null;
  }

  private void renderHeaderGrade(GuiGraphicsExtractor guiGraphics, HorseInventoryScreen screen, double health,
      double jump, double speed) {
    int gradeInt = calculateOverallGradeInt(health, jump, speed);

    AbstractContainerScreen<HorseInventoryMenu> containerScreen = (AbstractContainerScreen<HorseInventoryMenu>) screen;
    AbstractContainerScreenAccessor screenAccessor = (AbstractContainerScreenAccessor) containerScreen;
    int leftPos = screenAccessor.getLeftPos();
    int topPos = screenAccessor.getTopPos();
    int imageWidth = screenAccessor.getImageWidth();

    Font font = Minecraft.getInstance().font;
    Component gradeText = getGradeTierText(gradeInt);

    int textWidth = font.width(gradeText);
    int gradeX = leftPos + imageWidth - textWidth - HEADER_MARGIN;
    int gradeY = topPos + 6;

    guiGraphics.text(font, gradeText, gradeX, gradeY, 0xFFFFFFFF, false);
  }
}
