package net.mistersecret312.stonemedusa.menus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.mistersecret312.stonemedusa.block_entities.EngineeringTableBlockEntity;
import net.mistersecret312.stonemedusa.block_entities.VoiceCommandBlockEntity;
import net.mistersecret312.stonemedusa.init.BlockInit;
import net.mistersecret312.stonemedusa.init.MenuInit;

public class VoiceCommandMenu extends AbstractContainerMenu
{
	public final VoiceCommandBlockEntity blockEntity;
	private final Level level;

	public VoiceCommandMenu(int containerId, Inventory inv, FriendlyByteBuf buf)
	{
		this(containerId, inv, inv.player.level().getBlockEntity(buf.readBlockPos()));
	}

	public VoiceCommandMenu(int containerId, Inventory inventory, BlockEntity blockEntity)
	{
		super(MenuInit.VOICE_COMMAND.get(), containerId);
		this.blockEntity = (VoiceCommandBlockEntity) blockEntity;
		this.level = inventory.player.level();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int i)
	{
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player)
	{
		return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()),
				player, BlockInit.VOICE_COMMAND_BLOCK.get());
	}

}
