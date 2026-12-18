package net.mistersecret312.stonemedusa.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.mistersecret312.stonemedusa.StoneMedusa;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundVoiceCommandConfigPacket(float meters, float seconds) implements CustomPacketPayload
{
	public static final Type<ServerboundVoiceCommandConfigPacket> TYPE = new Type<>(
			ResourceLocation.fromNamespaceAndPath(StoneMedusa.MODID, "c2s"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundVoiceCommandConfigPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, ServerboundVoiceCommandConfigPacket::meters,
			ByteBufCodecs.FLOAT, ServerboundVoiceCommandConfigPacket::seconds,
			ServerboundVoiceCommandConfigPacket::new
	);

	@Override
	public Type<ServerboundVoiceCommandConfigPacket> type()
	{
		return TYPE;
	}

	public static void handle(ServerboundVoiceCommandConfigPacket packet, IPayloadContext ctx)
	{
		ctx.enqueueWork(() ->
			{
				ServerPacketHandler.configVoiceCommand(ctx.player(), packet.meters, packet.seconds);
			});
	}
}
