package net.mistersecret312.stonemedusa.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.mistersecret312.stonemedusa.StoneMedusa;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundClockScrollPacket(int direction) implements CustomPacketPayload
{
	public static final Type<ServerboundClockScrollPacket> TYPE = new Type<>(
			ResourceLocation.fromNamespaceAndPath(StoneMedusa.MODID, "c2s_scroll_clock"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundClockScrollPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, ServerboundClockScrollPacket::direction,
			ServerboundClockScrollPacket::new
	);

	@Override
	public Type<ServerboundClockScrollPacket> type()
	{
		return TYPE;
	}

	public static void handle(ServerboundClockScrollPacket packet, IPayloadContext ctx)
	{
		ctx.enqueueWork(() ->
			{
				ServerPacketHandler.clockScroll(ctx.player(), packet.direction);
			});
	}
}
