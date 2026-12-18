package net.mistersecret312.stonemedusa.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.mistersecret312.stonemedusa.block_entities.VoiceCommandBlockEntity;
import net.mistersecret312.stonemedusa.init.AttachmentTypeInit;
import net.mistersecret312.stonemedusa.items.RevivalClockItem;
import net.mistersecret312.stonemedusa.menus.EngineeringTableMenu;
import net.mistersecret312.stonemedusa.menus.VoiceCommandMenu;
import net.neoforged.neoforge.items.IItemHandler;

public class ServerPacketHandler
{
	public static void consumeItem(Player player, int slot, int amount)
	{
		if(player.containerMenu instanceof EngineeringTableMenu menu)
		{
			IItemHandler handler = menu.blockEntity.getItemHandler();
			handler.extractItem(slot, amount, false);
			menu.blockEntity.setChanged();
		}
	}

	public static void saveResearch(Player player, ResourceLocation key, CompoundTag tag)
	{
		player.getData(AttachmentTypeInit.RESEARCH).addResearch(player, key, tag);
	}

	public static void configVoiceCommand(Player player, float meters, float seconds)
	{
		if(player.containerMenu instanceof VoiceCommandMenu menu)
		{
			VoiceCommandBlockEntity blockEntity = menu.blockEntity;

			blockEntity.meters = meters;
			blockEntity.seconds = seconds;
			blockEntity.setChanged();
		}
	}

	public static void clockScroll(Player player, int direction)
	{
		ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);

		if(stack.getItem() instanceof RevivalClockItem clockItem)
		{
			clockItem.setMaxTickDelay(stack, clockItem.getMaxTickDelay(stack) + direction * 20);
			if(clockItem.getMaxTickDelay(stack) <= 0)
				clockItem.setMaxTickDelay(stack, 20);
			clockItem.setTickDelay(stack, clockItem.getMaxTickDelay(stack));
			player.displayClientMessage(Component.translatable("item.stonemedusa.revival_clock.new_delay", clockItem.getMaxTickDelay(stack)/20), true);
		}
	}
}
