package boblovespi.monumentatcg.client.card;

public enum CardTypes
{
	MOB("Mob", 0xB89358), ARTIFACT("Artifact", 0x8AC0B2), SPELL("Spell", 0xCE9CD8);

	public final String name;
	public final int color;

	CardTypes(String name, int color)
	{
		this.name = name;
		this.color = color;
	}
}
