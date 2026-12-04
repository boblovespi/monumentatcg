package boblovespi.monumentatcg.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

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
	public static final int WIDTH = 260;
	public static final int MAX_LINES = 32;
	public static final int INDENT = 4;
	private final HashMap<String, Game> games = new HashMap<>();
	@Nullable
	private static Game currentGame;
	private boolean hideCurrentGame = false;
	private static int scrollPos = 0;

	private final KeyMapping hideGameKeybind = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.monumentatcg.hide_game", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_SEMICOLON, "key.monumentatcg.category"));

	public static boolean scroll(double sy, boolean shiftDown)
	{
		if (currentGame == null)
			return false;
		sy = sy * (shiftDown ? 1 : 5);
		var lines = (int) sy;
		scrollPos += lines;
		scrollPos = Mth.clamp(scrollPos, 0, Math.max(0, currentGame.messages.size() - 5));
		return true;
	}

	@Override
	public void onInitializeClient()
	{
		HudRenderCallback.EVENT.register(this::drawHudElements);
		ClientReceiveMessageEvents.ALLOW_GAME.register(this::onServerChat);
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
	}

	private void onEndTick(Minecraft minecraft)
	{
		while (hideGameKeybind.consumeClick())
			hideCurrentGame = true;
	}

	private void drawHudElements(GuiGraphics graphics, float delta)
	{
		if (currentGame == null || hideCurrentGame)
			return;
		var minecraft = Minecraft.getInstance();
		var font = minecraft.font;
		var lineHeight = font.lineHeight;
		// positions and margins and constants
		var bottomMargin = 40;
		var x = graphics.guiWidth() - WIDTH - INDENT;
		var y = graphics.guiHeight() - bottomMargin;
		var bgColor = (int) (minecraft.options.textBackgroundOpacity().get() * 255) << 24;
		var messageCount = currentGame.messages.size();
		// clamp scroll pos
		var maxScroll = Math.max(0, messageCount - 5);
		scrollPos = Mth.clamp(scrollPos, 0, maxScroll);
		var linesRendered = 0;
		var i = messageCount - scrollPos - 1;
		var msgs = new ArrayList<FormattedCharSequence>();
		var mouseX = minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getWidth();
		var mouseY = minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getHeight();
		// tooltip
		var shouldShowTooltip = minecraft.screen instanceof ChatScreen;
		var hover = (Style) null;
		// loop until rendered enough lines
		while (linesRendered < MAX_LINES)
		{
			if (msgs.isEmpty())
			{
				if (i < 0)
					break;
				msgs = new ArrayList<>(font.split(currentGame.messages.get(i), WIDTH));
				i--;
			}
			var msg = msgs.remove(msgs.size() - 1);
			var y1 = y - (linesRendered + 1) * lineHeight;
			graphics.fill(x - INDENT, y1, x + WIDTH, y1 + lineHeight, bgColor);
			graphics.drawString(font, msg, x, y1, 0xffffff, true);
			if (mouseY >= y1 && mouseY <= y1 + lineHeight && mouseX >= x && mouseX <= x + WIDTH)
				hover = font.getSplitter().componentStyleAtWidth(msg, (int) (mouseX - x));
			linesRendered++;
		}
		// draw top margin
		if (linesRendered > 0 && linesRendered < MAX_LINES)
		{
			var y1 = y - linesRendered * lineHeight;
			graphics.fill(x - INDENT, y1 - 1, x + WIDTH, y1, bgColor);
		}

		// scroll bar
		var viewportHeight = MAX_LINES * lineHeight;
		if (maxScroll > 0)
		{
			var thumbHeight = 24 * viewportHeight / (messageCount + 20);
			var scrollFraction = scrollPos * 1f / maxScroll;
			var y2 = y - (int) (scrollFraction * (viewportHeight - thumbHeight));
			graphics.fill(graphics.guiWidth() - INDENT, y2, graphics.guiWidth() - INDENT + 2, y2 - thumbHeight, 0xff679FE0);
		}

		y = y - viewportHeight - lineHeight;
		graphics.fill(x - INDENT, y - 1, x + WIDTH, y + lineHeight, bgColor);
		graphics.drawString(font, Component.translatable("monumentatcg.ui.turn", currentGame.turn, currentGame.player(), currentGame.phase()), x, y, 0xffffffff, true);

		// tooltip
		if (shouldShowTooltip)
			graphics.renderComponentHoverEffect(font, hover, (int) mouseX, (int) mouseY);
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
			scrollPos = 0;
			hideCurrentGame = false;
		}
		else if (turn.find())
		{
			var turnnum = Integer.parseInt(turn.group("turnnum"));
			var username = turn.group("username");
			var phase = TurnPhase.valueOf(turn.group("phase").toUpperCase(Locale.ROOT));
			if (currentGame != null)
			{
				var isP1 = username.equals(currentGame.p1);
				if (currentGame.turn < turnnum || currentGame.isP1 != isP1)
					currentGame.messages.add(Component.translatable("monumentatcg.msg.turn", turnnum, username).withStyle(ChatFormatting.GRAY));
				currentGame.turn = turnnum;
				currentGame.turnPhase = phase;
				currentGame.isP1 = isP1;
				hideCurrentGame = false;
			}
		}
		else if (goesFirst.find())
		{
			var username = goesFirst.group("username");
			if (currentGame != null)
			{
				currentGame.isP1 = username.equals(currentGame.p1);
			}
			scrollPos = 0;
			hideCurrentGame = false;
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
			hideCurrentGame = false;
		}
		else if (msg.contains("You stopped spectating."))
		{
			if (currentGame != null)
				currentGame.messages.add(Component.translatable("monumentatcg.msg.stopped_spectating").withStyle(ChatFormatting.DARK_GRAY));
			currentGame = null;
			scrollPos = 0;
		}

		else if (currentGame != null)
		{
			if (msg.contains("·–·–·–·–·") || msg.isBlank())
				return false;
			var c = component.getSiblings().get(1);
			// System.out.println(c);
			currentGame.messages.add(c);
			if (scrollPos > 0)
				scrollPos++;
			hideCurrentGame = false;
		}

		return false;
	}
}
