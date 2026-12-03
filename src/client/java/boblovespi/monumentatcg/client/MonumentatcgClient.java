package boblovespi.monumentatcg.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.regex.Pattern;

public class MonumentatcgClient implements ClientModInitializer
{
	public static final Pattern TURN_REGEX = Pattern.compile("Turn (?<turnnum>\\d+) » (?<username>[A-Za-z0-9_]+)'s (?<phase>End|Upkeep|Combat|Main) Phase");
	public static final Pattern START_GAME_REGEX = Pattern.compile("(?<u1>[A-Za-z0-9_]+) versus (?<u2>[A-Za-z0-9_]+)!");
	public static final Pattern GOES_FIRST_REGEX = Pattern.compile("(?<username>[A-Za-z0-9_]+) goes first\\.");
	public static final Pattern SPECTATING_REGEX = Pattern.compile("You are now spectating (?<u1>[A-Za-z0-9_]+) vs (?<u2>[A-Za-z0-9_]+)\\.");
	private HashMap<String, Game> games = new HashMap<>();
	@Nullable
	private Game currentGame;
	private int scrollPos = 0;

	@Override
	public void onInitializeClient()
	{
		HudRenderCallback.EVENT.register(this::drawHudElements);
		ClientReceiveMessageEvents.ALLOW_GAME.register(this::onServerChat);
	}

	private void drawHudElements(GuiGraphics graphics, float delta)
	{
		if (currentGame == null)
			return;
		var minecraft = Minecraft.getInstance();
		var font = minecraft.font;
		var width = 260;
		var lineHeight = font.lineHeight;
		var bottomMargin = 40;
		var indent = 4;
		var x = graphics.guiWidth() - width - indent;
		var y = graphics.guiHeight() - bottomMargin;
		var bgColor = (int) (minecraft.options.textBackgroundOpacity().get() * 255) << 24;
		var maxLines = 32;
		var messageCount = currentGame.messages.size();
		var linesRendered = 0;
		var i = messageCount - scrollPos - 1;
		var msgs = new ArrayList<FormattedCharSequence>();
		while (linesRendered < maxLines)
		{
			if (msgs.isEmpty())
			{
				if (i < 0)
					break;
				msgs = new ArrayList<>(font.split(currentGame.messages.get(i), width));
				i--;
			}
			var msg = msgs.remove(msgs.size() - 1);
			var y1 = y - (linesRendered + 1) * lineHeight;
			graphics.fill(x, y1, x + width, y1 + lineHeight, bgColor);
			graphics.drawString(font, msg, x, y1, 0xffffff, false);
			linesRendered++;
		}

		y = y - maxLines * lineHeight - lineHeight;
		graphics.fill(x, y, x + width, y + lineHeight, bgColor);
		graphics.drawString(font, "[Turn %s] %s's %s Phase".formatted(currentGame.turn, currentGame.player(), currentGame.phase()), x, y, 0xffffffff, true);
	}

	private boolean onServerChat(Component component, boolean overlay)
	{
		if (overlay)
			return true;
		var minecraft = Minecraft.getInstance();
		var msg = component.getString();
		if (!msg.startsWith("[RS] "))
			return true;
		msg = msg.substring(5);
		System.out.println(msg);

		var startGame = START_GAME_REGEX.matcher(msg);
		var turn = TURN_REGEX.matcher(msg);
		var goesFirst = GOES_FIRST_REGEX.matcher(msg);
		var spectating = SPECTATING_REGEX.matcher(msg);

		if (startGame.find())
		{
			var p1 = startGame.group("u1");
			var p2 = startGame.group("u2");
			var game = Game.of(p1, p2);
			games.put(game.id(), game);
			currentGame = game;
		}
		else if (turn.find())
		{
			var turnnum = Integer.parseInt(turn.group("turnnum"));
			var username = turn.group("username");
			var phase = TurnPhase.valueOf(turn.group("phase").toUpperCase(Locale.ROOT));
			if (currentGame != null)
			{
				currentGame.turn = turnnum;
				currentGame.turnPhase = phase;
				currentGame.isP1 = username.equals(currentGame.p1);
			}
		}
		else if (goesFirst.find())
		{
			var username = goesFirst.group("username");
			if (currentGame != null)
			{
				currentGame.isP1 = username.equals(currentGame.p1);
			}
		}
		else if (spectating.find())
		{
			var p1 = spectating.group("u1");
			var p2 = spectating.group("u2");
			var game = Game.of(p1, p2);
			var existing = games.get(game.id());
			if (existing == null)
			{
				games.put(game.id(), game);
				existing = game;
			}
			currentGame = existing;
		}

		else if (currentGame != null)
		{
			if (msg.contains("·–·–·–·–·") || msg.isBlank())
				return false;
			var c = component.getSiblings().get(1);
			// System.out.println(c);
			currentGame.messages.add(c);
			scrollPos = 0;
		}

		return false;
	}
}
