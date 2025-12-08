package name.modid.mixin.client;

import name.modid.HorseGrader;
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

    HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Rendering stats for horse");

    // Get base stats
    double health = HorseStatsUtil.getBaseHealth(horse);
    double jump = HorseStatsUtil.getBaseJumpStrength(horse);
    double speed = HorseStatsUtil.getBaseSpeed(horse);

    HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Stats - Health={}, Jump={}, Speed={}", health, jump, speed);

    // Access leftPos and topPos from the parent class AbstractContainerScreen via
    // reflection
    AbstractContainerScreen<HorseInventoryMenu> containerScreen = (AbstractContainerScreen<HorseInventoryMenu>) screen;
    int leftPos = getIntField(containerScreen, "leftPos", 0);
    int topPos = getIntField(containerScreen, "topPos", 0);

    HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: leftPos={}, topPos={}", leftPos, topPos);

    // Position for stats display - place it inside the horse GUI
    // Horse inventory GUI is typically 176 pixels wide
    // Position it centered in the empty rectangular area directly below the horse
    // model and above inventory slots
    int statsBoxWidth = 100;
    int statsBoxHeight = 50;
    int x = leftPos + 75;
    int y = topPos + 20;

    HorseGrader.LOGGER.debug("HorseInventoryScreenMixin: Rendering at x={}, y={}", x, y);

    // Get font renderer
    var font = Minecraft.getInstance().font;

    // Draw background for better readability (semi-transparent black)
    guiGraphics.fill(x - 2, y - 2, x + statsBoxWidth, y + statsBoxHeight, 0x80000000);

    // Draw stats text using GuiGraphics.drawString
    // IMPORTANT: Minecraft 1.21.6+ requires ARGB format (0xAARRGGBB) instead of RGB
    // RGB values will render transparent! Alpha channel must be FF for opaque text
    guiGraphics.drawString(
        font,
        Component.literal("Horse Stats:"),
        x,
        y,
        0xFFFFFFFF, // White (ARGB: fully opaque white)
        false);

    guiGraphics.drawString(
        font,
        Component.literal(String.format("Health: %.2f", health)),
        x,
        y + 12,
        0xFFFFFFFF, // White (ARGB)
        false);

    guiGraphics.drawString(
        font,
        Component.literal(String.format("Jump: %.4f", jump)),
        x,
        y + 24,
        0xFFFFFFFF, // White (ARGB)
        false);

    guiGraphics.drawString(
        font,
        Component.literal(String.format("Speed: %.4f", speed)),
        x,
        y + 36,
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
