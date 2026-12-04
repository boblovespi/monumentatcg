package boblovespi.monumentatcg.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;

import java.util.Arrays;
import java.util.List;

public class SplitHisto
{
	private final List<SplitHistoEntry> entries;
	private final int[] colors;

	public SplitHisto(List<SplitHistoEntry> entries, int[] colors)
	{
		this.entries = entries;
		this.colors = colors;
	}

	public void draw(GuiGraphics graphics, Font font, int scale)
	{
		var labelWidth = entries.stream().map(SplitHistoEntry::name).map(n -> font.width(n) + 4).max(Integer::compare).orElse(0);
		var lineHeight = font.lineHeight;
		var histoX = -labelWidth;
		var y = 0;
		for (var entry : entries)
		{
			// var nameWidth = font.width(entry.name());
			graphics.drawString(font, entry.name(), histoX + 2, y, 0xffffff, false);
			var x = 1f * histoX;
			var v = entry.value();
			if (v != 0)
			{
				var sum = Arrays.stream(entry.fractions()).sum() * 1f;
				for (var i = 0; i < entry.fractions().length; i++)
				{
					var f = entry.fractions()[i] / sum;
					var c = colors[i];
					fill(graphics,  (x - scale * f * v), y + 1, x, y + lineHeight - 3, c | 0xff000000);
					// graphics.fill((int) (x - scale * f * v), y + 1, (int) x, y + lineHeight - 3, c | 0xff000000);
					x -= scale * f * v;
				}
			}
			var valueWidth = font.width(entry.value() + "");
			graphics.drawString(font, entry.value() + "", (int) (x - 1 - valueWidth), y, 0xffffff, false);
			y += lineHeight;
		}
	}

	private void fill(GuiGraphics graphics, float x, float y, float x2, float y2, int color)
	{
		var r = FastColor.ARGB32.red(color) / 255f;
		var g = FastColor.ARGB32.green(color) / 255f;
		var b = FastColor.ARGB32.blue(color) / 255f;
		var a = FastColor.ARGB32.alpha(color) / 255f;
		var vc = graphics.bufferSource().getBuffer(RenderType.gui());
		var mat = graphics.pose().last().pose();
		vc.vertex(mat, x, y, (float)0).color(r, g, b, a).endVertex();
		vc.vertex(mat, x, y2, (float)0).color(r, g, b, a).endVertex();
		vc.vertex(mat, x2, y2, (float)0).color(r, g, b, a).endVertex();
		vc.vertex(mat, x2, y, (float)0).color(r, g, b, a).endVertex();
		// graphics.flushIfUnmanaged();
	}
}
