package net.mistersecret312.stonemedusa.items;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.mistersecret312.stonemedusa.entity.ThrownRevivalFluidEntity;
import net.mistersecret312.stonemedusa.entity.ThrownRustyMedusaEntity;
import net.mistersecret312.stonemedusa.init.BlockInit;

public class RustyMedusaItem extends BlockItem
{

	public RustyMedusaItem(Properties properties)
	{
		super(BlockInit.RUSTY_MEDUSA.get(), properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pUsedHand)
	{
		ItemStack itemstack = pPlayer.getItemInHand(pUsedHand);
		pLevel.playSound(null, pPlayer.getX(), pPlayer.getY(), pPlayer.getZ(),
				SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5F, 0.4F / (pLevel.getRandom().nextFloat() * 0.4F + 0.8F));
		if (!pLevel.isClientSide) {
			ThrownRustyMedusaEntity revivalFluid = new ThrownRustyMedusaEntity(pLevel, pPlayer);
			revivalFluid.setItem(itemstack);
			revivalFluid.shootFromRotation(pPlayer, pPlayer.getXRot(), pPlayer.getYRot(), 0.0F, 1F, 0F);
			pLevel.addFreshEntity(revivalFluid);
		}

		pPlayer.awardStat(Stats.ITEM_USED.get(this));
		if (!pPlayer.getAbilities().instabuild) {
			itemstack.shrink(1);
		}

		return InteractionResultHolder.sidedSuccess(itemstack, pLevel.isClientSide());
	}
}
