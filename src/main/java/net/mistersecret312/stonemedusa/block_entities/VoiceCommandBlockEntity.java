package net.mistersecret312.stonemedusa.block_entities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.mistersecret312.stonemedusa.init.BlockEntityInit;
import net.mistersecret312.stonemedusa.menus.VoiceCommandMenu;
import org.jetbrains.annotations.Nullable;

public class VoiceCommandBlockEntity extends BlockEntity implements MenuProvider
{
	public float meters = 0;
	public float seconds = 0;

	public VoiceCommandBlockEntity(BlockPos pos, BlockState blockState)
	{
		super(BlockEntityInit.VOICE_COMMAND.get(), pos, blockState);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries)
	{
		return saveWithoutMetadata(registries);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.saveAdditional(tag, registries);

		tag.putFloat("meters", meters);
		tag.putFloat("seconds", seconds);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.loadAdditional(tag, registries);

		this.meters = tag.getFloat("meters");
		this.seconds = tag.getFloat("seconds");
	}

	@Override
	public Component getDisplayName()
	{
		return Component.literal("");
	}

	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player)
	{
		return new VoiceCommandMenu(containerId, playerInventory, this);
	}
}
