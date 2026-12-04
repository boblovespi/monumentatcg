package boblovespi.monumentatcg.client.card;

public record CardCost(int nihilo, int fire, int water, int earth, int air, int light, int dark)
{
	public int cost()
	{
		return nihilo + fire + water + earth + air + light + dark;
	}
}
