package boblovespi.monumentatcg.mixin.client;

import boblovespi.monumentatcg.client.MonumentatcgClient;
import boblovespi.monumentatcg.client.config.Config;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen
{

	private ChatScreenMixin(Component component)
	{
		super(component);
	}

	@Inject(method = "mouseScrolled(DDDD)Z", at = @At("HEAD"), cancellable = true)
	private void onMouseScrolled(double mx, double my, double sx, double sy, CallbackInfoReturnable<Boolean> cir)
	{
		var fontLH = font.lineHeight;
		if (mx >= width - Config.HANDLER.instance().width - MonumentatcgClient.INDENT && mx <= width && my >= height - Config.HANDLER.instance().maxLines * fontLH - 40 && my <= height - 40)
		{
			if (MonumentatcgClient.scroll(sy, hasShiftDown()))
				cir.setReturnValue(true);
		}
	}
}
