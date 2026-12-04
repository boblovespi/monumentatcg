package boblovespi.monumentatcg.client.card;

public record CardCost(int nihilo, int fire, int water, int earth, int air, int light, int dark)
{
	public int cost()
	{
		return nihilo + fire + water + earth + air + light + dark;
	}

	public String color()
	{
		var color = "";
		if (fire > 0)
			color += "Fire ";
		if (water > 0)
			color += "Water ";
		if (earth > 0)
			color += "Earth ";
		if (air > 0)
			color += "Air ";
		if (light > 0)
			color += "Light ";
		if (dark > 0)
			color += "Dark";
		color = color.strip();
		if (color.isBlank())
			color = "Nihilo";
		return color;
	}
}
