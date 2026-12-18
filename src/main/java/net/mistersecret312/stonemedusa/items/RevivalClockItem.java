package net.mistersecret312.stonemedusa.items;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.mistersecret312.stonemedusa.data_components.RevivalClockFluidComponent;
import net.mistersecret312.stonemedusa.init.AttachmentTypeInit;
import net.mistersecret312.stonemedusa.init.DataComponentInit;

import java.util.List;

public class RevivalClockItem extends Item
{
	public RevivalClockItem(Properties properties)
	{
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
								TooltipFlag tooltipFlag)
	{
		super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

		ItemStack fluid = getClockFluid(stack);
		if(fluid.isEmpty())
			return;

		tooltipComponents.add(Component.translatable("item.stonemedusa.revival_clock.fluid").append(fluid.getHoverName()).withColor(getBarColor(stack)));
	}

	@Override
	public boolean isBarVisible(ItemStack stack)
	{
		return isActive(stack);
	}

	@Override
	public int getBarColor(ItemStack stack)
	{
		ItemStack fluidItem = getClockFluid(stack);
		if(fluidItem.getItem() instanceof RevivalFluidItem)
			return 13409380;
		if(fluidItem.getItem() instanceof PotionItem)
		{
			PotionContents contents = fluidItem.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
			return contents.getColor();
		}

		return super.getBarColor(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack)
	{
		return Math.round(13.0f - (float) getTickDelay(stack) * 13.0f / (float) getMaxTickDelay(stack));
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected)
	{
		if(!(entity instanceof LivingEntity living) || !isActive(stack))
			return;

		if(getTickDelay(stack) > 0)
		{
			if(getTickDelay(stack) % 20 == 0)
				level.playSound(null, living.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.25f, 1.0f);
			setTickDelay(stack, getTickDelay(stack) - 1);
		}
		else
		{
			level.playSound(null, living.blockPosition(), SoundEvents.SPLASH_POTION_THROW,
					SoundSource.PLAYERS, 0.75f, 1.0f);

			ItemStack fluid = getClockFluid(stack);
			if(fluid.getItem() instanceof RevivalFluidItem)
				living.getData(AttachmentTypeInit.PETRIFICATION.get()).startDepetrification(living);
			if(fluid.getItem() instanceof PotionItem)
			{
				PotionContents contens = fluid.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
				for(MobEffectInstance effect : contens.getAllEffects())
					living.addEffect(effect);
			}

			setClockFluid(stack, ItemStack.EMPTY);
			setActive(stack, false);
			setTickDelay(stack, getMaxTickDelay(stack));
		}
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand)
	{
		ItemStack stack = player.getItemInHand(usedHand);
		if(getClockFluid(stack).isEmpty())
			return InteractionResultHolder.pass(stack);

		setActive(stack, !isActive(stack));

		if(!isActive(stack))
			setTickDelay(stack, getMaxTickDelay(stack));

		return InteractionResultHolder.pass(stack);
	}

	@Override
	public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
											Player player, SlotAccess access)
	{
		if(action.equals(ClickAction.PRIMARY))
			return false;

		if(other.isEmpty())
		{
			ItemStack fluidStack = getClockFluid(stack);
			player.containerMenu.setCarried(fluidStack);

			player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F,
					0.8F + player.level().getRandom().nextFloat() * 0.4F);
			setClockFluid(stack, ItemStack.EMPTY);
			return true;
		}
		else
		{
			if(other.getItem() instanceof RevivalFluidItem || other.getItem() instanceof PotionItem)
			{
				if(getClockFluid(stack).isEmpty())
				{
					setClockFluid(stack, other.copyWithCount(1));
					other.setCount(other.getCount() - 1);
					player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F,
							0.8F + player.level().getRandom().nextFloat() * 0.4F);
					return true;
				}
			}
		}

		return false;
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged)
	{
		return slotChanged;
	}

	public boolean isActive(ItemStack stack)
	{
		return stack.getOrDefault(DataComponentInit.IS_ACTIVE, false);
	}

	public void setActive(ItemStack stack, boolean active)
	{
		stack.set(DataComponentInit.IS_ACTIVE, active);
	}

	public int getMaxTickDelay(ItemStack stack)
	{
		return stack.getOrDefault(DataComponentInit.MAX_CLOCK_DELAY, 0);
	}

	public void setMaxTickDelay(ItemStack stack, int delay)
	{
		stack.set(DataComponentInit.MAX_CLOCK_DELAY, delay);
	}

	public int getTickDelay(ItemStack stack)
	{
		return stack.getOrDefault(DataComponentInit.CLOCK_TICK, 0);
	}

	public void setTickDelay(ItemStack stack, int delay)
	{
		stack.set(DataComponentInit.CLOCK_TICK, delay);
	}

	public ItemStack getClockFluid(ItemStack stack)
	{
		return stack.getOrDefault(DataComponentInit.CLOCK_FLUID, new RevivalClockFluidComponent(ItemStack.EMPTY)).stack();
	}

	public void setClockFluid(ItemStack stack, ItemStack fluid)
	{
		if(fluid.isEmpty())
			stack.remove(DataComponentInit.CLOCK_FLUID);
		else stack.set(DataComponentInit.CLOCK_FLUID, new RevivalClockFluidComponent(fluid));
	}
}
