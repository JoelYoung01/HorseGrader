package name.modid.util;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.HorseEntity;

public class HorseStatsUtil {
	/**
	 * Gets the base health value of a horse
	 */
	public static double getBaseHealth(HorseEntity horse) {
		EntityAttributeInstance attribute = horse.getAttributeInstance(EntityAttributes.MAX_HEALTH);
		if (attribute != null) {
			return attribute.getBaseValue();
		}
		return 0.0;
	}

	/**
	 * Gets the base jump strength value of a horse
	 */
	public static double getBaseJumpStrength(HorseEntity horse) {
		EntityAttributeInstance attribute = horse.getAttributeInstance(EntityAttributes.HORSE_JUMP_STRENGTH);
		if (attribute != null) {
			return attribute.getBaseValue();
		}
		return 0.0;
	}

	/**
	 * Gets the base movement speed value of a horse
	 */
	public static double getBaseSpeed(HorseEntity horse) {
		EntityAttributeInstance attribute = horse.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
		if (attribute != null) {
			return attribute.getBaseValue();
		}
		return 0.0;
	}
}

