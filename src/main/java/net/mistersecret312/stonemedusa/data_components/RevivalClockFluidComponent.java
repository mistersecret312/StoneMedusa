package net.mistersecret312.stonemedusa.data_components;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record RevivalClockFluidComponent(ItemStack stack)
{
	public static final Codec<RevivalClockFluidComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemStack.CODEC.fieldOf("piercing_item").forGetter(RevivalClockFluidComponent::stack)
	).apply(instance, RevivalClockFluidComponent::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, RevivalClockFluidComponent> STREAM_CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC,
			RevivalClockFluidComponent::stack,
			RevivalClockFluidComponent::new
	);
}
