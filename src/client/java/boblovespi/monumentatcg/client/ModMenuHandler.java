package boblovespi.monumentatcg.client;

import boblovespi.monumentatcg.client.config.Config;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import net.minecraft.network.chat.Component;

public class ModMenuHandler implements ModMenuApi
{
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory()
	{
		Config.HANDLER.load();
		var inst = Config.HANDLER.instance();
		var defaults = Config.HANDLER.defaults();
		// @formatter:off
		return p -> YetAnotherConfigLib
							.createBuilder()
							.title(Component.literal("Monument TCG Overlay Config"))
							.category(
							ConfigCategory
									.createBuilder()
									.name(Component.translatable("monumentatcg.config.name"))
									.option(Option
													.<Integer>createBuilder().name(Component.translatable("monumentatcg.config.width.name"))
													.description(OptionDescription.of(Component.translatable("monumentatcg.config.width.tooltip")))
													.binding(defaults.width, () -> inst.width, w -> inst.width = w)
													.controller(o -> IntegerFieldControllerBuilder.create(o).min(10).max(10000))
													.build()
										   )
									.option(Option
													.<Integer>createBuilder().name(Component.translatable("monumentatcg.config.max_lines.name"))
													.description(OptionDescription.of(Component.translatable("monumentatcg.config.max_lines.tooltip")))
													.binding(defaults.maxLines, () -> inst.maxLines, w -> inst.maxLines = w)
													.controller(o -> IntegerFieldControllerBuilder.create(o).min(1).max(1000))
													.build()
										   )
									.build()
									 )
							.save(() -> Config.HANDLER.save())
							.build().generateScreen(p);
		// @formatter:on
	}
}
