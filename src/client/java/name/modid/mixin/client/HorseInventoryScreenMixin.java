package name.modid.mixin.client;

import name.modid.util.HorseStatsUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HorseInventoryScreen;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.screen.HorseScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HorseInventoryScreen.class)
public class HorseInventoryScreenMixin {
	@Shadow
	protected HorseScreenHandler handler;

	@Inject(method = "render", at = @At("RETURN"))
	private void renderHorseStats(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (handler == null) {
			return;
		}

		// Access the horse entity through the handler
		HorseEntity horse = handler.getHorse();
		if (horse == null || !horse.isAlive()) {
			return;
		}

		// Get base stats
		double health = HorseStatsUtil.getBaseHealth(horse);
		double jump = HorseStatsUtil.getBaseJumpStrength(horse);
		double speed = HorseStatsUtil.getBaseSpeed(horse);

		// Position for stats display (top-left area of the screen)
		int x = 10;
		int y = 10;

		// Draw background for better readability
		context.fill(x - 2, y - 2, x + 150, y + 50, 0x80000000);

		// Draw stats text
		context.drawTextWithShadow(
			context.getTextRenderer(),
			Text.literal("§6Horse Stats:"),
			x,
			y,
			0xFFFFFF
		);

		context.drawTextWithShadow(
			context.getTextRenderer(),
			Text.literal(String.format("§cHealth: §f%.2f", health)),
			x,
			y + 12,
			0xFFFFFF
		);

		context.drawTextWithShadow(
			context.getTextRenderer(),
			Text.literal(String.format("§aJump: §f%.4f", jump)),
			x,
			y + 24,
			0xFFFFFF
		);

		context.drawTextWithShadow(
			context.getTextRenderer(),
			Text.literal(String.format("§bSpeed: §f%.4f", speed)),
			x,
			y + 36,
			0xFFFFFF
		);
	}
}

