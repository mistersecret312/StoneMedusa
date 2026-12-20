package net.mistersecret312.stonemedusa.network;

import com.mojang.datafixers.types.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.mistersecret312.stonemedusa.StoneMedusa;
import net.mistersecret312.stonemedusa.data_attachment.ResearchAttachment;
import net.mistersecret312.stonemedusa.init.AttachmentTypeInit;
import net.mistersecret312.stonemedusa.menus.EngineeringTableMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundOpenResearchScreenPacket(ResourceLocation researchId, BlockPos pos) implements CustomPacketPayload
{
    public static final Type<ServerboundOpenResearchScreenPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(StoneMedusa.MODID, "c2s_open_research"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundOpenResearchScreenPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceLocation.STREAM_CODEC, ServerboundOpenResearchScreenPacket::researchId,
                    BlockPos.STREAM_CODEC, ServerboundOpenResearchScreenPacket::pos,
                    ServerboundOpenResearchScreenPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundOpenResearchScreenPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer serverPlayer)) return;

            ResearchAttachment attachment = serverPlayer.getData(AttachmentTypeInit.RESEARCH);
            attachment.latestResearch = packet.researchId();

            // If you have a block entity pos on EngineeringTreeTableMenu, pass it in or store it
            // in the player's session/attachment so you can open the matching EngineeringTableMenu.
            serverPlayer.openMenu(new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("container." + StoneMedusa.MODID + ".engineering_table");
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory inv, Player player) {
                    return new EngineeringTableMenu(containerId, inv, player.level().getBlockEntity(packet.pos));
                }
            }, packet.pos);
        });
    }
}