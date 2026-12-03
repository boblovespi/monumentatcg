package boblovespi.monumentatcg.client;

public enum TurnPhase
{
	UPKEEP("Upkeep"), MAIN("Main"), COMBAT("Combat"), END("End");

	public final String name;

	TurnPhase(String name)
	{
		this.name = name;
	}
}
