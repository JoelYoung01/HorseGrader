package name.modid;

import name.modid.config.HorseGraderConfig;
import net.fabricmc.api.ClientModInitializer;

public class HorseGraderClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as
		// rendering.
		HorseGraderConfig.load();
		HorseGrader.LOGGER.info("Horse Grader client initialized!");
	}
}