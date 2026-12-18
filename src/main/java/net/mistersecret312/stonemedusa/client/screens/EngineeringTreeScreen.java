package net.mistersecret312.stonemedusa.client.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.mistersecret312.stonemedusa.StoneMedusa;
import net.mistersecret312.stonemedusa.menus.EngineeringStorageMenu;
import net.mistersecret312.stonemedusa.menus.EngineeringTreeTableMenu;

public class EngineeringTreeScreen extends AbstractContainerScreen<EngineeringTreeTableMenu>
{
	public EngineeringTreeScreen(EngineeringTreeTableMenu menu, Inventory playerInventory, Component title)
	{
		super(menu, playerInventory, title);
	}

	@Override
	protected void init()
	{
		super.init();
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float v, int i, int i1)
	{
		int x = (width - imageWidth) / 2;
		int y = (height - imageHeight) / 2;

	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		super.render(graphics, mouseX, mouseY, partialTick);
	}
}
