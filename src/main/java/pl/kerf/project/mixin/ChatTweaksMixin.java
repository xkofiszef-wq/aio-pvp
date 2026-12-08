package pl.kerf.project.mixin;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.ChatTweaks;
import pl.kerf.project.module.Modules;

/** Chat Tweaks: podmienia wiadomość przed dodaniem do czatu (godzina, licznik powtórek, pasek wzmianki). */
@Mixin(ChatComponent.class)
public abstract class ChatTweaksMixin {
	@Shadow
	@Final
	private List<GuiMessage> allMessages;
	@Shadow
	@Final
	private List<GuiMessage.Line> trimmedMessages;
	/** Ponowne wywołanie addMessage z przerobioną wiadomością nie może jej przerabiać drugi raz. */
	@Unique
	private boolean aio$adding;

	@Shadow
	public abstract void addMessage(Component message, MessageSignature signature, GuiMessageTag tag);

	@Inject(
		method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
		at = @At("HEAD"), cancellable = true
	)
	private void aio$tweak(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo ci) {
		ChatTweaks tweaks = Modules.CHAT_TWEAKS;
		if (this.aio$adding || !tweaks.on()) {
			return;
		}

		GuiMessage newest = this.allMessages.isEmpty() ? null : this.allMessages.get(0);
		ChatTweaks.Result result = tweaks.process(message, tag, newest);
		if (result.replaceLast()) {
			this.allMessages.remove(0);
			ChatTweaks.removeNewestLines(this.trimmedMessages);
		}

		ci.cancel();
		this.aio$adding = true;
		try {
			this.addMessage(result.message(), signature, result.tag());
		} finally {
			this.aio$adding = false;
		}

		tweaks.added(this.allMessages.isEmpty() ? null : this.allMessages.get(0));
	}
}
