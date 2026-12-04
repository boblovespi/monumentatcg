package boblovespi.monumentatcg.client;

import boblovespi.monumentatcg.Monumentatcg;
import boblovespi.monumentatcg.client.card.Card;
import boblovespi.monumentatcg.client.card.CardCost;
import boblovespi.monumentatcg.client.card.CardTypes;
import boblovespi.monumentatcg.client.config.Config;
import boblovespi.monumentatcg.mixin.client.AbstractContainerScreenAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class MonumentatcgClient implements ClientModInitializer
{
	public static final Pattern TURN_REGEX = Pattern.compile("Turn (?<turnnum>\\d+) » (?<username>[A-Za-z0-9_]+)'s (?<phase>End|Upkeep|Combat|Main) Phase");
	public static final Pattern START_GAME_REGEX = Pattern.compile("(?<u1>[A-Za-z0-9_]+) versus (?<u2>[A-Za-z0-9_]+)!");
	public static final Pattern GOES_FIRST_REGEX = Pattern.compile("(?<username>[A-Za-z0-9_]+) goes first\\.");
	public static final Pattern SPECTATING_REGEX = Pattern.compile("You are now spectating (?<u1>[A-Za-z0-9_]+) vs (?<u2>[A-Za-z0-9_]+)\\.");
	public static final Pattern COST_REGEX = Pattern.compile("[\u2460-\u24ff]+");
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
		ScreenEvents.AFTER_INIT.register((c, s, w, h) -> {
			if (s instanceof ContainerScreen)
				ScreenEvents.afterRender(s).register(this::drawDeckOverlay);
		});
	}

	private void drawDeckOverlay(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float delta)
	{
		var container = (ContainerScreen) screen;
		var inv = container.getMenu().getContainer();
		var edlItem = inv.getItem(5);
		if (!(edlItem.is(Items.WRITABLE_BOOK) && edlItem.getDisplayName().getString().contains("Export Deck List")))
			return;

		var cards = new ArrayList<Card>();
		// collect card data
		for (int i = 9; i < 54; i++)
		{
			var card = inv.getItem(i);
			if (!card.is(Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE))
				continue;
			var displayTag = card.getTagElement("display");
			if (displayTag == null)
				continue;
			var lores = displayTag.getList("Lore", 8);
			if (lores.size() < 2)
				continue;
			var costTypeLine = Component.Serializer.fromJson(lores.getString(1)).getString();
			// System.out.println("START" + costTypeLine + "END");
			if (costTypeLine.contains("Check Card Storage."))
				continue;
			var type = costTypeLine.contains("Mob") ? CardTypes.MOB : costTypeLine.contains("Artifact") ? CardTypes.ARTIFACT : CardTypes.SPELL;
			// parse cost string
			var matcher = COST_REGEX.matcher(costTypeLine);
			if (!matcher.find())
			{
				Monumentatcg.LOGGER.warn("card {} has malformed string {} with unknown cost", card.getDisplayName().getString(), costTypeLine);
				continue;
			}
			var costString = Normalizer.normalize(matcher.group(), Normalizer.Form.NFKD).toCharArray();
			var nihilo = 0;
			var fire = 0;
			var water = 0;
			var earth = 0;
			var air = 0;
			var light = 0;
			var dark = 0;
			for (char c : costString)
			{
				if (Character.isDigit(c))
					nihilo = nihilo * 10 + (c - '0');
				else
				{
					switch (c)
					{
						case 'F' -> fire++;
						case 'W' -> water++;
						case 'E' -> earth++;
						case 'A' -> air++;
						case 'L' -> light++;
						case 'D' -> dark++;
						case 'O' -> nihilo = 0;
						default -> Monumentatcg.LOGGER.warn("card {} has malformed cost string {} with unknown cost char {}\ncosttypeline: {}", card.getDisplayName().getString(),
								costString, c,
								costTypeLine);
					}
				}
			}
			var cost = new CardCost(nihilo, fire, water, earth, air, light, dark);
			cards.add(new Card(card.getDisplayName().getString(), type, cost));
		}

		var typeCounts = cards.stream().collect(Collectors.groupingBy(Card::type, () -> new EnumMap<>(CardTypes.class), Collectors.counting()));
		var costCounts = cards.stream().map(c -> c.cost().cost()).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
		var costColorCounts = cards.stream().map(Card::cost).collect(Collectors.groupingBy(CardCost::cost));
		var colorCounts = cards.stream().map(c -> c.cost().color()).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

		var typeHisto = new Histo(typeCounts.entrySet().stream().map(e -> new HistoEntry(e.getKey().name, Math.toIntExact(e.getValue()), e.getKey().color)).toList());

		// cost histo builder
		/*var costHistoEntries = new ArrayList<HistoEntry>();
		for (int i = 0; i < 21; i++)
		{
			if (costCounts.isEmpty())
				break;
			if (!costCounts.containsKey(i))
			{
				costHistoEntries.add(new HistoEntry(i + "", 0, 0xffffff));
				continue;
			}
			var costI = costCounts.remove(i);
			costHistoEntries.add(new HistoEntry(i + "", Math.toIntExact(costI), 0xffffff));
		}
		var costHisto = new Histo(costHistoEntries);*/

		// cost color histo builder
		var costColorHistoEntries = new ArrayList<SplitHistoEntry>();
		for (int i = 0; i < 21; i++)
		{
			if (costColorCounts.isEmpty())
				break;
			if (!costColorCounts.containsKey(i))
			{
				costColorHistoEntries.add(new SplitHistoEntry(i + "", 0, new int[] {0, 0, 0, 0, 0, 0, 0}));
				continue;
			}
			var costI = costColorCounts.remove(i);
			var nihilo = 0;
			var fire = 0;
			var water = 0;
			var earth = 0;
			var air = 0;
			var light = 0;
			var dark = 0;
			for (var cost : costI)
			{
				nihilo += cost.nihilo();
				fire += cost.fire();
				water += cost.water();
				earth += cost.earth();
				air += cost.air();
				light += cost.light();
				dark += cost.dark();
			}
			if (i == 0)
				nihilo += 1;

			// push backwards because we render right to left
			costColorHistoEntries.add(new SplitHistoEntry(i + "", costI.size(), new int[] {dark, light, air, earth, water, fire, nihilo}));
		}
		// colors backwards bc we render right to left
		var costColorHisto = new SplitHisto(costColorHistoEntries, new int[] {0x800F97, 0xFCAD1A, 0xE8E2AE, 0x28A411, 0x24DCED, 0xED4A3B, 0xB9C2C2});

		var colorHisto = new Histo(colorCounts.entrySet().stream().map(e -> new HistoEntry(e.getKey(), Math.toIntExact(e.getValue()), Card.color(e.getKey()))).toList());

		// drawing
		var containerAccessor = (AbstractContainerScreenAccessor) container;
		var x = containerAccessor.getLeftPos();
		var y = containerAccessor.getTopPos();
		var w = screen.width;
		var h = screen.height;
		var font = Minecraft.getInstance().font;
		var lineHeight = font.lineHeight;
		graphics.pose().pushPose();
		{
			graphics.pose().translate(x, y + 17, 0);
			// type histo
			var msg = Component.translatable("monumentatcg.ui.cards_by_type");
			var textWidth = font.width(msg);
			graphics.drawString(font, msg, -textWidth - 4, 0, 0xffffff, true);
			graphics.pose().translate(0, lineHeight, 0);
			typeHisto.draw(graphics, font);
			graphics.pose().translate(0, lineHeight * 4, 0);

			// cost histo
			/*graphics.pose().translate(0, lineHeight * 4, 0);
			msg = Component.translatable("monumentatcg.ui.cards_by_cost");
			textWidth = font.width(msg);
			graphics.drawString(font, msg, -textWidth - 4, 0, 0xffffff, true);
			graphics.pose().translate(0, lineHeight, 0);
			costHisto.draw(graphics, font);*/

			// cost color histo
			msg = Component.translatable("monumentatcg.ui.cards_by_cost");
			textWidth = font.width(msg);
			graphics.drawString(font, msg, -textWidth - 4, 0, 0xffffff, true);
			graphics.pose().translate(0, lineHeight, 0);
			costColorHisto.draw(graphics, font, 4);
			graphics.pose().translate(0, lineHeight * (costColorHistoEntries.size() + 1), 0);

			// color histo
			msg = Component.translatable("monumentatcg.ui.cards_by_color");
			textWidth = font.width(msg);
			graphics.drawString(font, msg, -textWidth - 4, 0, 0xffffff, true);
			graphics.pose().translate(0, lineHeight, 0);
			colorHisto.draw(graphics, font);
		}
		graphics.pose().popPose();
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
		var width = Config.HANDLER.instance().width;
		var maxLines = Config.HANDLER.instance().maxLines;
		var bottomMargin = 40;
		var x = graphics.guiWidth() - width - INDENT;
		var y = graphics.guiHeight() - bottomMargin;
		var bgColor = (int) (minecraft.options.textBackgroundOpacity().get() * 255) << 24;
		var messageCount = currentGame.messages.size();
		// clamp scroll pos
		var maxScroll = Math.max(0, messageCount - 5);
		scrollPos = Mth.clamp(scrollPos, 0, maxScroll);
		var linesRendered = 0;
		var i = messageCount - scrollPos - 1;
		var msgs = new ArrayList<FormattedCharSequence>();
		var mouseX = minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
		var mouseY = minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
		// tooltip
		var shouldShowTooltip = minecraft.screen instanceof ChatScreen;
		var hover = (Style) null;
		// loop until rendered enough lines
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
			graphics.fill(x - INDENT, y1, x + width, y1 + lineHeight, bgColor);
			graphics.drawString(font, msg, x, y1, 0xffffff, true);
			if (mouseY >= y1 && mouseY <= y1 + lineHeight && mouseX >= x && mouseX <= x + width)
				hover = font.getSplitter().componentStyleAtWidth(msg, (int) (mouseX - x));
			linesRendered++;
		}
		// draw top margin
		if (linesRendered > 0 && linesRendered < maxLines)
		{
			var y1 = y - linesRendered * lineHeight;
			graphics.fill(x - INDENT, y1 - 1, x + width, y1, bgColor);
		}

		// scroll bar
		var viewportHeight = maxLines * lineHeight;
		if (maxScroll > 0)
		{
			var thumbHeight = 24 * viewportHeight / (messageCount + 20);
			var scrollFraction = scrollPos * 1f / maxScroll;
			var y2 = y - (int) (scrollFraction * (viewportHeight - thumbHeight));
			graphics.fill(graphics.guiWidth() - INDENT, y2, graphics.guiWidth() - INDENT + 2, y2 - thumbHeight, 0xff679FE0);
		}

		y = y - viewportHeight - lineHeight;
		graphics.fill(x - INDENT, y - 1, x + width, y + lineHeight, bgColor);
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
		Monumentatcg.LOGGER.info(msg);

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
