package boblovespi.monumentatcg.client.config;

import boblovespi.monumentatcg.Monumentatcg;
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.fabricmc.loader.api.FabricLoader;

public class Config
{
	public static ConfigClassHandler<Config> HANDLER = ConfigClassHandler.createBuilder(Config.class)
																		 .id(Monumentatcg.id("config"))
																		 .serializer(c -> GsonConfigSerializerBuilder.create(c)
																													 .setPath(FabricLoader.getInstance()
																																		  .getConfigDir()
																																		  .resolve(Monumentatcg.MOD_ID +
																																				   ".json5"))
																													 .setJson5(true)
																													 .build())
																		 .build();

	@SerialEntry
	public int width = 260;
	@SerialEntry
	public int maxLines = 32;
}
