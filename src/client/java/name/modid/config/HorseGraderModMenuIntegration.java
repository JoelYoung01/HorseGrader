package name.modid.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;

@Environment(EnvType.CLIENT)
public class HorseGraderModMenuIntegration implements ModMenuApi {
  @Override
  public ConfigScreenFactory<?> getModConfigScreenFactory() {
    return parent -> {
      ConfigBuilder builder = ConfigBuilder.create()
          .setParentScreen(parent)
          .setTitle(Component.translatable("title.horse-grader.config"));

      ConfigCategory general = builder.getOrCreateCategory(Component.translatable("category.horse-grader.general"));
      ConfigEntryBuilder entryBuilder = builder.entryBuilder();

      general.addEntry(entryBuilder
          .startBooleanToggle(Component.translatable("option.horse-grader.enableGui"), HorseGraderConfig.isEnableGui())
          .setDefaultValue(true)
          .setTooltip(Component.translatable("tooltip.horse-grader.enableGui"))
          .setSaveConsumer(HorseGraderConfig::setEnableGui)
          .build());

      general.addEntry(entryBuilder
          .startBooleanToggle(Component.translatable("option.horse-grader.enableHeaderGrade"),
              HorseGraderConfig.isEnableHeaderGrade())
          .setDefaultValue(true)
          .setTooltip(Component.translatable("tooltip.horse-grader.enableHeaderGrade"))
          .setSaveConsumer(HorseGraderConfig::setEnableHeaderGrade)
          .build());

      List<String> statsModeOptions = Arrays.asList("internal", "literal", "score", "grade");
      general.addEntry(entryBuilder
          .startStringDropdownMenu(Component.translatable("option.horse-grader.statsMode"),
              HorseGraderConfig.getStatsMode())
          .setDefaultValue("internal")
          .setSelections(statsModeOptions)
          .setTooltip(Component.translatable("tooltip.horse-grader.statsMode"))
          .setSaveConsumer(HorseGraderConfig::setStatsMode)
          .build());

      builder.setSavingRunnable(HorseGraderConfig::save);

      return builder.build();
    };
  }
}
