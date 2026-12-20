package net.mistersecret312.stonemedusa.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.mistersecret312.stonemedusa.data_attachment.PetrificationAttachment;
import net.mistersecret312.stonemedusa.init.AttachmentTypeInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin
{
	@Inject(method = "handleKeybinds()V", at = @At("HEAD"), cancellable = true)
	public void petrifiedNothing(CallbackInfo ci)
	{
		Player player = Minecraft.getInstance().player;
		if(player == null || player.getAbilities().instabuild || player.hasPermissions(2))
			return;

		PetrificationAttachment cap = player.getData(AttachmentTypeInit.PETRIFICATION);
		if(!cap.shouldInteract())
			ci.cancel();
	}
}
