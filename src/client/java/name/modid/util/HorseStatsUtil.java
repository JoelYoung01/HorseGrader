package name.modid.util;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

public class HorseStatsUtil {
  /**
   * Gets the base health value of a horse
   */
  public static double getBaseHealth(AbstractHorse horse) {
    AttributeInstance attribute = horse.getAttribute(Attributes.MAX_HEALTH);
    if (attribute != null) {
      return attribute.getBaseValue();
    }
    return 0.0;
  }

  /**
   * Gets the base jump strength value of a horse
   */
  public static double getBaseJumpStrength(AbstractHorse horse) {
    AttributeInstance attribute = horse.getAttribute(Attributes.JUMP_STRENGTH);
    if (attribute != null) {
      return attribute.getBaseValue();
    }
    return 0.0;
  }

  /**
   * Gets the base movement speed value of a horse
   */
  public static double getBaseSpeed(AbstractHorse horse) {
    AttributeInstance attribute = horse.getAttribute(Attributes.MOVEMENT_SPEED);
    if (attribute != null) {
      return attribute.getBaseValue();
    }
    return 0.0;
  }
}
