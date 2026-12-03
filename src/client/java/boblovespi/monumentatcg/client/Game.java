package boblovespi.monumentatcg.client;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class Game
{
	public final String p1;
	public final String p2;
	public final List<Component> messages;
	public int turn;
	public TurnPhase turnPhase;
	public boolean isP1;

	public Game(String p1, String p2, List<Component> messages)
	{
		this.p1 = p1;
		this.p2 = p2;
		this.messages = messages;
		turn = 0;
		turnPhase = TurnPhase.UPKEEP;
	}

	public static Game of(String p1, String p2)
	{
		if (p1.compareTo(p2) > 0)
		{
			var p = p2;
			p2 = p1;
			p1 = p2;
		}
		return new Game(p1, p2, new ArrayList<>());
	}

	@Override
	public String toString()
	{
		return "Game[" +
			   "p1=" + p1 + ", " +
			   "p2=" + p2 + ']';
	}

	public String id()
	{
		return p1 + "-v-" + p2;
	}

	public String player()
	{
		return isP1 ? p1 : p2;
	}

	public String phase()
	{
		return turnPhase.name;
	}
}
