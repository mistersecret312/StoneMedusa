package net.mistersecret312.stonemedusa.client.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.mistersecret312.stonemedusa.menus.VoiceCommandMenu;
import net.mistersecret312.stonemedusa.network.ServerboundVoiceCommandConfigPacket;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

public class VoiceCommandScreen extends AbstractContainerScreen<VoiceCommandMenu>
{
	public float meters = 0;
	public float seconds = 0;

	public VoiceCommandScreen(VoiceCommandMenu menu, Inventory playerInventory, Component title)
	{
		super(menu, playerInventory, title);

		meters = menu.blockEntity.meters;
		seconds = menu.blockEntity.seconds;
	}

	@Override
	protected void init()
	{
		super.init();
		this.clearWidgets();

		float x = width / 2f;
		float y = height / 2f;

		EditBox meterBox = new EditBox(Minecraft.getInstance().font, (int) x, (int) y, 55, 16, Component.literal(""));
		meterBox.setHint(Component.literal("meters"));
		if(meters != 0)
			meterBox.setValue(String.valueOf(meters));
		meterBox.setResponder(string ->
			{
				if(string.isBlank())
					return;

				float value = 0;
				try
				{
					value = Float.parseFloat(string);
				} catch(NumberFormatException ignored)
				{
					meterBox.setValue("");
				}

				meters = value;
			});

		EditBox secondBox = new EditBox(Minecraft.getInstance().font, (int) x, (int) y + 22, 55, 16, Component.literal(""));
		secondBox.setHint(Component.literal("seconds"));
		if(seconds != 0)
			secondBox.setValue(String.valueOf(seconds));
		secondBox.setResponder(string ->
			{
				if(string.isBlank())
					return;

				float value = 0;
				try
				{
					value = Float.parseFloat(string);
				} catch(NumberFormatException ignored)
				{
					secondBox.setValue("");
				}

				seconds = value;
			});

		this.addRenderableWidget(meterBox);
		this.addRenderableWidget(secondBox);
	}

	@Override
	public void onClose()
	{
		menu.blockEntity.meters = meters;
		menu.blockEntity.seconds = seconds;
		PacketDistributor.sendToServer(new ServerboundVoiceCommandConfigPacket(meters, seconds));

		super.onClose();
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		float x = width /2f;
		float y = height /2f;

		graphics.drawString(Minecraft.getInstance().font, "meters: ", x-45, y, -1, true);
		graphics.drawString(Minecraft.getInstance().font, "seconds: ", x-45, y+22, -1, true);
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY)
	{

	}
}
