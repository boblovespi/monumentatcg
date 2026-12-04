package boblovespi.monumentatcg.client.card;

import net.minecraft.util.FastColor;

import java.util.Arrays;

public record Card(String name, CardTypes type, CardCost cost)
{
	public static int color(String color)
	{
		var colors = Arrays.stream(color.split(" ")).mapToInt(Card::baseColor).toArray();
		var r = Math.sqrt(Arrays.stream(colors).mapToDouble(i -> FastColor.ARGB32.red(i) / 255d).map(d -> d * d).average().orElse(1));
		var g = Math.sqrt(Arrays.stream(colors).mapToDouble(i -> FastColor.ARGB32.green(i) / 255d).map(d -> d * d).average().orElse(1));
		var b = Math.sqrt(Arrays.stream(colors).mapToDouble(i -> FastColor.ARGB32.blue(i) / 255d).map(d -> d * d).average().orElse(1));

		return FastColor.ARGB32.color(0, (int) (r * 255), (int) (g * 255), (int) (b * 255));
	}

	private static int baseColor(String color)
	{
		return switch (color)
		{
			case "Nihilo" -> 0xB9C2C2;
			case "Fire" -> 0xED4A3B;
			case "Water" -> 0x24DCED;
			case "Earth" -> 0x28A411;
			case "Air" -> 0xE8E2AE;
			case "Light" -> 0xFCAD1A;
			case "Dark" -> 0x800F97;
			default -> 0xffffff;
		};
	}
}
