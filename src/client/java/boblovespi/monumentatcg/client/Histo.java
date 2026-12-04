package boblovespi.monumentatcg.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public class Histo
{
	private final List<HistoEntry> entries;

	public Histo(List<HistoEntry> entries)
	{
		this.entries = entries;
	}

	public void draw(GuiGraphics graphics, Font font)
	{
		var labelWidth = entries.stream().map(HistoEntry::name).map(n -> font.width(n) + 4).max(Integer::compare).orElse(0);
		var lineHeight = font.lineHeight;
		var histoX = -labelWidth;
		var y = 0;
		for (var entry : entries)
		{
			// var nameWidth = font.width(entry.name());
			graphics.drawString(font, entry.name(), histoX + 2, y, entry.color(), false);
			graphics.fill(histoX - entry.value() * 2, y + 1, histoX, y + lineHeight - 3, entry.color() | 0xff000000);
			var valueWidth = font.width(entry.value() + "");
			graphics.drawString(font, entry.value() + "", histoX - entry.value() * 2 - 1 - valueWidth, y, 0xffffff, false);
			y += lineHeight;
		}
	}
}
